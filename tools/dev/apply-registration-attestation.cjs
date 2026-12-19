"use strict";

const {createHash, createPublicKey, verify} = require("node:crypto");
const {readFileSync} = require("node:fs");

const minorClaim = "kiani_minor_registration_authorized";
const maxEnvelopeBytes = 4096;
const maxAssertionAge = 5 * 60_000;
const maxGrantAge = 24 * 60 * 60_000;
const provider = "google.com";

class RegistrationError extends Error {}

function invariant(condition, code) {
  if (!condition) throw new RegistrationError(code);
}

function hasExactFields(value, fields) {
  return value !== null && typeof value === "object" && !Array.isArray(value) &&
    Object.keys(value).length === fields.length && fields.every(field => Object.hasOwn(value, field));
}

function verifyAttestation(envelope, publicKey, projectId, databaseId, now) {
  invariant(typeof envelope === "string" && Buffer.byteLength(envelope) <= maxEnvelopeBytes, "invalid_envelope");
  const parts = envelope.trim().split(".");
  invariant(parts.length === 2 && parts.every(part => /^[A-Za-z0-9_-]+$/.test(part)), "invalid_envelope");
  const [encoded, signature] = parts.map(part => Buffer.from(part, "base64url"));
  invariant(signature.length === 64 && verify(null, encoded, publicKey, signature), "invalid_signature");

  const event = JSON.parse(encoded.toString("utf8"));
  const fields = ["purpose", "projectId", "databaseId", "googleSubject", "issuedAt", "sequence", "action"];
  const grant = event?.action === "grant";
  if (grant) fields.push("ageBand", "guardianConsent", "expiresAt");
  invariant(hasExactFields(event, fields) && (grant || event.action === "revoke"), "invalid_attestation");
  invariant(event.purpose === "kiani-registration/v1" && event.projectId === projectId &&
    event.databaseId === databaseId, "wrong_audience");
  invariant(typeof event.googleSubject === "string" && /^[A-Za-z0-9_-]{1,255}$/.test(event.googleSubject) &&
    Number.isSafeInteger(event.sequence) && event.sequence > 0, "invalid_subject_or_sequence");
  invariant(Number.isSafeInteger(event.issuedAt) && event.issuedAt <= now && now - event.issuedAt <= maxAssertionAge,
    "stale_attestation");
  if (grant) {
    invariant((event.ageBand === "minor" && event.guardianConsent === true) ||
      (event.ageBand === "adult" && event.guardianConsent === false), "missing_age_or_consent");
    invariant(Number.isSafeInteger(event.expiresAt) && event.expiresAt > now &&
      event.expiresAt - event.issuedAt <= maxGrantAge, "invalid_expiration");
  }
  return {event, digest: createHash("sha256").update(encoded).digest("hex")};
}

function createRegistrationProcessor({auth, db, projectId, databaseId, issuerPublicKey, clock = Date.now}) {
  const key = createPublicKey(issuerPublicKey);
  invariant(key.asymmetricKeyType === "ed25519", "invalid_issuer_key");
  return async (envelope) => {
    const {event, digest} = verifyAttestation(envelope, key, projectId, databaseId, clock());
    // Match the issuer's independently verified Google subject to the Firebase account.
    const user = await auth.getUserByProviderUid(provider, event.googleSubject);
    invariant(/^[A-Za-z0-9_-]{1,128}$/.test(user.uid) &&
      user.providerData.some(identity => identity.providerId === provider && identity.uid === event.googleSubject) &&
      (event.action === "revoke" || !user.disabled), "ineligible_google_account");

    const authorization = db.collection("registrationAuthorizations").doc(user.uid);
    if (event.ageBand === "minor" && user.customClaims?.[minorClaim] !== true) {
      // The claim alone grants nothing. The transaction below controls current eligibility.
      await auth.setCustomUserClaims(user.uid, {...user.customClaims, [minorClaim]: true});
    }
    return db.runTransaction(async transaction => {
      const previous = (await transaction.get(authorization)).data();
      if (previous?.sequence === event.sequence) {
        invariant(previous.digest === digest, "conflicting_attestation");
        return "already_applied";
      }
      invariant(!(previous?.sequence > event.sequence), "superseded_attestation");
      if (event.action === "grant") {
        invariant(event.expiresAt > clock(), "invalid_expiration");
      }
      // Keep only eligibility and replay protection. A tombstone denies even an old Auth token.
      transaction.set(authorization, {
        sequence: event.sequence,
        digest,
        expiresAt: new Date(event.action === "grant" ? event.expiresAt : 0),
        ...(event.action === "grant" && {ageBand: event.ageBand}),
      });
      return "applied";
    });
  };
}

// The CLI is still confined to the two existing QA/demo project IDs. Accept
// the named database declared by the Android project, not an arbitrary target.
function configuredDatabaseId() {
  const configs = require("../../firebase.json").firestore;
  invariant(Array.isArray(configs), "invalid_qa_target");
  const named = configs.filter(entry => typeof entry.database === "string" && entry.database !== "(default)");
  invariant(named.length === 1 && /^[a-z][a-z0-9-]{3,62}$/.test(named[0].database), "invalid_qa_target");
  return named[0].database;
}

async function main() {
  const [projectId, databaseId, keyPath] = process.argv.slice(2);
  invariant(process.argv.length === 5 && keyPath &&
    (databaseId === "(default)" || databaseId === configuredDatabaseId()), "invalid_qa_target");
  const emulated = process.env.FIRESTORE_EMULATOR_HOST && process.env.FIREBASE_AUTH_EMULATOR_HOST;
  const remote = !process.env.FIRESTORE_EMULATOR_HOST && !process.env.FIREBASE_AUTH_EMULATOR_HOST;
  invariant((emulated && projectId === "demo-kiani-registration") ||
    (remote && projectId === "kiani-qa"), "invalid_qa_target");

  const {initializeApp, deleteApp} = require("firebase-admin/app");
  const {getAuth} = require("firebase-admin/auth");
  const {getFirestore} = require("firebase-admin/firestore");
  const app = initializeApp({projectId});
  const db = databaseId === "(default)" ? getFirestore(app) : getFirestore(app, databaseId);
  try {
    const apply = createRegistrationProcessor({auth: getAuth(app), db, projectId, databaseId,
      issuerPublicKey: readFileSync(keyPath)});
    let envelope = "";
    process.stdin.setEncoding("utf8");
    for await (const chunk of process.stdin) {
      envelope += chunk;
      invariant(Buffer.byteLength(envelope) <= maxEnvelopeBytes, "invalid_envelope");
    }
    process.stdout.write(await apply(envelope) + "\n");
  } finally {
    await db.terminate();
    await deleteApp(app);
  }
}

module.exports = {createRegistrationProcessor, configuredDatabaseId};

if (require.main === module) {
  main().catch(error => {
    // Error payloads from Auth may include account identifiers. Keep them out of logs.
    const code = error instanceof RegistrationError ? error.message :
      error.code === "auth/user-not-found" ? "google_account_not_registered" : "registration_attestation_rejected";
    process.stderr.write(code + "\n");
    process.exitCode = 1;
  });
}
