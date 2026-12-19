"use strict";

const assert = require("node:assert/strict");
const {spawnSync} = require("node:child_process");
const {generateKeyPairSync, sign} = require("node:crypto");
const {mkdtempSync, rmSync, writeFileSync, readFileSync} = require("node:fs");
const {tmpdir} = require("node:os");
const {join} = require("node:path");
const {test} = require("node:test");
const {initializeApp, deleteApp} = require("firebase-admin/app");
const {getAuth} = require("firebase-admin/auth");
const {getFirestore} = require("firebase-admin/firestore");
const {createRegistrationProcessor, configuredDatabaseId} = require("./apply-registration-attestation.cjs");

const projectId = "demo-kiani-registration";
const databaseId = process.env.KIANI_TEST_NAMED_DATABASE === "1" ? configuredDatabaseId() : "(default)";
const purpose = "kiani-registration/v1";
const claim = "kiani_minor_registration_authorized";

test("signed institutional evidence enables Google registration without per-account admin actions", async (t) => {
  assert.ok(process.env.FIRESTORE_EMULATOR_HOST && process.env.FIREBASE_AUTH_EMULATOR_HOST);
  const app = initializeApp({projectId});
  const auth = getAuth(app);
  const db = databaseId === "(default)" ? getFirestore(app) : getFirestore(app, databaseId);
  const otherDb = databaseId === "(default)" ? null : getFirestore(app);
  t.after(async () => {
    await db.terminate();
    if (otherDb) await otherDb.terminate();
    await deleteApp(app);
  });
  if (otherDb) {
    const xml = readFileSync(join(__dirname, "../../app/src/main/res/values/firebase_applet_config.xml"), "utf8");
    assert.equal(xml.match(/name="firestore_database_id"[^>]*>([^<]+)</)?.[1], databaseId);
  }

  const key = generateKeyPairSync("ed25519");
  const issuerPublicKey = key.publicKey.export({type: "spki", format: "pem"});
  const apply = createRegistrationProcessor({auth, db, projectId, databaseId, issuerPublicKey});
  const fixtureDir = mkdtempSync(join(tmpdir(), "kiani-reg-"));
  t.after(() => rmSync(fixtureDir, {recursive: true, force: true}));
  const keyPath = join(fixtureDir, "issuer-public.pem");
  writeFileSync(keyPath, issuerPublicKey);
  const runProcessor = (envelope, target = projectId, targetDatabase = databaseId) => spawnSync(process.execPath,
    [require.resolve("./apply-registration-attestation.cjs"), target, targetDatabase, keyPath],
    {input: envelope, encoding: "utf8", timeout: 45_000});
  const base = (googleSubject, sequence = 1) => ({purpose, projectId, databaseId, googleSubject,
    issuedAt: Date.now(), sequence});
  const grant = (subject, ageBand, sequence) => ({...base(subject, sequence), action: "grant", ageBand,
    guardianConsent: ageBand === "minor", expiresAt: Date.now() + 600_000});
  const signed = (event, privateKey = key.privateKey) => {
    const bytes = Buffer.from(JSON.stringify(event));
    return bytes.toString("base64url") + "." + sign(null, bytes, privateKey).toString("base64url");
  };
  const googleSignIn = async (subject) => {
    const url = `http://${process.env.FIREBASE_AUTH_EMULATOR_HOST}/identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=demo-key`;
    const response = await fetch(url, {method: "POST", headers: {"content-type": "application/json"},
      body: JSON.stringify({requestUri: "http://localhost", returnSecureToken: true,
        postBody: new URLSearchParams({providerId: "google.com", id_token: JSON.stringify({
          sub: subject, email: `${subject}@example.test`, email_verified: true,
        })}).toString()})});
    const identity = await response.json();
    assert.equal(response.status, 200, JSON.stringify(identity.error));
    return identity;
  };
  const adult = await googleSignIn("adult-kiani-test");
  const minor = await googleSignIn("minor-kiani-test");
  const startedAt = new Date(Date.now() - 2_000);
  const userDoc = (uid) => `users/${uid}`;
  const approvalDoc = (uid) => `registrationAuthorizations/${uid}`;
  const consentDoc = (uid) => `electronicConsents/${uid}`;
  // Same fields and server timestamp as Google's authenticated Android receipt.
  // Use the real emulator REST commit endpoint, not an Admin bypass.
  const writeConsent = async (identity, role, revoke = false) => {
    const database = `projects/${projectId}/databases/${databaseId}`;
    const name = `${database}/documents/${consentDoc(identity.localId)}`;
    const fields = revoke ? {revoked: {booleanValue: true}} : {
      role: {stringValue: role}, version: {stringValue: "consent-v1"}, revoked: {booleanValue: false},
    };
    return fetch(`http://${process.env.FIRESTORE_EMULATOR_HOST}/v1/${database}/documents:commit`, {
      method: "POST", headers: {authorization: `Bearer ${identity.idToken}`, "content-type": "application/json"},
      body: JSON.stringify({writes: [{
        update: {name, fields}, ...(revoke && {updateMask: {fieldPaths: ["revoked"]}}),
        updateTransforms: [{fieldPath: revoke ? "revokedAt" : "acceptedAt", setToServerValue: "REQUEST_TIME"}],
        currentDocument: {exists: revoke},
      }]}),
    });
  };
  const firestore = async (identity, path, fields) => {
    const root = `http://${process.env.FIRESTORE_EMULATOR_HOST}/v1/projects/${projectId}/databases/${databaseId}/documents`;
    const body = fields && {fields: Object.fromEntries(Object.entries(fields).map(([name, value]) => {
      const type = value instanceof Date ? "timestampValue" : typeof value === "number" ? "integerValue" :
        typeof value === "boolean" ? "booleanValue" : "stringValue";
      return [name, {[type]: value instanceof Date ? value.toISOString() : value}];
    }))};
    return fetch(`${root}/${path}`, {method: fields ? "PATCH" : "GET", headers: {
      authorization: `Bearer ${identity.idToken}`, "content-type": "application/json",
    }, ...(fields && {body: JSON.stringify(body)})});
  };
  const profile = (identity, age, onboardingCompleted = true) => ({userId: identity.localId,
    nickname: "Luz Ágil", age, onboardingCompleted, gender: "prefiero_no_responder",
    grade: age < 18 ? "secundaria" : "universitario", testCompleted: false,
    xp: 0, level: 1, eduCoins: 0, streakDays: 0, passingGrade: 3,
    koinPolicy: 1, createdAt: startedAt, updatedAt: new Date(Date.now() - 1_000)});
  const save = (identity, age, complete) => firestore(identity, userDoc(identity.localId), profile(identity, age, complete));
  const saveProgress = (identity, name) => firestore(identity, `${userDoc(identity.localId)}/topics/${name}`, {
    userId: identity.localId, title: "Álgebra", subject: "Matemáticas", masteryStatus: "no_estudiado",
    totalLessons: 3, completedLessons: 0, difficultyLevel: 1, createdAt: startedAt, updatedAt: startedAt,
  });
  const saveTutorMessage = (identity) => firestore(identity, `${userDoc(identity.localId)}/tutor_messages/test_message`, {
    userId: identity.localId, sender: "user", text: "Es una pregunta de práctica", createdAt: startedAt,
  });

  // Fresh federated identities can resolve their account state without provisioning or an age grant.
  assert.equal((await auth.verifyIdToken(adult.idToken)).firebase.sign_in_provider, "google.com");
  assert.equal((await firestore(adult, consentDoc(adult.localId))).status, 404);
  const receipt = await writeConsent(adult, "adult_self");
  assert.equal(receipt.status, 200, await receipt.text());
  const guardianReceipt = await writeConsent(minor, "guardian_declared");
  assert.equal(guardianReceipt.status, 200, await guardianReceipt.text());
  const ownReceipt = await firestore(adult, consentDoc(adult.localId));
  assert.equal(ownReceipt.status, 200);
  const consentFields = (await ownReceipt.json()).fields;
  assert.equal(consentFields.version.stringValue, "consent-v1");
  assert.equal(consentFields.revoked.booleanValue, false);
  assert.ok(consentFields.acceptedAt.timestampValue);
  assert.equal((await firestore(minor, consentDoc(adult.localId))).status, 403);
  if (otherDb) assert.equal((await otherDb.doc(consentDoc(adult.localId)).get()).exists, false);
  assert.equal((await firestore(adult, userDoc(adult.localId))).status, 404);
  assert.equal((await firestore(adult, userDoc(minor.localId))).status, 403);
  assert.equal((await db.doc(approvalDoc(adult.localId)).get()).exists, false);
  assert.equal((await saveProgress(adult, "before_registration")).status, 403);
  assert.equal((await saveTutorMessage(adult)).status, 403);
  assert.equal((await save(adult, 22)).status, 403);
  assert.equal((await save(minor, 17)).status, 403);
  const adultGrant = grant("adult-kiani-test", "adult");
  const otherKey = generateKeyPairSync("ed25519");
  await assert.rejects(apply(signed(adultGrant, otherKey.privateKey)), /invalid_signature/);
  await assert.rejects(apply(signed({...adultGrant, databaseId: "unapproved"})), /wrong_audience/);
  await assert.rejects(apply(signed({...adultGrant, projectId: "another-project"})), /wrong_audience/);
  await assert.rejects(apply(signed({...adultGrant, issuedAt: Date.now() - 600_000})), /stale_attestation/);
  await assert.rejects(apply(signed({...adultGrant, expiresAt: Date.now() - 1})), /invalid_expiration/);
  await assert.rejects(apply(signed({...adultGrant, email: "adversary@example.test"})), /invalid_attestation/);
  await assert.rejects(apply(signed({...grant("minor-kiani-test", "minor"), guardianConsent: false})), /missing_age_or_consent/);
  assert.equal((await db.doc(approvalDoc(adult.localId)).get()).exists, false);

  const adultEvidence = signed(adultGrant);
  const wrongTarget = runProcessor(adultEvidence, "wrong-project");
  assert.equal(wrongTarget.status, 1);
  assert.equal(wrongTarget.stderr.trim(), "invalid_qa_target");
  const wrongDatabase = runProcessor(adultEvidence, projectId, "unapproved");
  assert.equal(wrongDatabase.status, 1);
  assert.equal(wrongDatabase.stderr.trim(), "invalid_qa_target");
  const executed = runProcessor(adultEvidence);
  assert.equal(executed.status, 0, executed.stderr);
  assert.equal(executed.stdout.trim(), "applied");
  if (otherDb) assert.equal((await otherDb.doc(approvalDoc(adult.localId)).get()).exists, false);
  assert.equal(await apply(adultEvidence), "already_applied");
  await assert.rejects(apply(signed({...adultGrant, expiresAt: adultGrant.expiresAt + 1})), /conflicting_attestation/);
  assert.equal((await save(adult, 22)).status, 200);
  assert.equal((await saveProgress(adult, "after_registration")).status, 200);
  assert.equal((await saveTutorMessage(adult)).status, 403);
  const adultRelogin = await googleSignIn("adult-kiani-test");
  assert.equal(adultRelogin.localId, adult.localId);
  const adultRecovered = await firestore(adultRelogin, userDoc(adult.localId));
  assert.equal(adultRecovered.status, 200);
  const recoveredFields = (await adultRecovered.json()).fields;
  assert.equal(recoveredFields.grade.stringValue, "universitario");
  assert.equal(recoveredFields.nickname.stringValue, "Luz Ágil");
  assert.equal(Number(recoveredFields.age.integerValue), 22);
  assert.equal(recoveredFields.onboardingCompleted.booleanValue, true);
  const progressPath = `${userDoc(adult.localId)}/topics/after_registration`;
  const recoveredTopic = await firestore(adultRelogin, progressPath);
  assert.equal(recoveredTopic.status, 200);
  assert.equal((await recoveredTopic.json()).fields.title.stringValue, "Álgebra");
  assert.equal((await firestore(minor, progressPath)).status, 403);
  assert.equal((await firestore(minor, userDoc(adult.localId))).status, 403);
  assert.equal((await firestore(adult, approvalDoc(adult.localId))).status, 403);
  assert.equal((await save(minor, 18)).status, 403);

  const minorEvidence = signed(grant("minor-kiani-test", "minor"));
  assert.equal(await apply(minorEvidence), "applied");
  assert.equal((await save(minor, 17)).status, 403);
  const updatedMinor = await googleSignIn("minor-kiani-test");
  assert.equal((await auth.verifyIdToken(updatedMinor.idToken))[claim], true);
  assert.equal((await save(updatedMinor, 18)).status, 403);
  assert.equal((await save(updatedMinor, 17, false)).status, 200);
  assert.equal((await saveProgress(updatedMinor, "pending_profile")).status, 403);

  assert.equal(await apply(signed({...base("minor-kiani-test", 2), action: "revoke"})), "applied");
  assert.equal((await save(updatedMinor, 17)).status, 403);
  await assert.rejects(apply(minorEvidence), /superseded_attestation/);
  assert.equal(await apply(signed(grant("minor-kiani-test", "minor", 3))), "applied");
  const completed = await save(updatedMinor, 17);
  assert.equal(completed.status, 200, JSON.stringify((await completed.json()).error));
  assert.equal((await firestore(updatedMinor, userDoc(minor.localId))).status, 200);
  assert.equal((await saveProgress(updatedMinor, "complete_profile")).status, 200);
  assert.equal(await apply(signed({...base("minor-kiani-test", 4), action: "revoke"})), "applied");
  assert.equal((await saveProgress(updatedMinor, "withdrawn_consent")).status, 403);
  assert.equal((await saveTutorMessage(updatedMinor)).status, 403);
  assert.equal((await firestore(updatedMinor, userDoc(minor.localId))).status, 200);
  const revoked = await writeConsent(adult, "adult_self", true);
  assert.equal(revoked.status, 200, await revoked.text());
  const readRevoked = await firestore(adult, consentDoc(adult.localId));
  assert.equal(readRevoked.status, 200);
  assert.equal((await readRevoked.json()).fields.revoked.booleanValue, true);
  assert.equal((await saveProgress(adult, "receipt_revoked")).status, 403);
  assert.equal((await firestore(adult, userDoc(adult.localId))).status, 200);
  const afterRevocation = await googleSignIn("adult-kiani-test");
  assert.equal(afterRevocation.localId, adult.localId);
  const revokedAfterRelogin = await firestore(afterRevocation, consentDoc(adult.localId));
  assert.equal(revokedAfterRelogin.status, 200);
  assert.equal((await revokedAfterRelogin.json()).fields.revoked.booleanValue, true);
  assert.equal((await saveProgress(afterRevocation, "receipt_revoked_relogin")).status, 403);
  // Withdrawal suspends writes instead of silently erasing existing work.
  assert.equal((await firestore(afterRevocation, progressPath)).status, 200);
  assert.equal((await firestore(updatedMinor, progressPath)).status, 403);
});
