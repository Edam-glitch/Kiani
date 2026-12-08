import sqlite3
from pathlib import Path

sql = Path(__file__).with_name("qa-initialize.sql").read_text()
db = sqlite3.connect(":memory:")
db.executescript(sql)
assert db.execute("PRAGMA integrity_check").fetchone() == ("ok",)
assert not db.execute("PRAGMA foreign_key_check").fetchall()
for table, count in [("accounts", 0), ("shop_catalog", 20), ("reward_catalog", 12)]:
    assert db.execute("SELECT count(*) FROM " + table).fetchone() == (count,)
print("Empty initialization passed")
for existing in [db, sqlite3.connect(":memory:")]:
    if existing is not db:
        existing.executescript("CREATE TABLE sentinel(value TEXT); INSERT INTO sentinel VALUES ('preserve');")
    before = list(existing.iterdump())
    try:
        existing.executescript(sql)
    except sqlite3.Error:
        existing.rollback()
    else:
        raise AssertionError("Nonempty database must be rejected")
    assert list(existing.iterdump()) == before
print("Nonempty rejection and preservation passed")
broken = sqlite3.connect(":memory:")
try:
    broken.executescript(sql.replace("COMMIT;", "SELECT * FROM nonexistent_qa_table; COMMIT;"))
except sqlite3.Error:
    broken.rollback()
else:
    raise AssertionError("Expected failure")
assert broken.execute("SELECT count(*) FROM sqlite_schema").fetchone() == (0,)
print("Rollback after installation failure passed")
