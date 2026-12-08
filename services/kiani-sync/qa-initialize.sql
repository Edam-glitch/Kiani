-- Execute only with a transaction-aware client that stops on first error and rolls back.
-- Target: empty kiani-qa only. Never run statement by statement in a web console.
-- Initial isolated sync schema; not a migration of production data.
PRAGMA foreign_keys = ON;
BEGIN IMMEDIATE;
CREATE TEMP TABLE kiani_qa_empty_guard (n INTEGER CHECK(n=0));
INSERT INTO kiani_qa_empty_guard SELECT count(*) FROM main.sqlite_schema WHERE name NOT LIKE 'sqlite_%';
DROP TABLE kiani_qa_empty_guard;
CREATE TABLE IF NOT EXISTS accounts (
  id TEXT PRIMARY KEY NOT NULL,
  created_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS device_keys (
  account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
  key_id TEXT PRIMARY KEY NOT NULL,
  public_key TEXT NOT NULL,
  revoked_at INTEGER
);
CREATE TABLE IF NOT EXISTS recovery_keys (
  account_id TEXT PRIMARY KEY NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
  verifier TEXT NOT NULL,
  rotated_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS snapshots (
  account_id TEXT PRIMARY KEY NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
  revision INTEGER NOT NULL CHECK(revision >= 1),
  ciphertext BLOB NOT NULL,
  updated_at INTEGER NOT NULL
);
-- Only the trusted gateway may access this database. No database token in Android.
-- Recovery verifier must be derived from a cryptographically random secret.
-- Snapshot encryption, device challenge verification and revision checks are gateway contracts, not implemented by this schema.

CREATE TABLE IF NOT EXISTS auth_challenges (
 value TEXT PRIMARY KEY NOT NULL,
 account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
 key_id TEXT NOT NULL REFERENCES device_keys(key_id) ON DELETE CASCADE,
 expires_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS auth_sessions (
 hash TEXT PRIMARY KEY NOT NULL,
 account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
 key_id TEXT NOT NULL REFERENCES device_keys(key_id) ON DELETE CASCADE,
 expires_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS auth_sessions_expiry ON auth_sessions(expires_at);
CREATE INDEX IF NOT EXISTS auth_challenges_expiry ON auth_challenges(expires_at);

CREATE TABLE IF NOT EXISTS recovery_operations (
 key_id TEXT PRIMARY KEY NOT NULL,
 account_id TEXT NOT NULL,
 old_verifier TEXT NOT NULL,
 new_verifier TEXT NOT NULL,
 public_key TEXT NOT NULL,
 created_at INTEGER NOT NULL
);
CREATE TRIGGER IF NOT EXISTS recover_account_atomic AFTER INSERT ON recovery_operations
BEGIN
 SELECT CASE WHEN NOT EXISTS (SELECT 1 FROM recovery_keys WHERE account_id=NEW.account_id AND verifier=NEW.old_verifier AND verifier<>NEW.new_verifier) THEN RAISE(ABORT,'Recovery rejected') END;
 UPDATE recovery_keys SET verifier=NEW.new_verifier,rotated_at=NEW.created_at WHERE account_id=NEW.account_id;
 INSERT INTO device_keys(account_id,key_id,public_key) VALUES(NEW.account_id,NEW.key_id,NEW.public_key);
 UPDATE device_keys SET revoked_at=NEW.created_at WHERE account_id=NEW.account_id AND key_id<>NEW.key_id AND revoked_at IS NULL;
 DELETE FROM auth_sessions WHERE account_id=NEW.account_id;
 DELETE FROM auth_challenges WHERE account_id=NEW.account_id;
 DELETE FROM recovery_operations WHERE key_id=NEW.key_id;
END;

-- Independent service v1. Apply only to an isolated database after approval.
CREATE TABLE IF NOT EXISTS enroll_operations (
 account_id TEXT PRIMARY KEY, key_id TEXT NOT NULL, public_key TEXT NOT NULL,
 verifier TEXT NOT NULL, created_at INTEGER NOT NULL
);
CREATE TRIGGER IF NOT EXISTS enroll_account_atomic AFTER INSERT ON enroll_operations
BEGIN
 INSERT INTO accounts(id,created_at) VALUES(NEW.account_id,NEW.created_at);
 INSERT INTO device_keys(account_id,key_id,public_key) VALUES(NEW.account_id,NEW.key_id,NEW.public_key);
 INSERT INTO recovery_keys(account_id,verifier,rotated_at) VALUES(NEW.account_id,NEW.verifier,NEW.created_at);
 INSERT INTO wallets(account_id,balance) VALUES(NEW.account_id,0);
 INSERT INTO encrypted_sync_consents(account_id,version,accepted_at) VALUES(NEW.account_id,'encrypted-sync-v1',NEW.created_at);
 DELETE FROM enroll_operations WHERE account_id=NEW.account_id;
END;
CREATE TABLE IF NOT EXISTS encrypted_sync_consents (
 account_id TEXT PRIMARY KEY REFERENCES accounts(id) ON DELETE CASCADE,
 version TEXT NOT NULL CHECK(version='encrypted-sync-v1'), accepted_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS request_windows (
 bucket TEXT PRIMARY KEY, hits INTEGER NOT NULL CHECK(hits BETWEEN 1 AND 1000),
 expires_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS wallets (
 account_id TEXT PRIMARY KEY REFERENCES accounts(id) ON DELETE CASCADE,
 balance INTEGER NOT NULL CHECK(balance BETWEEN 0 AND 10000000)
);
CREATE TABLE IF NOT EXISTS shop_catalog (
 id TEXT PRIMARY KEY, price INTEGER NOT NULL CHECK(price>0),
 category TEXT NOT NULL, stackable INTEGER NOT NULL CHECK(stackable IN (0,1))
);
INSERT OR IGNORE INTO shop_catalog VALUES
 ('fruta_lulo',5,'comida',1),
 ('comida_completa',15,'comida',1),
 ('juguete_basico',40,'juguete',0),
 ('material_escolar',50,'escolar',0),
 ('accesorio_deportivo',80,'deporte',0),
 ('decoracion_habitacion',100,'decoracion',0),
 ('ropa_basica',120,'ropa',0),
 ('accesorio_brote_mochi',90,'accesorio',0),
 ('accesorio_gafas_estudio',110,'accesorio',0),
 ('regalo_cajita_sorpresa',30,'regalo',1),
 ('skin_especial',350,'skin',0),
 ('skin_epica',800,'skin',0),
 ('ampliacion_vivienda',1500,'vivienda',0),
 ('skin_legendaria',2000,'skin',0),
 ('ventaja_pistas',15,'ventaja',1),
 ('ventaja_xp_2x',75,'ventaja',1),
 ('ventaja_protector_racha',100,'ventaja',1),
 ('ventaja_mision_especial',100,'ventaja',0),
 ('ventaja_tema_interfaz',250,'ventaja',0),
 ('ventaja_animacion_mascota',300,'ventaja',0);
CREATE TABLE IF NOT EXISTS reward_catalog (
 kind TEXT PRIMARY KEY, amount INTEGER NOT NULL CHECK(amount>0)
);
INSERT OR IGNORE INTO reward_catalog VALUES
 ('COMPLETE_LESSON',15),
 ('COMPLETE_TOPIC',50),
 ('NEW_TOPIC_FIRST_LESSON_BONUS',10),
 ('PASS_QUIZ',25),
 ('OUTSTANDING_GRADE_BONUS',40),
 ('PASS_SURPRISE_EXAM',35),
 ('RECALL_OLD_TOPIC',30),
 ('COMPLETE_DAILY_MISSION',25),
 ('DAILY_STREAK_MAINTAINED',20),
 ('STREAK_7_DAYS',150),
 ('STREAK_30_DAYS',600),
 ('STREAK_100_DAYS',2500);
-- Reviews are inserted only by an independently trusted verifier/operator.
-- No public HTTP endpoint creates them. No score, client snapshot or client amount grants a review.
CREATE TABLE IF NOT EXISTS reviewed_study (
 account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
 evidence_id TEXT NOT NULL, kind TEXT NOT NULL REFERENCES reward_catalog(kind),
 source_key TEXT NOT NULL, review_ref TEXT NOT NULL CHECK(length(review_ref)>0),
 PRIMARY KEY(account_id,evidence_id), UNIQUE(account_id,kind,source_key)
);
CREATE UNIQUE INDEX IF NOT EXISTS reward_streak_once ON reviewed_study(account_id,kind)
 WHERE kind IN ('STREAK_7_DAYS','STREAK_30_DAYS','STREAK_100_DAYS');
CREATE TABLE IF NOT EXISTS wallet_ledger (
 account_id TEXT NOT NULL REFERENCES wallets(account_id) ON DELETE CASCADE,
 operation_id TEXT NOT NULL, kind TEXT NOT NULL CHECK(kind IN ('earn','spend')),
 item_id TEXT, amount INTEGER NOT NULL CHECK(amount>0),
 balance_after INTEGER NOT NULL CHECK(balance_after BETWEEN 0 AND 10000000), created_at INTEGER NOT NULL,
 PRIMARY KEY(account_id,operation_id)
);
CREATE TABLE IF NOT EXISTS shop_stock (
 account_id TEXT NOT NULL REFERENCES wallets(account_id) ON DELETE CASCADE,
 item_id TEXT NOT NULL REFERENCES shop_catalog(id), quantity INTEGER NOT NULL CHECK(quantity BETWEEN 0 AND 999),
 PRIMARY KEY(account_id,item_id)
);
CREATE TABLE IF NOT EXISTS shop_consumptions (
 account_id TEXT NOT NULL REFERENCES wallets(account_id) ON DELETE CASCADE,
 operation_id TEXT NOT NULL, item_id TEXT NOT NULL REFERENCES shop_catalog(id),
 created_at INTEGER NOT NULL, PRIMARY KEY(account_id,operation_id)
);
-- Only server-generated operation parameters reach these tables. Triggers enforce atomic
-- balance/ledger/stock changes and active device status even during recovery races.
CREATE TABLE IF NOT EXISTS wallet_operations (
 account_id TEXT NOT NULL, key_id TEXT NOT NULL, operation_id TEXT NOT NULL,
 kind TEXT NOT NULL CHECK(kind IN ('earn','spend','consume')), reference TEXT NOT NULL,
 created_at INTEGER NOT NULL, PRIMARY KEY(account_id,operation_id)
);
CREATE TRIGGER wallet_operation_atomic AFTER INSERT ON wallet_operations
BEGIN
 SELECT CASE WHEN NOT EXISTS(SELECT 1 FROM device_keys WHERE account_id=NEW.account_id AND key_id=NEW.key_id AND revoked_at IS NULL) THEN RAISE(ABORT,'Inactive device') END;
 SELECT CASE WHEN NEW.kind='earn' AND NOT EXISTS(SELECT 1 FROM reviewed_study WHERE account_id=NEW.account_id AND evidence_id=NEW.reference AND NEW.operation_id='earn:'||evidence_id) THEN RAISE(ABORT,'Unreviewed evidence') END;
 SELECT CASE WHEN NEW.kind='spend' AND NOT EXISTS(SELECT 1 FROM shop_catalog c JOIN wallets w ON w.account_id=NEW.account_id WHERE c.id=NEW.reference AND w.balance>=c.price AND COALESCE((SELECT quantity FROM shop_stock WHERE account_id=NEW.account_id AND item_id=c.id),0)<CASE WHEN c.stackable=1 THEN 999 ELSE 1 END) THEN RAISE(ABORT,'Purchase rejected') END;
 SELECT CASE WHEN NEW.kind='spend' AND NEW.reference IN ('ventaja_pistas','ventaja_xp_2x','ventaja_protector_racha','ventaja_mision_especial') AND NOT EXISTS(SELECT 1 FROM academic_access WHERE account_id=NEW.account_id AND expires_at>NEW.created_at) THEN RAISE(ABORT,'Academic benefit requires admission') END;
 SELECT CASE WHEN NEW.kind='consume' AND NOT EXISTS(SELECT 1 FROM shop_stock s JOIN shop_catalog c ON c.id=s.item_id WHERE s.account_id=NEW.account_id AND s.item_id=NEW.reference AND s.quantity>0 AND c.stackable=1 AND c.category IN ('comida','regalo')) THEN RAISE(ABORT,'Consumption rejected') END;
 UPDATE wallets SET balance=balance+CASE WHEN NEW.kind='earn' THEN (SELECT c.amount FROM reviewed_study r JOIN reward_catalog c ON c.kind=r.kind WHERE r.account_id=NEW.account_id AND r.evidence_id=NEW.reference) WHEN NEW.kind='spend' THEN -(SELECT price FROM shop_catalog WHERE id=NEW.reference) ELSE 0 END WHERE account_id=NEW.account_id;
 INSERT INTO wallet_ledger(account_id,operation_id,kind,item_id,amount,balance_after,created_at)
 SELECT NEW.account_id,NEW.operation_id,NEW.kind,CASE WHEN NEW.kind='spend' THEN NEW.reference ELSE NULL END,
 CASE WHEN NEW.kind='earn' THEN (SELECT c.amount FROM reviewed_study r JOIN reward_catalog c ON c.kind=r.kind WHERE r.account_id=NEW.account_id AND r.evidence_id=NEW.reference) ELSE (SELECT price FROM shop_catalog WHERE id=NEW.reference) END,balance,NEW.created_at FROM wallets WHERE account_id=NEW.account_id AND NEW.kind IN ('earn','spend');
 INSERT INTO shop_stock(account_id,item_id,quantity) SELECT NEW.account_id,NEW.reference,1 WHERE NEW.kind='spend'
 ON CONFLICT(account_id,item_id) DO UPDATE SET quantity=quantity+1;
 INSERT INTO academic_perks(account_id,hints,multipliers,protectors) SELECT NEW.account_id,
 CASE WHEN NEW.reference='ventaja_pistas' THEN 3 ELSE 0 END,
 CASE WHEN NEW.reference='ventaja_xp_2x' THEN 3 ELSE 0 END,
 CASE WHEN NEW.reference='ventaja_protector_racha' THEN 1 ELSE 0 END
 WHERE NEW.kind='spend' AND NEW.reference IN ('ventaja_pistas','ventaja_xp_2x','ventaja_protector_racha')
 ON CONFLICT(account_id) DO UPDATE SET hints=hints+excluded.hints,multipliers=multipliers+excluded.multipliers,protectors=protectors+excluded.protectors;
 UPDATE shop_stock SET quantity=quantity-1 WHERE account_id=NEW.account_id AND item_id=NEW.reference AND NEW.kind='consume';
 INSERT INTO shop_consumptions SELECT NEW.account_id,NEW.operation_id,NEW.reference,NEW.created_at WHERE NEW.kind='consume';
 DELETE FROM wallet_operations WHERE account_id=NEW.account_id AND operation_id=NEW.operation_id;
END;

-- Protected academic authority. No public endpoint can create admission or questions.
CREATE TABLE IF NOT EXISTS academic_access (
 account_id TEXT PRIMARY KEY REFERENCES accounts(id) ON DELETE CASCADE,
 expires_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS academic_perks (
 account_id TEXT PRIMARY KEY REFERENCES accounts(id) ON DELETE CASCADE,
 hints INTEGER NOT NULL DEFAULT 0 CHECK(hints>=0),
 multipliers INTEGER NOT NULL DEFAULT 0 CHECK(multipliers>=0),
 protectors INTEGER NOT NULL DEFAULT 0 CHECK(protectors>=0)
);
CREATE TABLE IF NOT EXISTS academic_status (
 account_id TEXT PRIMARY KEY REFERENCES accounts(id) ON DELETE CASCADE,
 xp INTEGER NOT NULL DEFAULT 0 CHECK(xp>=0),
 streak INTEGER NOT NULL DEFAULT 0 CHECK(streak>=0),
 last_day TEXT NOT NULL DEFAULT ''
);
CREATE TABLE IF NOT EXISTS academic_bank (
 id TEXT PRIMARY KEY CHECK(length(id) BETWEEN 1 AND 64),
 topic TEXT NOT NULL CHECK(length(topic) BETWEEN 1 AND 64),
 kind TEXT NOT NULL CHECK(kind IN ('lesson','quiz','surprise','recall','special')),
 questions TEXT NOT NULL CHECK(json_valid(questions) AND json_type(questions)='array' AND json_array_length(questions) BETWEEN 1 AND 20),
 opens_at INTEGER NOT NULL, closes_at INTEGER NOT NULL CHECK(closes_at>opens_at)
);
CREATE TABLE IF NOT EXISTS academic_sessions (
 account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
 id TEXT NOT NULL, activity_id TEXT NOT NULL, topic TEXT NOT NULL, kind TEXT NOT NULL,
 day TEXT NOT NULL, questions TEXT NOT NULL, expires_at INTEGER NOT NULL,
 answers TEXT, score INTEGER, xp_awarded INTEGER,
 PRIMARY KEY(account_id,id), UNIQUE(account_id,activity_id,day)
);
CREATE TABLE IF NOT EXISTS academic_hints (
 account_id TEXT NOT NULL, session_id TEXT NOT NULL, question_index INTEGER NOT NULL,
 PRIMARY KEY(account_id,session_id,question_index),
 FOREIGN KEY(account_id,session_id) REFERENCES academic_sessions(account_id,id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS academic_hint_ops (
 account_id TEXT NOT NULL,key_id TEXT NOT NULL,session_id TEXT NOT NULL,question_index INTEGER NOT NULL,now INTEGER NOT NULL
);
CREATE TRIGGER IF NOT EXISTS academic_hint_atomic AFTER INSERT ON academic_hint_ops
BEGIN
 SELECT CASE WHEN NOT EXISTS(SELECT 1 FROM device_keys WHERE account_id=NEW.account_id AND key_id=NEW.key_id AND revoked_at IS NULL)
 OR NOT EXISTS(SELECT 1 FROM academic_access WHERE account_id=NEW.account_id AND expires_at>NEW.now)
 OR NOT EXISTS(SELECT 1 FROM academic_sessions WHERE account_id=NEW.account_id AND id=NEW.session_id AND answers IS NULL AND expires_at>NEW.now AND NEW.question_index>=0 AND NEW.question_index<json_array_length(questions))
 THEN RAISE(ABORT,'Hint denied') END;
 SELECT CASE WHEN NOT EXISTS(SELECT 1 FROM academic_hints WHERE account_id=NEW.account_id AND session_id=NEW.session_id AND question_index=NEW.question_index)
 AND NOT EXISTS(SELECT 1 FROM academic_perks WHERE account_id=NEW.account_id AND hints>0) THEN RAISE(ABORT,'No hints') END;
 UPDATE academic_perks SET hints=hints-1 WHERE account_id=NEW.account_id AND NOT EXISTS(SELECT 1 FROM academic_hints WHERE account_id=NEW.account_id AND session_id=NEW.session_id AND question_index=NEW.question_index);
 INSERT OR IGNORE INTO academic_hints VALUES(NEW.account_id,NEW.session_id,NEW.question_index);
 DELETE FROM academic_hint_ops WHERE rowid=NEW.rowid;
END;
CREATE TABLE IF NOT EXISTS academic_submit_ops (
 account_id TEXT NOT NULL,key_id TEXT NOT NULL,session_id TEXT NOT NULL,answers TEXT NOT NULL,now INTEGER NOT NULL
);
-- A single SQLite statement grades, records progression, spends perks and creates unique durable review evidence.
CREATE TRIGGER IF NOT EXISTS academic_submit_atomic AFTER INSERT ON academic_submit_ops
BEGIN
 SELECT CASE WHEN NOT EXISTS(SELECT 1 FROM device_keys WHERE account_id=NEW.account_id AND key_id=NEW.key_id AND revoked_at IS NULL)
 OR NOT EXISTS(SELECT 1 FROM academic_access WHERE account_id=NEW.account_id AND expires_at>NEW.now)
 OR NOT EXISTS(SELECT 1 FROM academic_sessions s WHERE s.account_id=NEW.account_id AND s.id=NEW.session_id AND s.answers IS NULL AND s.expires_at>NEW.now
 AND json_valid(NEW.answers) AND json_type(NEW.answers)='array' AND json_array_length(NEW.answers)=json_array_length(s.questions)
 AND NOT EXISTS(SELECT 1 FROM json_each(NEW.answers) a WHERE a.type!='integer' OR a.value<0 OR a.value>=json_array_length(json_extract(s.questions,'$['||a.key||'].choices'))))
 THEN RAISE(ABORT,'Submission denied') END;
 INSERT OR IGNORE INTO academic_status(account_id) VALUES(NEW.account_id);
 INSERT OR IGNORE INTO academic_perks(account_id) VALUES(NEW.account_id);
 UPDATE academic_sessions SET answers=NEW.answers,
 score=(SELECT 100*SUM(CASE WHEN a.value=json_extract(questions,'$['||a.key||'].correct') THEN 1 ELSE 0 END)/json_array_length(questions) FROM json_each(NEW.answers) a)
 WHERE account_id=NEW.account_id AND id=NEW.session_id;
 UPDATE academic_sessions SET xp_awarded=CASE WHEN score>=60 THEN 30*CASE WHEN kind='lesson' AND (SELECT multipliers FROM academic_perks WHERE account_id=NEW.account_id)>0 THEN 2 ELSE 1 END ELSE 0 END
 WHERE account_id=NEW.account_id AND id=NEW.session_id;
 UPDATE academic_perks SET multipliers=multipliers-1 WHERE account_id=NEW.account_id AND multipliers>0 AND EXISTS(SELECT 1 FROM academic_sessions WHERE account_id=NEW.account_id AND id=NEW.session_id AND kind='lesson' AND score>=60);
 -- Rewards use existing canonical kind/source identities, including legacy review deduplication.
 INSERT OR IGNORE INTO reviewed_study
 SELECT s.account_id,'auto_'||r.kind||'_'||s.activity_id,r.kind,s.activity_id,'academic:'||s.id
 FROM academic_sessions s JOIN reward_catalog r ON
 (r.kind='COMPLETE_LESSON' AND s.kind='lesson') OR (r.kind='PASS_QUIZ' AND s.kind='quiz') OR
 (r.kind='PASS_SURPRISE_EXAM' AND s.kind='surprise') OR (r.kind='RECALL_OLD_TOPIC' AND s.kind='recall') OR
 (r.kind='OUTSTANDING_GRADE_BONUS' AND s.score>=90)
 WHERE s.account_id=NEW.account_id AND s.id=NEW.session_id AND s.score>=60;
 INSERT OR IGNORE INTO reviewed_study
 SELECT s.account_id,'auto_NEW_TOPIC_FIRST_LESSON_BONUS_'||s.topic,'NEW_TOPIC_FIRST_LESSON_BONUS',s.topic,'academic:'||s.id
 FROM academic_sessions s WHERE s.account_id=NEW.account_id AND s.id=NEW.session_id AND s.kind='lesson' AND s.score>=60;
 INSERT OR IGNORE INTO reviewed_study
 SELECT s.account_id,'auto_COMPLETE_TOPIC_'||s.topic,'COMPLETE_TOPIC',s.topic,'academic:'||s.id FROM academic_sessions s
 WHERE s.account_id=NEW.account_id AND s.id=NEW.session_id AND s.kind='lesson' AND s.score>=60 AND NOT EXISTS(
 SELECT 1 FROM academic_bank b WHERE b.topic=s.topic AND b.kind='lesson' AND NOT EXISTS(
 SELECT 1 FROM academic_sessions p WHERE p.account_id=s.account_id AND p.activity_id=b.id AND p.score>=60));
 INSERT OR IGNORE INTO reviewed_study
 SELECT s.account_id,'auto_'||r.kind||'_'||s.day,r.kind,s.day,'academic:'||s.id
 FROM academic_sessions s JOIN reward_catalog r ON r.kind IN ('COMPLETE_DAILY_MISSION','DAILY_STREAK_MAINTAINED')
 WHERE s.account_id=NEW.account_id AND s.id=NEW.session_id AND s.score>=60;
 -- A protector bridges exactly one missed UTC day; never grants an absent day's reward.
 INSERT OR IGNORE INTO academic_protections SELECT p.account_id,NEW.session_id FROM academic_perks p JOIN academic_status st ON st.account_id=p.account_id JOIN academic_sessions s ON s.account_id=p.account_id
 WHERE p.account_id=NEW.account_id AND p.protectors>0 AND s.id=NEW.session_id AND s.score>=60 AND st.last_day=date(s.day,'-2 day');
 UPDATE academic_perks SET protectors=protectors-1 WHERE account_id=NEW.account_id AND protectors>0 AND EXISTS(
 SELECT 1 FROM academic_status p JOIN academic_sessions s ON s.account_id=p.account_id
 WHERE p.account_id=NEW.account_id AND s.id=NEW.session_id AND s.score>=60 AND p.last_day=date(s.day,'-2 day'));
 UPDATE academic_status SET xp=xp+(SELECT xp_awarded FROM academic_sessions WHERE account_id=NEW.account_id AND id=NEW.session_id),
 streak=CASE WHEN last_day=(SELECT day FROM academic_sessions WHERE account_id=NEW.account_id AND id=NEW.session_id) THEN streak
 WHEN last_day=date((SELECT day FROM academic_sessions WHERE account_id=NEW.account_id AND id=NEW.session_id),'-1 day') THEN streak+1
 WHEN last_day=date((SELECT day FROM academic_sessions WHERE account_id=NEW.account_id AND id=NEW.session_id),'-2 day') AND EXISTS(
 SELECT 1 FROM academic_protections WHERE account_id=NEW.account_id AND session_id=NEW.session_id) THEN streak+1 ELSE 1 END,
 last_day=(SELECT day FROM academic_sessions WHERE account_id=NEW.account_id AND id=NEW.session_id)
 WHERE account_id=NEW.account_id AND EXISTS(SELECT 1 FROM academic_sessions WHERE account_id=NEW.account_id AND id=NEW.session_id AND score>=60);
 INSERT OR IGNORE INTO reviewed_study
 SELECT p.account_id,'auto_'||r.kind,r.kind,r.kind,'academic:'||NEW.session_id
 FROM academic_status p JOIN reward_catalog r ON (r.kind='STREAK_7_DAYS' AND p.streak>=7) OR (r.kind='STREAK_30_DAYS' AND p.streak>=30) OR (r.kind='STREAK_100_DAYS' AND p.streak>=100)
 WHERE p.account_id=NEW.account_id AND EXISTS(SELECT 1 FROM academic_sessions WHERE account_id=NEW.account_id AND id=NEW.session_id AND score>=60);
 DELETE FROM academic_submit_ops WHERE rowid=NEW.rowid;
END;
CREATE TABLE IF NOT EXISTS academic_protections (
 account_id TEXT NOT NULL,session_id TEXT NOT NULL,PRIMARY KEY(account_id,session_id)
);

COMMIT;
