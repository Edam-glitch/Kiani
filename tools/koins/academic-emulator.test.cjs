"use strict";

const assert = require("node:assert/strict");
const {once} = require("node:events");
const {existsSync} = require("node:fs");
const {createServer} = require("node:http");
const {test} = require("node:test");

test("an authenticated student earns only server-scored rewards, once per activity and milestone", async (t) => {
  assert.ok(existsSync(require.resolve("./credit-reviewed-study.cjs").replace("credit-reviewed-study", "academic-api")),
    "the authoritative academic API is missing");
  assert.ok(process.env.FIRESTORE_EMULATOR_HOST && process.env.FIREBASE_AUTH_EMULATOR_HOST,
    "run against the Firestore and Auth emulators");
  const {initializeApp, deleteApp} = require("firebase-admin/app");
  const {getFirestore, FieldValue} = require("firebase-admin/firestore");
  const {getAuth} = require("firebase-admin/auth");
  const {createAcademicApi} = require("./academic-api.cjs");
  const {rewardKey, rewards} = require("./credit-reviewed-study.cjs");
  const projectId = "demo-kiani-academic";
  const app = initializeApp({projectId});
  const auth = getAuth(app);
  const db = getFirestore(app);
  t.after(async () => { await db.terminate(); await deleteApp(app); });

  const signIn = async (subject) => {
    const response = await fetch(`http://${process.env.FIREBASE_AUTH_EMULATOR_HOST}/identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=demo-key`, {method: "POST",
      headers: {"content-type": "application/json"}, body: JSON.stringify({requestUri: "http://localhost", returnSecureToken: true,
        postBody: new URLSearchParams({providerId: "google.com", id_token: JSON.stringify({
          sub: subject, email: `${subject}@example.test`, email_verified: true,
        })}).toString()})});
    assert.equal(response.status, 200);
    return response.json();
  };
  const student = await signIn("academic-student");
  const stranger = await signIn("academic-stranger");
  const profile = db.collection("users").doc(student.localId);
  await profile.set({userId: student.localId, onboardingCompleted: true, koinPolicy: 1, eduCoins: 0});
  const initial = Date.UTC(2026, 0, 1, 12);
  let now = initial;
  const day = 24 * 60 * 60 * 1000;
  const server = createServer(createAcademicApi({
    db, auth, serverTimestamp: FieldValue.serverTimestamp, clock: () => now,
  }));
  server.listen(0, "127.0.0.1");
  await once(server, "listening");
  t.after(() => server.close());
  const api = async (path, data, identity = student) => {
    const response = await fetch(`http://127.0.0.1:${server.address().port}/v1/academic/${path}`, {
      method: "POST", headers: {"content-type": "application/json",
        ...(identity && {authorization: "Bearer " + identity.idToken})}, body: JSON.stringify(data),
    });
    return {status: response.status, body: await response.json()};
  };

  const question = {prompt: "Una receta para dos personas usa cuatro frutas. ¿Cuántas necesitas para cuatro personas?",
    choices: ["Ocho", "Cuatro", "Seis", "Diez"], correct: 0};
  const activity = (kind, details = {}) => ({enabled: true, kind, topicId: "proporciones",
    questions: [question], ...details});
  const activityDoc = (id) => db.collection("academicActivities").doc(id);
  await Promise.all([
    db.collection("academicCurriculum").doc("proporciones").set({lessons: ["receta", "doble"]}),
    activityDoc("receta").set(activity("lesson")),
    activityDoc("doble").set(activity("lesson")),
    activityDoc("quiz").set(activity("quiz")),
    activityDoc("repaso").set(activity("recall")),
    activityDoc("sorpresa").set(activity("surprise", {opensAt: initial + 8 * day, closesAt: initial + 9 * day})),
    activityDoc("abierta").set(activity("open")),
    activityDoc("respuesta_entera").set(activity("quiz", {questions: [
      {prompt: "Una cuadrícula tiene 12 filas y 14 columnas. ¿Cuántas casillas tiene?", expectedInteger: 168},
    ]})),
  ]);
  const start = (activityId, who) => api("sessions", {activityId}, who);
  const submit = (sessionId, answers, who) => api("submissions", {sessionId, answers}, who);
  assert.equal((await start("receta", null)).status, 401);
  assert.equal((await start("receta", {idToken: "forged"})).status, 401);
  assert.equal((await start("repaso")).status, 403);
  assert.equal((await start("sorpresa")).status, 403);
  assert.equal((await start("abierta")).status, 403);
  assert.deepEqual(await start("receta", stranger), {status: 403, body: {error: "registration_required"}});

  const readPrivate = async (path) => {
    const url = `http://${process.env.FIRESTORE_EMULATOR_HOST}/v1/projects/${projectId}/databases/(default)/documents/${path}`;
    const response = await fetch(url, {headers: {authorization: "Bearer " + student.idToken}});
    assert.equal(response.status, 403);
  };
  await readPrivate("academicActivities/receta");

  const begun = await start("receta");
  assert.equal(begun.status, 200, JSON.stringify(begun.body));
  const session = begun.body;
  assert.deepEqual(Object.keys(session.questions[0]).sort(), ["choices", "prompt"]);
  await readPrivate(`users/${student.localId}/academicSessions/${session.sessionId}`);
  assert.equal((await start("receta")).body.sessionId, session.sessionId);
  assert.equal((await submit(session.sessionId, [0], stranger)).status, 404);
  assert.equal((await api("submissions", {sessionId: session.sessionId, answers: [0], grade: 100, coins: 5000})).status, 400);
  assert.equal((await submit(session.sessionId, [4])).status, 400);
  await activityDoc("receta").update({questions: [{...question, correct: 1}]});
  const both = await Promise.all([submit(session.sessionId, [0]), submit(session.sessionId, [0])]);
  assert.ok(both.every((result) => result.status === 200 && result.body.score === 100), JSON.stringify(both));
  assert.equal((await submit(session.sessionId, [1])).status, 409);
  assert.equal((await profile.get()).data().eduCoins, 110);
  await activityDoc("receta").update({questions: [question]});
  const miss = await start("quiz");
  assert.equal((await submit(miss.body.sessionId, [2])).body.passed, false);
  assert.equal((await profile.get()).data().eduCoins, 110);
  assert.equal((await start("quiz")).status, 409);

  for (let offset = 1; offset < 100; offset++) {
    now = initial + offset * day;
    for (const id of ({"1": ["doble", "quiz"], "8": ["sorpresa", "repaso"]}[offset] || ["receta"])) {
      const next = await start(id);
      assert.equal(next.status, 200, JSON.stringify(next.body));
      const result = await submit(next.body.sessionId, [0]);
      assert.equal(result.status, 200, JSON.stringify(result.body));
    }
  }

  const numeric = await start("respuesta_entera");
  assert.equal(numeric.status, 200, JSON.stringify(numeric.body));
  assert.deepEqual(Object.keys(numeric.body.questions[0]).sort(), ["input", "prompt"]);
  assert.equal((await submit(numeric.body.sessionId, ["168.0"])).status, 400);
  const numericResult = await submit(numeric.body.sessionId, ["168"]);
  assert.deepEqual(numericResult.body, {score: 100, passed: true, credited: 65});

  const limitedActivities = Array.from({length: 9}, (_, index) => "limite_" + index);
  await Promise.all(limitedActivities.map((id) => activityDoc(id).set(activity("quiz"))));
  for (const id of limitedActivities.slice(0, 8)) assert.equal((await start(id)).status, 200);
  assert.equal((await start(limitedActivities[8])).status, 429);
  const expiring = (await start(limitedActivities[0])).body;
  now += 31 * 60 * 1000;
  assert.equal((await submit(expiring.sessionId, [0])).status, 409);

  const expected = {
    COMPLETE_LESSON: "receta", COMPLETE_TOPIC: "proporciones", NEW_TOPIC_FIRST_LESSON_BONUS: "proporciones",
    PASS_QUIZ: "quiz", OUTSTANDING_GRADE_BONUS: "receta", PASS_SURPRISE_EXAM: "sorpresa",
    RECALL_OLD_TOPIC: "repaso", COMPLETE_DAILY_MISSION: "2026-01-01",
    DAILY_STREAK_MAINTAINED: "2026-01-01", STREAK_7_DAYS: "2026-01-07",
    STREAK_30_DAYS: "2026-01-30", STREAK_100_DAYS: "2026-04-10",
  };
  const receipts = await profile.collection("transactions").get();
  for (const [kind, source] of Object.entries(expected)) {
    const receipt = receipts.docs.find((entry) => entry.id === rewardKey(kind, source));
    assert.equal(receipt?.data().amount, rewards[kind][0], kind);
    assert.equal(receipt.data().koinVerified, true);
  }
  assert.equal((await profile.get()).data().eduCoins, receipts.docs.reduce((sum, doc) => sum + doc.data().amount, 0));
  const balance = (await profile.get()).data().eduCoins;
  await db.collection("registrationAuthorizations").doc(student.localId).set({sequence: 2, expiresAt: new Date(0)});
  assert.deepEqual(await start("receta"), {status: 403, body: {error: "processing_suspended"}});
  assert.deepEqual(await submit(session.sessionId, [0]), {status: 403, body: {error: "processing_suspended"}});
  assert.equal((await profile.get()).data().eduCoins, balance);
});
