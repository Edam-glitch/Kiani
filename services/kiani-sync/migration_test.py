import copy
import sqlite3
import unittest
from pathlib import Path
from migrate_history import migrate

class Migration(unittest.TestCase):
 def setUp(self):
  self.db=sqlite3.connect(":memory:")
  self.db.executescript(Path(__file__).with_name("schema.sql").read_text())
  self.a="a"*64
  self.db.execute("INSERT INTO accounts VALUES(?,1)",(self.a,))
  self.db.execute("INSERT INTO wallets VALUES(?,0)",(self.a,))
  self.db.commit()
  self.data={"version":1,"unit":"whole-koin","reviewed":True,"sourceFrozen":True,"sourceId":"old-account","targetId":self.a,"reviewRef":"audit-1","balance":20,
   "reviews":[{"id":"quiz-1","kind":"PASS_QUIZ","sourceKey":"lesson1","reviewRef":"review1","approved":True},{"id":"pending","kind":"COMPLETE_LESSON","sourceKey":"lesson2","reviewRef":"review2","approved":True}],
   "receipts":[{"id":"old-credit","kind":"earn","amount":25,"balanceAfter":25,"createdAt":1,"verified":True,"evidenceId":"quiz-1"},{"id":"old-buy","kind":"spend","amount":5,"balanceAfter":20,"createdAt":2,"verified":True,"itemId":"fruta_lulo"}],
   "stock":[{"itemId":"fruta_lulo","quantity":1,"verified":True}],"perks":{"hints":2},"archive":{"profile":{"nickname":"Estudiante"},"evaluations":[{"id":"old-result"}]}}
 def tearDown(self):self.db.close()
 def test_replay_and_pending_review(self):
  self.assertEqual(migrate(self.db,self.data)["status"],"imported")
  self.assertEqual(migrate(self.db,self.data)["status"],"already_imported")
  self.assertEqual(self.db.execute("SELECT balance FROM wallets").fetchone()[0],20)
  self.assertEqual(self.db.execute("SELECT count(*) FROM wallet_ledger").fetchone()[0],2)
  self.assertEqual(self.db.execute("SELECT count(*) FROM reviewed_study r WHERE NOT EXISTS(SELECT 1 FROM wallet_ledger l WHERE l.account_id=r.account_id AND l.operation_id='earn:'||r.evidence_id)").fetchone()[0],1)
  changed=copy.deepcopy(self.data);changed["balance"]=21
  with self.assertRaises(ValueError):migrate(self.db,changed)
 def test_migrated_pending_reward_is_creditable_exactly_once(self):
  self.data["academicStatus"]={"xp":120,"streak":7,"lastDay":"2026-01-01"}
  self.assertEqual(migrate(self.db,self.data)["balance"],20)
  self.assertEqual(self.db.execute("SELECT xp,streak,last_day FROM academic_status").fetchone(),(120,7,"2026-01-01"))
  self.db.execute("INSERT INTO device_keys VALUES(?,?,?,NULL)",(self.a,"key","public"))
  self.db.commit()
  def credit(evidence):
   self.db.execute("INSERT INTO wallet_operations VALUES(?,?,?,?,?,?)",(self.a,"key","earn:"+evidence,"earn",evidence,100))
  # Actual trigger, not an imitation: paid legacy reward is already in the canonical ledger.
  with self.assertRaises(sqlite3.IntegrityError):credit("quiz-1")
  self.db.rollback()
  self.assertEqual(self.db.execute("SELECT balance FROM wallets").fetchone()[0],20)
  credit("pending");self.db.commit()
  self.assertEqual(self.db.execute("SELECT balance FROM wallets").fetchone()[0],35)
  with self.assertRaises(sqlite3.IntegrityError):credit("pending")
  self.db.rollback()
  self.assertEqual(migrate(self.db,self.data)["status"],"already_imported")
  self.assertEqual(self.db.execute("SELECT balance FROM wallets").fetchone()[0],35)
  self.assertEqual(self.db.execute("SELECT count(*) FROM wallet_ledger").fetchone()[0],3)
 def test_rollback_and_ambiguous_units(self):
  for field,value in [("balance",21),("unit","unknown"),("sourceFrozen",False)]:
   bad=copy.deepcopy(self.data);bad[field]=value
   with self.assertRaises(ValueError):migrate(self.db,bad)
   self.assertEqual(self.db.execute("SELECT balance FROM wallets").fetchone()[0],0)
   self.assertEqual(self.db.execute("SELECT count(*) FROM reviewed_study").fetchone()[0],0)
  bad=copy.deepcopy(self.data);bad["receipts"].append(bad["receipts"][0])
  with self.assertRaises(ValueError):migrate(self.db,bad)
  self.assertEqual(self.db.execute("SELECT count(*) FROM wallet_ledger").fetchone()[0],0)
if __name__=="__main__":unittest.main()
