"""Offline reconciliation of a trusted, reviewed export into an isolated SQLite copy.
No network, credentials, Firestore writes, or production database access.
The operator must freeze the source and establish the old-to-new account mapping.
"""
import argparse
import datetime
import os
import hashlib
import json
import re
import sqlite3
from pathlib import Path

ID = re.compile(r"^[A-Za-z0-9_-]{1,128}$")
def canonical(value):
    return json.dumps(value, sort_keys=True, separators=(",", ":"), ensure_ascii=False)
def integer(value, low=0, high=10_000_000):
    if type(value) is not int or not low <= value <= high:
        raise ValueError("Invalid integer")
    return value
def identifier(value):
    if not isinstance(value,str) or not ID.fullmatch(value):
        raise ValueError("Invalid identifier")
    return value
def migrate(db, data):
    # The input is an offline operator-reviewed artifact, never a client request.
    if data.get("version") != 1 or data.get("unit") != "whole-koin" or data.get("reviewed") is not True or data.get("sourceFrozen") is not True:
        raise ValueError("Missing reviewed source freeze or unambiguous units")
    source=identifier(data["sourceId"])
    target=identifier(data["targetId"])
    if not re.fullmatch("[a-f0-9]{64}",target): raise ValueError("Invalid target")
    review_ref=identifier(data["reviewRef"])
    balance=integer(data["balance"])
    receipts=data["receipts"]; stock=data["stock"]; reviews=data["reviews"]
    if not all(isinstance(x,list) for x in (receipts,stock,reviews)):raise ValueError("Invalid records")
    digest=hashlib.sha256(canonical(data).encode()).hexdigest()
    db.execute("BEGIN IMMEDIATE")
    try:
        db.execute("CREATE TABLE IF NOT EXISTS legacy_migration(source_id TEXT PRIMARY KEY,target_id TEXT NOT NULL UNIQUE,digest TEXT NOT NULL,review_ref TEXT NOT NULL,archive TEXT NOT NULL)")
        old=db.execute("SELECT target_id,digest FROM legacy_migration WHERE source_id=?",(source,)).fetchone()
        if old:
            if tuple(old)!=(target,digest):raise ValueError("Conflicting replay")
            db.rollback();return {"status":"already_imported","balance":balance}
        current=db.execute("SELECT balance FROM wallets WHERE account_id=?",(target,)).fetchone()
        if current is None or current[0]!=0 or any(db.execute("SELECT 1 FROM "+table+" WHERE account_id=? LIMIT 1",(target,)).fetchone() for table in ("wallet_ledger","reviewed_study","shop_stock","academic_status","academic_perks","academic_sessions","shop_consumptions")):
            raise ValueError("Target is not empty; reconciliation required")
        by_id={}
        keys=set()
        for r in reviews:
            rid=identifier(r["id"]);kind=identifier(r["kind"]);key=identifier(r["sourceKey"])
            if rid in by_id or (kind,key) in keys or (kind.startswith("STREAK_") and any(k[0]==kind for k in keys)):raise ValueError("Duplicate review")
            if not db.execute("SELECT 1 FROM reward_catalog WHERE kind=?",(kind,)).fetchone():raise ValueError("Unknown reward")
            if not r.get("reviewRef") or r.get("approved") is not True:raise ValueError("Unreviewed")
            by_id[rid]=r;keys.add((kind,key))
            db.execute("INSERT INTO reviewed_study VALUES(?,?,?,?,?)",(target,rid,kind,key,identifier(r["reviewRef"])))
        running=0; seen=set(); credited=set()
        for r in receipts:
            rid=identifier(r["id"]);kind=r["kind"];amount=integer(r["amount"],1,2500);date=integer(r["createdAt"],0,9_007_199_254_740_991)
            if rid in seen or r.get("verified") is not True:raise ValueError("Duplicate/unverified receipt")
            seen.add(rid)
            if kind=="earn":
                evid=identifier(r["evidenceId"])
                if evid in credited or evid not in by_id:raise ValueError("Duplicate/unreviewed credit")
                expected=db.execute("SELECT amount FROM reward_catalog WHERE kind=?",(by_id[evid]["kind"],)).fetchone()[0]
                if amount!=expected:raise ValueError("Wrong reward")
                credited.add(evid);operation="earn:"+evid;item=None;running+=amount
            elif kind=="spend":
                item=identifier(r["itemId"]);price=db.execute("SELECT price FROM shop_catalog WHERE id=?",(item,)).fetchone()
                if price is None or price[0]!=amount:raise ValueError("Wrong price")
                operation="legacy-spend:"+rid;running-=amount
            else:raise ValueError("Unknown receipt")
            if running!=integer(r["balanceAfter"]):raise ValueError("Broken balance chain")
            db.execute("INSERT INTO wallet_ledger VALUES(?,?,?,?,?,?,?)",(target,operation,kind,item,amount,running,date))
        if running!=balance:raise ValueError("Balance mismatch")
        for r in stock:
            item=identifier(r["itemId"]);qty=integer(r["quantity"],0,999)
            catalog=db.execute("SELECT stackable FROM shop_catalog WHERE id=?",(item,)).fetchone()
            if catalog is None or (not catalog[0] and qty>1) or r.get("verified") is not True:raise ValueError("Invalid inventory")
            db.execute("INSERT INTO shop_stock VALUES(?,?,?)",(target,item,qty))
        perks=data.get("perks",{})
        db.execute("INSERT INTO academic_perks VALUES(?,?,?,?)",(target,integer(perks.get("hints",0),0,2997),integer(perks.get("multipliers",0),0,2997),integer(perks.get("protectors",0),0,999)))
        progression=data.get("academicStatus")
        if progression is not None:
            xp=integer(progression["xp"],0,100_000_000)
            streak=integer(progression["streak"],0,100_000)
            last_day=progression["lastDay"]
            if last_day:
                if datetime.date.fromisoformat(last_day).isoformat()!=last_day:raise ValueError("Invalid last day")
            elif streak:raise ValueError("Streak needs verified date")
            db.execute("INSERT INTO academic_status(account_id,xp,streak,last_day) VALUES(?,?,?,?)",(target,xp,streak,last_day))
        db.execute("UPDATE wallets SET balance=? WHERE account_id=?",(balance,target))
        # Retain original records (including profile, evaluations, pet, unknown fields) unchanged.
        # Never expose this archive through public HTTP routes; encrypt the offline database at rest.
        db.execute("INSERT INTO legacy_migration VALUES(?,?,?,?,?)",(source,target,digest,review_ref,canonical(data)))
        db.commit();return {"status":"imported","balance":balance,"receipts":len(receipts),"reviews":len(reviews)}
    except BaseException:
        db.rollback();raise

if __name__=="__main__":
    p=argparse.ArgumentParser()
    p.add_argument("export",type=Path);p.add_argument("isolated_db",type=Path)
    p.add_argument("--apply-to-copy",action="store_true")
    args=p.parse_args()
    # Dry run is default; input DB is opened read-only and copied to memory.
    source=sqlite3.connect(args.isolated_db.resolve().as_uri()+"?mode=ro",uri=True)
    data=json.loads(args.export.read_text())
    copy=sqlite3.connect(":memory:");source.backup(copy);source.close()
    copy.execute("PRAGMA foreign_keys=ON")
    print(json.dumps(migrate(copy,data)))
    if args.apply_to_copy:
        # Explicitly named isolated output, never modify the supplied database.
        out=args.isolated_db.with_name(args.isolated_db.name+".reconciled")
        # Exclusive, private destination. Never overwrite an earlier copy.
        fd=os.open(out,os.O_CREAT|os.O_EXCL|os.O_WRONLY,0o600);os.close(fd)
        with sqlite3.connect(out) as destination:copy.backup(destination)
