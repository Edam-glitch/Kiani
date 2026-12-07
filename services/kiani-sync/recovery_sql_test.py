import sqlite3
from pathlib import Path
db=sqlite3.connect(":memory:")
db.executescript(Path(__file__).with_name("schema.sql").read_text())
db.execute("INSERT INTO accounts VALUES ('a',1)")
db.execute("INSERT INTO device_keys VALUES ('a','old','pub',NULL)")
db.execute("INSERT INTO recovery_keys VALUES ('a','secret',1)")
db.execute("INSERT INTO auth_sessions VALUES ('hash','a','old',999)")
db.execute("INSERT INTO auth_challenges VALUES ('nonce','a','old',999)")
def recover(key,old,new):
    db.execute("INSERT INTO recovery_operations VALUES (?,?,?,?,?,?)",(key,'a',old,new,'pub2',2))
def reject(key,old,new):
    try: recover(key,old,new)
    except sqlite3.IntegrityError: return
    raise AssertionError("Recovery should fail")
reject('new','wrong','next')
reject('old','secret','next')
assert db.execute("SELECT verifier FROM recovery_keys").fetchone()==('secret',)
assert db.execute("SELECT count(*) FROM auth_sessions").fetchone()==(1,)
recover('new','secret','next')
assert db.execute("SELECT verifier FROM recovery_keys").fetchone()==('next',)
assert db.execute("SELECT revoked_at FROM device_keys WHERE key_id='old'").fetchone()==(2,)
for table in ('auth_sessions','auth_challenges','recovery_operations'):
    assert db.execute("SELECT count(*) FROM "+table).fetchone()==(0,)
reject('another','secret','third')
print("SQLite recovery: invalid verifier, rollback, rotation, revocation and replay checks passed")
