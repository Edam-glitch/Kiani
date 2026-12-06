"use strict";

const {randomUUID} = require("node:crypto");
const {applyStudyCredits, documentId} = require("./credit-reviewed-study.cjs");

const dayMs = 86400000;
const maxSessionMs = 30 * 60 * 1000;
const maxAttemptsPerDay = 10;
const kinds = new Set(["lesson", "quiz", "surprise", "recall"]);
const dayKey = (now) => new Date(now).toISOString().slice(0, 10);

class AcademicError extends Error {
  constructor(status, code) {
    super(code);
    this.status = status;
  }
}

function ensure(valid, status, code) {
  if (!valid) throw new AcademicError(status, code);
}

function activityQuestions(activity) {
  const items = activity.questions;
  ensure(Array.isArray(items) && items.length >= 1 && items.length <= 20, 503, "invalid_activity");
  for (const item of items) {
    ensure(typeof item?.prompt === "string" && item.prompt.trim().length && item.prompt.length <= 1000,
      503, "invalid_activity");
    if (Object.hasOwn(item, "expectedInteger")) {
      ensure(Number.isInteger(item.expectedInteger) && Math.abs(item.expectedInteger) < 1e9 &&
        !Object.hasOwn(item, "choices") && !Object.hasOwn(item, "correct"), 503, "invalid_activity");
      continue;
    }
    ensure(Array.isArray(item.choices) && item.choices.length >= 3 && item.choices.length <= 6 &&
      item.choices.every((choice) => typeof choice === "string" && choice.trim().length && choice.length <= 250) &&
      new Set(item.choices).size === item.choices.length &&
      Number.isInteger(item.correct) && item.correct >= 0 && item.correct < item.choices.length,
    503, "invalid_activity");
  }
  return items.map(({prompt, choices, correct, expectedInteger}) =>
    expectedInteger === undefined ? {prompt, choices, correct} : {prompt, expectedInteger});
}

function requireAcademicProfile(profile, authorization) {
  ensure(profile?.onboardingCompleted === true, 403, "registration_required");
  const suspended = authorization && Object.hasOwn(authorization, "sequence") &&
    !Object.hasOwn(authorization, "ageBand");
  ensure(!suspended, 403, "processing_suspended");
  ensure(profile?.koinPolicy === 1, 403, "wallet_review_required");
}

function publicSession(id, data) {
  const questions = data.questions.map(({prompt, choices}) => choices ? {prompt, choices} : {prompt, input: "integer"});
  return {sessionId: id, expiresAt: data.expiresAt, questions};
}

async function startSession(db, uid, activityId, now) {
  const date = dayKey(now);
  const user = db.collection("users").doc(uid);
  const daily = user.collection("academicDays").doc(date);
  const activity = db.collection("academicActivities").doc(activityId);
  const eligibility = db.collection("registrationAuthorizations").doc(uid);
  return db.runTransaction(async (tx) => {
    const [owner, status, day, canonical] = await Promise.all([tx.get(user), tx.get(eligibility), tx.get(daily), tx.get(activity)]);
    requireAcademicProfile(owner.data(), status.data());
    const attempts = day.data()?.attempts || [];
    const sessions = user.collection("academicSessions");
    const existing = attempts.find((attempt) => attempt.activityId === activityId);
    if (existing) {
      const previous = (await tx.get(sessions.doc(existing.id))).data();
      ensure(previous && !previous.result && now < previous.expiresAt, 409, "activity_already_attempted");
      return publicSession(existing.id, previous);
    }
    ensure(attempts.length < maxAttemptsPerDay, 429, "daily_limit");
    const definition = canonical.data();
    ensure(definition?.enabled === true && kinds.has(definition.kind) && documentId(definition.topicId),
      403, "activity_unavailable");
    const {kind, topicId} = definition;
    const [curriculum, progress] = await Promise.all([
      tx.get(db.collection("academicCurriculum").doc(topicId)),
      tx.get(user.collection("academicTopics").doc(topicId)),
    ]);
    const lessons = curriculum.data()?.lessons;
    ensure(Array.isArray(lessons) && lessons.length > 0 && lessons.length <= 40 &&
      lessons.every(documentId) && new Set(lessons).size === lessons.length &&
      (kind !== "lesson" || lessons.includes(activityId)), 503, "invalid_curriculum");
    if (kind === "surprise") {
      ensure(Number.isSafeInteger(definition.opensAt) && Number.isSafeInteger(definition.closesAt) &&
        definition.opensAt <= now && now < definition.closesAt, 403, "activity_unavailable");
    }
    if (kind === "recall") {
      ensure(progress.data()?.firstLessonDay <= dayKey(now - 7 * dayMs), 403, "review_not_due");
    }
    const id = randomUUID();
    const expiresAt = Math.min(now + maxSessionMs, Date.parse(date) + dayMs,
      kind === "surprise" ? definition.closesAt : Infinity);
    const session = {activityId, topicId, kind, lessons, date, expiresAt, questions: activityQuestions(definition)};
    tx.set(sessions.doc(id), session);
    tx.set(daily, {attempts: [...attempts, {activityId, id}]});
    return publicSession(id, session);
  });
}

function studyRewards(session, score, topic, streak, now) {
  const {activityId, topicId, kind, lessons, date} = session;
  const completed = topic.completedLessons || [];
  const isLesson = kind === "lesson";
  const nextCompleted = isLesson && !completed.includes(activityId) ? [...completed, activityId] : completed;
  const rewards = [];
  const earn = (type, sourceKey) => rewards.push({kind: type, sourceKey});
  if (isLesson) {
    earn("COMPLETE_LESSON", activityId);
    if (completed.length === 0) earn("NEW_TOPIC_FIRST_LESSON_BONUS", topicId);
    if (lessons.every((id) => nextCompleted.includes(id))) earn("COMPLETE_TOPIC", topicId);
  }
  if (kind === "quiz") earn("PASS_QUIZ", activityId);
  if (kind === "surprise") earn("PASS_SURPRISE_EXAM", activityId);
  if (kind === "recall") earn("RECALL_OLD_TOPIC", activityId);
  if (score >= 90) earn("OUTSTANDING_GRADE_BONUS", activityId);

  if (streak.lastDay !== date) {
    const next = streak.lastDay === dayKey(now - dayMs) ? streak.days + 1 : 1;
    earn("COMPLETE_DAILY_MISSION", date);
    earn("DAILY_STREAK_MAINTAINED", date);
    if (next === 7 || next === 30 || next === 100) earn("STREAK_" + next + "_DAYS", date);
    streak = {lastDay: date, days: next};
  }
  return {rewards, streak, topic: {completedLessons: nextCompleted,
    ...(isLesson && {firstLessonDay: topic.firstLessonDay || date})}};
}

async function submitSession(db, serverTimestamp, uid, sessionId, answers, now) {
  const user = db.collection("users").doc(uid);
  const sessionRef = user.collection("academicSessions").doc(sessionId);
  const eligibility = db.collection("registrationAuthorizations").doc(uid);
  return db.runTransaction(async (tx) => {
    const session = (await tx.get(sessionRef)).data();
    ensure(session, 404, "session_not_found");
    const [profile, status] = await Promise.all([tx.get(user), tx.get(eligibility)]);
    requireAcademicProfile(profile.data(), status.data());
    const items = session.questions;
    ensure(Array.isArray(answers) && answers.length === items.length && answers.every((option, index) => {
      const item = items[index];
      return item.choices
        ? Number.isInteger(option) && option >= 0 && option < item.choices.length
        : typeof option === "string" && /^-?(0|[1-9][0-9]{0,8})$/.test(option);
    }), 400, "invalid_answers");
    if (session.result) {
      ensure(answers.every((answer, index) => answer === session.answers[index]), 409, "session_already_submitted");
      return session.result;
    }
    ensure(now < session.expiresAt && dayKey(now) === session.date, 409, "session_expired");
    const topicRef = user.collection("academicTopics").doc(session.topicId);
    const streakRef = user.collection("academicStatus").doc("streak");
    const [topic, streak] = await Promise.all([tx.get(topicRef), tx.get(streakRef)]);
    const correct = items.reduce((sum, item, index) => {
      const matches = item.choices ? item.correct === answers[index] : item.expectedInteger === Number(answers[index]);
      return sum + Number(matches);
    }, 0);
    const score = Math.floor(correct * 100 / items.length);
    const passed = score >= 60;
    let credited = 0;
    if (passed) {
      const previousStreak = streak.data() || {};
      const progression = studyRewards(session, score, topic.data() || {}, previousStreak, now);
      const credits = await applyStudyCredits(tx, serverTimestamp, user, profile.data(),
        progression.rewards.map((reward) => ({...reward, automatic: true, reviewRef: sessionId})));
      credited = credits.reduce((sum, credit) => sum + (credit.replayed ? 0 : credit.amount), 0);
      if (session.kind === "lesson") tx.set(topicRef, progression.topic);
      if (progression.streak !== previousStreak) tx.set(streakRef, progression.streak);
    }
    const result = {score, passed, credited};
    tx.update(sessionRef, {answers, result, submittedAt: serverTimestamp()});
    return result;
  });
}

async function jsonBody(request) {
  ensure(request.headers["content-type"]?.split(";")[0] === "application/json", 415, "expected_json");
  const chunks = [];
  let size = 0;
  for await (const chunk of request) {
    size += chunk.length;
    ensure(size <= 8192, 413, "request_too_large");
    chunks.push(chunk);
  }
  try {
    const data = JSON.parse(Buffer.concat(chunks));
    ensure(data && typeof data === "object" && !Array.isArray(data), 400, "invalid_json");
    return data;
  } catch {
    throw new AcademicError(400, "invalid_json");
  }
}

function createAcademicApi({db, auth, appCheck, serverTimestamp, clock = Date.now}) {
  // The local API accepts Auth emulator identities only while both emulators are active.
  const local = Boolean(process.env.FIREBASE_AUTH_EMULATOR_HOST && process.env.FIRESTORE_EMULATOR_HOST);
  if ((local && !auth.app.options.projectId?.startsWith("demo-")) ||
      (!local && (!appCheck || process.env.FIREBASE_AUTH_EMULATOR_HOST || process.env.FIRESTORE_EMULATOR_HOST))) {
    throw new Error("Firebase Auth and App Check on the same trusted project are required.");
  }
  return async (request, response) => {
    const send = (status, payload) => {
      response.writeHead(status, {"content-type": "application/json", "cache-control": "no-store"});
      response.end(JSON.stringify(payload));
    };
    try {
      const start = request.url === "/v1/academic/sessions";
      const submit = request.url === "/v1/academic/submissions";
      ensure(request.method === "POST" && (start || submit), 404, "not_found");
      const bearer = /^Bearer ([^\s]+)$/.exec(request.headers.authorization || "");
      ensure(bearer, 401, "invalid_identity");
      const identity = await auth.verifyIdToken(bearer[1], !local).catch(() => null);
      ensure(documentId(identity?.uid) && identity.firebase?.sign_in_provider === "google.com", 401, "invalid_identity");
      if (!local) {
        const token = request.headers["x-firebase-appcheck"];
        const attestation = typeof token === "string" && await appCheck.verifyToken(token).catch(() => null);
        ensure(attestation, 403, "invalid_attestation");
        const admission = (await db.collection("academicAccess").doc(identity.uid).get()).data();
        ensure(admission?.enabled === true &&
          Number.isSafeInteger(admission.expiresAt) && admission.expiresAt > clock(), 403, "access_not_approved");
      }
      const data = await jsonBody(request);
      if (start) {
        ensure(documentId(data.activityId) && Object.keys(data).length === 1, 400, "invalid_activity");
        return send(200, await startSession(db, identity.uid, data.activityId, clock()));
      }
      ensure(documentId(data.sessionId) && Array.isArray(data.answers) &&
        Object.keys(data).length === 2, 400, "invalid_submission");
      return send(200, await submitSession(db, serverTimestamp, identity.uid, data.sessionId, data.answers, clock()));
    } catch (error) {
      send(error instanceof AcademicError ? error.status : 503,
        {error: error instanceof AcademicError ? error.message : "academic_service_unavailable"});
    }
  };
}

module.exports = {createAcademicApi};
