#!/usr/bin/env python3
"""Generate an opt-in, temporary test ruleset. Never deploy automatically."""
from pathlib import Path
import json

root = Path(__file__).resolve().parents[2]
source = (root / "firestore.rules").read_text()
anchor = "    match /users/{userId} {"
assert source.count(anchor) == 1
helpers = """    // TEMPORARY INTERNAL TEST ONLY. Remove by restoring firestore.rules.
    function testGrantMatches(data) {
      return request.auth != null &&
             request.auth.token.email_verified == true &&
             request.auth.token.firebase.sign_in_provider == 'google.com' &&
             request.auth.token.email == data.email &&
             data.enabled == true && data.amount == 5000 &&
             data.claimedUid == '';
    }

    function validInitialTestGrant(userId) {
      let grant = /databases/$(database)/documents/internalTesting/initialCoins;
      return exists(grant) && testGrantMatches(get(grant).data) &&
             getAfter(grant).data.claimedUid == userId &&
             getAfter(grant).data.claimedAt == request.time;
    }

    match /internalTesting/initialCoins {
      allow get: if testGrantMatches(resource.data);
      allow list, create, delete: if false;
      allow update: if testGrantMatches(resource.data) &&
                    request.resource.data.diff(resource.data).affectedKeys().hasOnly(['claimedUid', 'claimedAt']) &&
                    incoming().claimedUid == request.auth.uid &&
                    incoming().claimedAt == request.time &&
                    !exists(/databases/$(database)/documents/users/$(request.auth.uid)) &&
                    getAfter(/databases/$(database)/documents/users/$(request.auth.uid)).data.eduCoins == 5000 &&
                    getAfter(/databases/$(database)/documents/users/$(request.auth.uid)).data.onboardingCompleted == true &&
                    getAfter(/databases/$(database)/documents/users/$(request.auth.uid)).data.testCompleted == false;
    }

"""
rules = source.replace(anchor, helpers + anchor)
old = "incoming().eduCoins == 0 &&"
assert rules.count(old) == 1
rules = rules.replace(old, "(incoming().eduCoins == 0 || (incoming().eduCoins == 5000 && validInitialTestGrant(userId))) &&")
dest = root / "build/test-grant"
dest.mkdir(parents=True, exist_ok=True)
(dest / "firestore.rules").write_text(rules)
config = json.loads((root / "firebase.json").read_text())
# Keep the database name and all existing production security checks intact.
for db in config["firestore"]:
    db["rules"] = "firestore.rules"
(dest / "firebase.json").write_text(json.dumps(config, indent=2) + "\n")
print("Temporary test rules generated in build/test-grant; no changes deployed.")
print("Trusted administrator must create internalTesting/initialCoins with enabled=true, email=exact verified tester, amount=5000, claimedUid='' before using these rules.")
print("Restore original firestore.rules and remove the grant after the test.")
