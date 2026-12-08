-- Initial isolated sync schema; not a migration of production data.
PRAGMA foreign_keys = ON;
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
CREATE TRIGGER IF NOT EXISTS wallet_operation_atomic AFTER INSERT ON wallet_operations
BEGIN
 SELECT CASE WHEN NOT EXISTS(SELECT 1 FROM device_keys WHERE account_id=NEW.account_id AND key_id=NEW.key_id AND revoked_at IS NULL) THEN RAISE(ABORT,'Inactive device') END;
 SELECT CASE WHEN NEW.kind='earn' AND NOT EXISTS(SELECT 1 FROM reviewed_study WHERE account_id=NEW.account_id AND evidence_id=NEW.reference AND NEW.operation_id='earn:'||evidence_id) THEN RAISE(ABORT,'Unreviewed evidence') END;
 SELECT CASE WHEN NEW.kind='spend' AND NOT EXISTS(SELECT 1 FROM shop_catalog c JOIN wallets w ON w.account_id=NEW.account_id WHERE c.id=NEW.reference AND w.balance>=c.price AND c.id NOT IN ('ventaja_pistas','ventaja_xp_2x','ventaja_protector_racha','ventaja_mision_especial') AND COALESCE((SELECT quantity FROM shop_stock WHERE account_id=NEW.account_id AND item_id=c.id),0)<CASE WHEN c.stackable=1 THEN 999 ELSE 1 END) THEN RAISE(ABORT,'Purchase rejected') END;
 SELECT CASE WHEN NEW.kind='consume' AND NOT EXISTS(SELECT 1 FROM shop_stock s JOIN shop_catalog c ON c.id=s.item_id WHERE s.account_id=NEW.account_id AND s.item_id=NEW.reference AND s.quantity>0 AND c.stackable=1 AND c.category IN ('comida','regalo')) THEN RAISE(ABORT,'Consumption rejected') END;
 UPDATE wallets SET balance=balance+CASE WHEN NEW.kind='earn' THEN (SELECT c.amount FROM reviewed_study r JOIN reward_catalog c ON c.kind=r.kind WHERE r.account_id=NEW.account_id AND r.evidence_id=NEW.reference) WHEN NEW.kind='spend' THEN -(SELECT price FROM shop_catalog WHERE id=NEW.reference) ELSE 0 END WHERE account_id=NEW.account_id;
 INSERT INTO wallet_ledger(account_id,operation_id,kind,item_id,amount,balance_after,created_at)
 SELECT NEW.account_id,NEW.operation_id,NEW.kind,CASE WHEN NEW.kind='spend' THEN NEW.reference ELSE NULL END,
 CASE WHEN NEW.kind='earn' THEN (SELECT c.amount FROM reviewed_study r JOIN reward_catalog c ON c.kind=r.kind WHERE r.account_id=NEW.account_id AND r.evidence_id=NEW.reference) ELSE (SELECT price FROM shop_catalog WHERE id=NEW.reference) END,balance,NEW.created_at FROM wallets WHERE account_id=NEW.account_id AND NEW.kind IN ('earn','spend');
 INSERT INTO shop_stock(account_id,item_id,quantity) SELECT NEW.account_id,NEW.reference,1 WHERE NEW.kind='spend'
 ON CONFLICT(account_id,item_id) DO UPDATE SET quantity=quantity+1;
 UPDATE shop_stock SET quantity=quantity-1 WHERE account_id=NEW.account_id AND item_id=NEW.reference AND NEW.kind='consume';
 INSERT INTO shop_consumptions SELECT NEW.account_id,NEW.operation_id,NEW.reference,NEW.created_at WHERE NEW.kind='consume';
 DELETE FROM wallet_operations WHERE account_id=NEW.account_id AND operation_id=NEW.operation_id;
END;
