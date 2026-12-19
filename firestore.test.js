const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const assert = require("node:assert/strict");
const firebase = require("firebase/compat/app").default;
require("firebase/compat/firestore");
const serverTimestamp = firebase.firestore.FieldValue.serverTimestamp;
const { creditReviewedStudy, rewardKey, reconcileReviewedWallet } = require("./tools/koins/credit-reviewed-study.cjs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_10";
const BOB_UID = "bob_student_11";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

test("canonical Firestore prices and quantities match the Android catalog", () => {
  const kotlin = fs.readFileSync(
    "app/src/main/java/com/example/data/model/ShopCatalog.kt", "utf8"
  );
  const offers = [...kotlin.matchAll(/catalogId = "([^"]+)"[\s\S]*?price = (\d+)L,[\s\S]*?category = ShopCategory\.(\w+),[\s\S]*?consumable = (true|false),/g)]
    .map(([, id, price, category, stackable]) => [id, Number(price), category.toLowerCase(), stackable === "true"]);
  const rules = [...fs.readFileSync("firestore.rules", "utf8").matchAll(/'([^']+)': \[(\d+), '([^']+)', (true|false)\]/g)]
    .map(([, id, price, category, stackable]) => [id, Number(price), category, stackable === "true"]);
  assert.ok(offers.length > 0);
  assert.deepEqual(rules.sort(), offers.sort());
});

function googleAccount(uid, minorAuthorization = true, tutorQa = false) {
  return testEnv.authenticatedContext(uid, {
    firebase: {sign_in_provider: "google.com"},
    kiani_minor_registration_authorized: minorAuthorization,
    kiani_adult_ai_qa: tutorQa
  }).firestore();
}

async function authorizeRegistration(uid, ageBand, expiresAt = new Date(Date.now() + 600_000)) {
  await testEnv.withSecurityRulesDisabled(ctx =>
    ctx.firestore().doc(`registrationAuthorizations/${uid}`).set({ageBand, expiresAt}));
}

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validProfilePayload(uid, ts = pastDate()) {
  return {
    userId: uid,
    nickname: "Valentina",
    age: 16,
    gender: "femenino",
    grade: "decimo",
    onboardingCompleted: true,
    testCompleted: false,
    primaryApproach: "experiencial",
    secondaryApproaches: ["activo", "problemas"],
    approachScores: { experiencial: 78, activo: 65 },
    strengths: ["Aprende resolviendo casos reales"],
    strategies: ["Simulaciones y ejemplos cotidianos"],
    profileExplanation: "Aprendes mejor conectando conceptos con situaciones prácticas.",
    confidencePercent: 84,
    evolutionNotice: "",
    xp: 0,
    level: 1,
    eduCoins: 0,
    koinPolicy: 1,
    streakDays: 0,
    longestStreak: 0,
    streakProtectors: 0,
    xpMultiplierRemaining: 0,
    extraHints: 2,
    dailyGoalLessons: 2,
    dailyLessonsCompleted: 0,
    lastActiveDate: "2026-11-27",
    activeDates: ["2026-11-27"],
    passingGrade: 3.0,
    unlockedBadges: ["primer_paso"],
    completedMissionsDate: "2026-11-27",
    completedMissionIds: [],
    claimedStreakMilestones: [],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPetPayload(uid, ts = pastDate()) {
  return {
    userId: uid,
    name: "Chispita",
    hatched: true,
    stage: "bebe",
    food: 85,
    happiness: 90,
    energy: 80,
    hygiene: 90,
    fitness: 70,
    education: 75,
    rest: 85,
    affection: 95,
    intelligence: 15,
    strength: 10,
    creativity: 12,
    agility: 11,
    curiosity: 18,
    petXp: 25,
    equippedSkin: "skin_default",
    equippedOutfit: "",
    equippedDecor: "",
    houseExpanded: false,
    unlockedAnimations: ["saludo"],
    lastDialogue: "¡Hoy aprendimos algo nuevo juntos!",
    memories: ["Nacimiento tras descubrir perfil experiencial"],
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
    await authorizeRegistration(ALICE_UID, "minor");
  }
});

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("topics").get()
  );
});

test("Owner can create, read, and partially update StudentProfile; ghost fields & future timestamps rejected", async () => {
  const aliceDb = googleAccount(ALICE_UID);
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Valid gamification update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 120,
      level: 2,
      streakDays: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 200,
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 150,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject listing /users root collection
  await assertFails(aliceDb.collection("users").get());
});

test("Cross-user isolation: Bob cannot read or mutate Alice's profile or subcollections", async () => {
  const aliceDb = googleAccount(ALICE_UID);
  const bobDb = googleAccount(BOB_UID);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pets")
      .doc("companion")
      .set(validPetPayload(ALICE_UID))
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ nickname: "Hacker", updatedAt: pastDate() })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("pets").get()
  );
});

test("VirtualPet, LearningTopic, Inventory, Evaluation, Transaction, and TutorMessage lifecycle", async () => {
  const aliceDb = googleAccount(ALICE_UID);
  const ts = pastDate(8000);
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}`).set(validProfilePayload(ALICE_UID, ts)));

  // Pet create & care update
  const petRef = aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("companion");
  await assertSucceeds(petRef.set(validPetPayload(ALICE_UID, ts)));
  await assertSucceeds(
    petRef.update({ food: 100, happiness: 95, updatedAt: pastDate(1000) })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").get()
  );

  // Topic create, list, & mastery update
  const topicRef = aliceDb.collection("users").doc(ALICE_UID).collection("topics").doc("topic_tutela");
  await assertSucceeds(
    topicRef.set({
      userId: ALICE_UID,
      title: "Qué es una acción de tutela",
      subject: "Constitución y Democracia",
      summary: "Mecanismo constitucional colombiano para proteger derechos fundamentales.",
      masteryStatus: "en_aprendizaje",
      recommendedApproach: "experiencial",
      totalLessons: 4,
      completedLessons: 1,
      lessonTitles: ["¿Qué protege?", "Cuándo procede", "Caso práctico", "Reto final"],
      bestGrade: 4.5,
      averageGrade: 4.5,
      attemptsCount: 1,
      difficultyLevel: 2,
      reviewIntervalDays: 1,
      nextReviewEpochMs: Date.now() + 86400000,
      firstLessonBonusClaimed: true,
      topicCompletionBonusClaimed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    topicRef.update({
      masteryStatus: "comprendido",
      completedLessons: 2,
      reviewIntervalDays: 3,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("topics").get()
  );

  // Reject topic with @DocumentId "id" key inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("topics").doc("topic_bad").set({
      id: "topic_bad",
      userId: ALICE_UID,
      title: "Bad Topic",
      subject: "Matemáticas",
      masteryStatus: "no_estudiado",
      totalLessons: 3,
      completedLessons: 0,
      difficultyLevel: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // EvaluationRecord create succeeds; update forbidden (immutable grades)
  const evalRef = aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("eval_1");
  await assertSucceeds(
    evalRef.set({
      userId: ALICE_UID,
      topicId: "topic_tutela",
      topicTitle: "Qué es una acción de tutela",
      evaluationType: "quiz_leccion",
      approachUsed: "experiencial",
      grade: 4.6,
      passed: true,
      correctCount: 4,
      totalCount: 5,
      aiFeedback: "Excelente aplicación del artículo 86 de la Constitución.",
      weakConcepts: ["Plazo de 10 días"],
      createdAt: ts,
    })
  );
  await assertFails(evalRef.update({ grade: 5.0 }));

  // Out-of-range Colombian grade (> 5.0) rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("eval_invalid").set({
      userId: ALICE_UID,
      topicId: "topic_tutela",
      topicTitle: "Qué es una acción de tutela",
      evaluationType: "quiz_leccion",
      grade: 5.5,
      passed: true,
      correctCount: 5,
      totalCount: 5,
      createdAt: ts,
    })
  );

  // CoinTransaction append-only (update & delete forbidden)
  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_lesson_1");
  await assertFails(
    txRef.set({
      userId: ALICE_UID,
      txType: "earn",
      amount: 15,
      reason: "Lección completada",
      referenceKey: "tx_lesson_1",
      balanceAfter: 15,
      createdAt: ts,
    })
  );
  await assertFails(txRef.update({ amount: 9999 }));
  await assertFails(txRef.delete());

  const invRef = aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("fruta_lulo");
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(invRef.path).set({
      userId: ALICE_UID, catalogId: "fruta_lulo", name: "Lulo fresco", category: "comida",
      quantity: 2, equipped: false, createdAt: ts, updatedAt: ts, koinVerified: true,
    });
  });
  await assertSucceeds(invRef.update({ quantity: 1, updatedAt: pastDate(1000) }));
  await assertFails(invRef.update({ quantity: 2, updatedAt: pastDate(1000) }));

  // Tutor history is restricted to the separate adult QA scope.
  const path = "tutor_messages/msg_1";
  const message = (uid) => ({userId: uid, sender: "user", text: "¿Qué es una palabra esdrújula?", createdAt: ts});
  await assertFails(googleAccount(ALICE_UID, true, true).doc(`users/${ALICE_UID}/${path}`).set(message(ALICE_UID)));
  await authorizeRegistration(BOB_UID, "adult");
  const adult = googleAccount(BOB_UID, false);
  await assertSucceeds(adult.doc(`users/${BOB_UID}`).set({...validProfilePayload(BOB_UID, ts), age: 22}));
  await assertFails(adult.doc(`users/${BOB_UID}/${path}`).set(message(BOB_UID)));
  const msgRef = googleAccount(BOB_UID, false, true).doc(`users/${BOB_UID}/${path}`);
  await assertFails(msgRef.set({...message(BOB_UID), sender: "model"}));
  await assertSucceeds(msgRef.set(message(BOB_UID)));
  await assertFails(msgRef.update({ text: "Edited" }));
});

test("Extended Kiani pedagogy, adaptive mini-test, and mochi pet fields pass rules; invalid enums fail", async () => {
  const aliceDb = googleAccount(ALICE_UID);
  const ts = pastDate(5000);

  // Extended StudentProfile with strategyEvidenceScores, subjectStrategyMap, stagnationAlertTopicId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfilePayload(ALICE_UID, ts),
      strategyEvidenceScores: {
        constructivismo: 80,
        kolb_experiencial: 86,
        metodo_socratico: 78,
      },
      subjectStrategyMap: {
        Derecho: "metodo_socratico",
        Matemáticas: "aprendizaje_problemas",
        Japonés: "repeticion_espaciada",
      },
      stagnationAlertTopicId: "topic_algebra_1",
    })
  );

  // Extended VirtualPet mochi fields
  const petRef = aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("companion");
  await assertSucceeds(
    petRef.set({
      ...validPetPayload(ALICE_UID, ts),
      name: "Yuls",
      emotionalState: "radiante",
      giftCount: 2,
      lastVisitEpochMs: Date.now() - 1000,
      equippedAccessory: "",
    })
  );
  // Action 1: Rename pet from Yuls to Kiani
  await assertSucceeds(
    petRef.update({
      name: "Kiani",
      lastDialogue: "¡Me encanta mi nuevo nombre, Kiani!",
      updatedAt: pastDate(600),
    })
  );
  // Action 2: Give gift & update emotional state
  await assertSucceeds(
    petRef.update({
      emotionalState: "orgulloso",
      giftCount: 3,
      updatedAt: pastDate(500),
    })
  );

  // Adaptive mini-test evaluation record with strategyUsed, subject, hintsUsed, miniTestReevaluation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("eval_minitest").set({
      userId: ALICE_UID,
      topicId: "topic_algebra_1",
      topicTitle: "Ecuaciones cuadráticas",
      subject: "Álgebra",
      evaluationType: "minitest_adaptativo",
      approachUsed: "problemas",
      strategyUsed: "aprendizaje_problemas",
      grade: 4.2,
      passed: true,
      correctCount: 4,
      totalCount: 4,
      hintsUsed: 1,
      miniTestReevaluation: true,
      aiFeedback: "Excelente avance al cambiar de estrategia pedagógica.",
      weakConcepts: [],
      createdAt: ts,
    })
  );

  // Invalid inventory category rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("bad_cat").set({
      userId: ALICE_UID,
      catalogId: "bad_cat",
      name: "Item ilegal",
      category: "arma_prohibida",
      quantity: 1,
      equipped: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("EduCoins & streak security: rejects spoofed initial balance, inflated jumps, streak spoofing, mismatched referenceKey, and duplicate rewards", async () => {
  const aliceDb = googleAccount(ALICE_UID);
  const ts = pastDate(6000);
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  // 1. Reject creating a profile with non-zero initial EduCoins or XP
  await assertFails(
    userRef.set({
      ...validProfilePayload(ALICE_UID, ts),
      eduCoins: 500,
    })
  );
  await assertFails(
    userRef.set({
      ...validProfilePayload(ALICE_UID, ts),
      streakDays: 30,
    })
  );

  // 2. Valid zero-start profile creation succeeds
  await assertSucceeds(userRef.set(validProfilePayload(ALICE_UID, ts)));

  await assertSucceeds(userRef.update({ xp: 120, level: 1, streakDays: 1, updatedAt: pastDate() }));
  await assertFails(userRef.update({ eduCoins: 150, updatedAt: pastDate() }));

  // 5. Reject inflated EduCoins jump (+890 > 400 normal cap)
  await assertFails(
    userRef.update({
      eduCoins: 1000,
      updatedAt: pastDate(2000),
    })
  );

  // 6. Reject inflated XP jump (+580 > 500 cap) and decreasing XP
  await assertFails(
    userRef.update({
      xp: 700,
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    userRef.update({
      xp: 50,
      updatedAt: pastDate(2000),
    })
  );

  // 7. Reject streak spoofing (jumping from 1 to 30 in a single update)
  await assertFails(
    userRef.update({
      streakDays: 30,
      claimedStreakMilestones: [30],
      eduCoins: 710,
      updatedAt: pastDate(1800),
    })
  );

  // 8. Reject transaction with amount > 2500
  const inflatedTxRef = userRef.collection("transactions").doc("tx_inflated_1");
  await assertFails(
    inflatedTxRef.set({
      userId: ALICE_UID,
      txType: "earn",
      amount: 3000,
      reason: "Recompensa inflada",
      referenceKey: "tx_inflated_1",
      balanceAfter: 3110,
      createdAt: pastDate(1500),
    })
  );

  // 9. Reject transaction with mismatched referenceKey != txId
  const mismatchTxRef = userRef.collection("transactions").doc("tx_lesson_real");
  await assertFails(
    mismatchTxRef.set({
      userId: ALICE_UID,
      txType: "earn",
      amount: 25,
      reason: "Quiz aprobado",
      referenceKey: "different_key",
      balanceAfter: 135,
      createdAt: pastDate(1500),
    })
  );

  // 11. Legitimate 29 -> 30 day streak milestone (+640 coins) succeeds, and replaying 30-day bonus fails
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({
      streakDays: 29,
      claimedStreakMilestones: [7],
    });
  });
  await assertSucceeds(
    userRef.update({
      streakDays: 30,
      claimedStreakMilestones: [7, 30],
      updatedAt: pastDate(800),
    })
  );
  // Attempting another +640 jump now that 30 is already claimed must fail
  await assertFails(
    userRef.update({
      streakDays: 31,
      claimedStreakMilestones: [7, 30],
      eduCoins: 1390,
      updatedAt: pastDate(600),
    })
  );
});




test("Registration supports adult and independent learners without relaxing ownership", async () => {
  await authorizeRegistration(ALICE_UID, "adult");
  const aliceDb = googleAccount(ALICE_UID);
  const bobDb = googleAccount(BOB_UID);
  const ref = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(ref.set({
    ...validProfilePayload(ALICE_UID), age: 42, grade: "universitario"
  }));
  for (const grade of ["primaria", "secundaria", "decimo", "undecimo", "tecnico", "universitario", "posgrado", "autodidacta", "otro"]) {
    await assertSucceeds(ref.update({ grade, updatedAt: pastDate() }));
  }
  await assertSucceeds(ref.update({ age: 120, updatedAt: pastDate() }));
  await assertFails(ref.update({ age: 121, updatedAt: pastDate() }));
  await assertFails(ref.update({ age: 9, updatedAt: pastDate() }));
  await assertFails(ref.update({ grade: "inventado", updatedAt: pastDate() }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({
    grade: "autodidacta", updatedAt: pastDate()
  }));
});

test("Mochi shop transaction commits balance, catalog ownership and ledger together", async () => {
  const assert = require("node:assert/strict");
  const owner = googleAccount(ALICE_UID);
  const user = owner.collection("users").doc(ALICE_UID);
  const item = user.collection("inventory").doc("ropa_basica");
  const ledger = user.collection("transactions").doc("koin_buy_ropa_basica");

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID)
      .set({ ...validProfilePayload(ALICE_UID), eduCoins: 119 });
  });

  const buy = (price = 120) => owner.runTransaction(async (tx) => {
    const [profile, ownership, entry] = await Promise.all([tx.get(user), tx.get(item), tx.get(ledger)]);
    const balance = profile.data().eduCoins;
    if (balance < 120 || ownership.exists || entry.exists) throw new Error("Purchase rejected");
    tx.update(user, { eduCoins: balance - price, lastKoinReceipt: ledger.id, updatedAt: serverTimestamp() });
    tx.set(item, {
      userId: ALICE_UID, catalogId: "ropa_basica", name: "Chaqueta universitaria Kiani",
      category: "ropa", quantity: 1, equipped: false, createdAt: serverTimestamp(), updatedAt: serverTimestamp(), koinVerified: true,
    });
    tx.set(ledger, {
      userId: ALICE_UID, txType: "spend", catalogId: item.id, amount: price, koinVerified: true, reason: "Compra: Chaqueta universitaria Kiani",
      referenceKey: ledger.id, balanceAfter: balance - price, createdAt: serverTimestamp(),
    });
  });

  await assert.rejects(buy(), /Purchase rejected/);
  assert.equal((await item.get()).exists, false);
  assert.equal((await ledger.get()).exists, false);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({ eduCoins: 250 });
  });
  await assertFails(buy(1));
  const outcomes = await Promise.allSettled([buy(), buy()]);
  assert.equal(outcomes.filter((outcome) => outcome.status === "fulfilled").length, 1,
    outcomes.map((outcome) => outcome.reason?.message).join("\n"));
  assert.equal((await user.get({ source: "server" })).data().eduCoins, 130);
  assert.equal((await item.get({ source: "server" })).data().quantity, 1);
  assert.equal((await ledger.get({ source: "server" })).data().amount, 120);
});

test("one debit grants exactly one catalog unit and its defined benefit", async () => {
  const db = googleAccount(ALICE_UID);
  const user = db.collection("users").doc(ALICE_UID);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(user.path).set({...validProfilePayload(ALICE_UID), eduCoins: 100});
  });

  const item = user.collection("inventory").doc("ventaja_pistas");
  const other = user.collection("inventory").doc("fruta_lulo");
  const stack = (doc, category) => ({
    userId: ALICE_UID, catalogId: doc.id, name: doc.id, category, quantity: 1, equipped: false,
    createdAt: serverTimestamp(), updatedAt: serverTimestamp(), koinVerified: true,
  });
  const receipt = (key) => user.collection("transactions").doc("koin_buy_ventaja_pistas_" + key.repeat(32));
  const buy = (doc, balanceAfter, hints, extraStock = false, restock = false) => {
    const batch = db.batch();
    batch.update(user, {eduCoins: balanceAfter, lastKoinReceipt: doc.id, extraHints: hints, updatedAt: serverTimestamp()});
    batch.set(doc, {userId: ALICE_UID, txType: "spend", amount: 15, reason: "Pistas", catalogId: item.id,
      referenceKey: doc.id, balanceAfter, createdAt: serverTimestamp(), koinVerified: true});
    if (restock) batch.update(item, {quantity: 2, updatedAt: serverTimestamp()});
    else batch.set(item, stack(item, "ventaja"));
    if (extraStock) batch.set(other, stack(other, "comida"));
    return batch.commit();
  };
  await assertFails(buy(receipt("a"), 85, 500));
  await assertFails(buy(receipt("a"), 85, 5, true));
  assert.equal((await other.get()).exists, false);
  await assertSucceeds(buy(receipt("a"), 85, 5));
  await assertFails(buy(receipt("a"), 70, 8, false, true));
  await assertSucceeds(buy(receipt("b"), 70, 8, false, true));
  assert.equal((await user.get()).data().extraHints, 8);
  assert.equal((await user.get()).data().eduCoins, 70);
  assert.equal((await item.get()).data().quantity, 2);
});

test("Mochi care and wardrobe transactions survive contention, slot changes and rejected writes", async () => {
  const assert = require("node:assert/strict");
  const db = googleAccount(ALICE_UID);
  const user = db.collection("users").doc(ALICE_UID);
  const companion = user.collection("pets").doc("companion");
  const inventory = user.collection("inventory");
  const food = inventory.doc("fruta_lulo");
  const toy = inventory.doc("juguete_basico");
  const glasses = inventory.doc("accesorio_gafas_estudio");
  const sprout = inventory.doc("accesorio_brote_mochi");
  const details = (id, category, equipped = false) => ({
    userId: ALICE_UID, category, catalogId: id, name: id, quantity: 1, equipped,
    createdAt: pastDate(), updatedAt: pastDate(), koinVerified: true,
  });

  const equip = (next) => db.runTransaction(async (tx) => {
    const [pet, owned] = await Promise.all([tx.get(companion), tx.get(next)]);
    if (!owned.exists || owned.data().quantity < 1) throw new Error("Ownership required");
    const previous = pet.data().equippedAccessory;
    const old = previous ? await tx.get(inventory.doc(previous)) : null;
    tx.update(companion, { equippedAccessory: next.id, updatedAt: pastDate() });
    tx.update(next, { equipped: true, updatedAt: pastDate() });
    if (old?.exists) tx.update(old.ref, { equipped: false, updatedAt: pastDate() });
  });

  await assertSucceeds(user.set(validProfilePayload(ALICE_UID)));
  await companion.set({ ...validPetPayload(ALICE_UID), food: 55 });
  await assert.rejects(equip(sprout), /Ownership required/);
  await assertFails(companion.update({ equippedAccessory: sprout.id, updatedAt: pastDate() }));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const stock = ctx.firestore().collection("users").doc(ALICE_UID).collection("inventory");
    for (const [doc, category] of [[glasses, "accesorio"], [sprout, "accesorio"], [food, "comida"], [toy, "juguete"]]) {
      await stock.doc(doc.id).set(details(doc.id, category));
    }
  });
  await equip(glasses);
  await equip(sprout);
  assert.equal((await companion.get({ source: "server" })).data().equippedAccessory, sprout.id);
  assert.equal((await glasses.get({ source: "server" })).data().equipped, false);
  assert.equal((await sprout.get({ source: "server" })).data().equipped, true);

  const feed = () => db.runTransaction(async (tx) => {
    const [pet, portion] = await Promise.all([tx.get(companion), tx.get(food)]);
    if (portion.data().quantity < 1) throw new Error("Out of food");
    tx.update(food, { quantity: portion.data().quantity - 1, updatedAt: pastDate() });
    tx.update(companion, { food: pet.data().food + 18, updatedAt: pastDate() });
  });
  const outcomes = await Promise.allSettled([feed(), feed()]);
  assert.equal(outcomes.filter((outcome) => outcome.status === "fulfilled").length, 1);
  assert.equal((await food.get({ source: "server" })).data().quantity, 0);
  assert.equal((await companion.get({ source: "server" })).data().food, 73);

  await db.runTransaction(async (tx) => {
    const [pet, owned] = await Promise.all([tx.get(companion), tx.get(toy)]);
    if (!owned.exists || owned.data().quantity < 1) throw new Error("Ownership required");
    tx.update(companion, { creativity: pet.data().creativity + 8, updatedAt: pastDate() });
  });
  assert.equal((await toy.get({ source: "server" })).data().quantity, 1);
  assert.equal((await companion.get({ source: "server" })).data().creativity, 20);

  const failed = db.batch();
  failed.update(companion, { food: 88, updatedAt: pastDate() });
  failed.update(food, { quantity: -1, updatedAt: pastDate() });
  await assertFails(failed.commit());
  assert.equal((await companion.get({ source: "server" })).data().food, 73);
  assert.equal((await food.get({ source: "server" })).data().quantity, 0);
});

test("clients cannot mint Koins or grant themselves stock", async () => {
  const owner = googleAccount(ALICE_UID);
  const user = owner.collection("users").doc(ALICE_UID);
  await user.set(validProfilePayload(ALICE_UID));
  await assertFails(user.update({ eduCoins: 15, updatedAt: pastDate() }));
  await assertFails(user.collection("inventory").doc("ropa_basica").set({
    userId: ALICE_UID, catalogId: "ropa_basica", name: "Chaqueta universitaria Kiani",
    category: "ropa", quantity: 1, equipped: false, createdAt: pastDate(), updatedAt: pastDate(),
  }));
});

test("reviewed study credits the canonical amount once under concurrent retries", async () => {
  const assert = require("node:assert/strict");
  const owner = googleAccount(ALICE_UID);
  const user = owner.collection("users").doc(ALICE_UID);
  await user.set(validProfilePayload(ALICE_UID));
  const kind = "COMPLETE_LESSON";
  const sourceKey = "verified_lesson_2";
  const id = rewardKey(kind, sourceKey);
  const evidence = user.collection("reviewedStudy").doc(id);
  const review = {userId: ALICE_UID, kind, sourceKey, approved: true, reviewRef: "staff-review-2"};
  await assertFails(evidence.set(review));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await assert.rejects(creditReviewedStudy(db, serverTimestamp, ALICE_UID, id), /revisión/);
    await db.doc(evidence.path).set(review);
    const grants = await Promise.all(Array.from({length: 5},
      () => creditReviewedStudy(db, serverTimestamp, ALICE_UID, id)));
    assert.equal(grants.filter((grant) => !grant.replayed).length, 1);
    assert.ok(grants.every((grant) => grant.amount === 15 && grant.balanceAfter === 15));
  });
  assert.equal((await user.get()).data().eduCoins, 15);
  const history = await user.collection("transactions").get();
  assert.equal(history.size, 1);
  await assertFails(history.docs[0].ref.update({amount: 50}));
  await assertFails(user.update({eduCoins: 30, updatedAt: pastDate()}));
});

test("legacy balances and stock require one verified reconciliation", async () => {
  const assert = require("node:assert/strict");
  const owner = googleAccount(ALICE_UID);
  const user = owner.collection("users").doc(ALICE_UID);
  const item = user.collection("inventory").doc("fruta_lulo");
  const approval = user.collection("koinReconciliation").doc("approval");
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const legacy = validProfilePayload(ALICE_UID);
    delete legacy.koinPolicy;
    await db.doc(user.path).set({...legacy, eduCoins: 200});
    await db.doc(item.path).set({userId: ALICE_UID, catalogId: item.id, name: "Lulo",
      category: "comida", quantity: 4, equipped: false, createdAt: pastDate(), updatedAt: pastDate()});
    await assert.rejects(reconcileReviewedWallet(db, serverTimestamp, ALICE_UID), /conciliación/);
  });
  await assertFails(user.update({koinPolicy: 1, updatedAt: serverTimestamp()}));
  await assertFails(user.delete());
  await assertFails(item.update({quantity: 3, updatedAt: serverTimestamp()}));
  const reviewed = {userId: ALICE_UID, approved: true, reviewRef: "wallet-review-1",
    observedBalance: 200, balance: 115, stock: [{itemId: item.id, quantity: 2}]};
  await assertFails(approval.set(reviewed));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(approval.path).set(reviewed);
    assert.equal(await reconcileReviewedWallet(db, serverTimestamp, ALICE_UID), true);
    assert.equal(await reconcileReviewedWallet(db, serverTimestamp, ALICE_UID), false);
  });
  assert.equal((await user.get()).data().eduCoins, 115);
  assert.equal((await item.get()).data().quantity, 2);
  assert.equal((await item.get()).data().koinVerified, true);
});


test("Fresh university profile uses the Android registration fields and protected wallet", async () => {
  await authorizeRegistration(ALICE_UID, "adult");
  const db = googleAccount(ALICE_UID);
  const profile = db.collection("users").doc(ALICE_UID);
  const data = {
    ...validProfilePayload(ALICE_UID),
    age: 22,
    grade: "universitario",
    gender: "prefiero_no_responder",
    secondaryApproaches: ["activo"],
    approachScores: Object.fromEntries(["experiencial", "significativo", "descubrimiento", "problemas", "observacional", "reflexivo", "activo", "multisensorial"].map(key => [key, 50])),
    strengths: [], strategies: [], profileExplanation: "", confidencePercent: 0,
    lastActiveDate: "", activeDates: [], unlockedBadges: [],
    strategyEvidenceScores: {}, subjectStrategyMap: {}, stagnationAlertTopicId: "",
    createdAt: serverTimestamp(), updatedAt: serverTimestamp()
  };
  await assertSucceeds(profile.set(data));
  const saved = (await profile.get()).data();
  if (saved.grade !== "universitario" || saved.age !== 22 || saved.koinPolicy !== 1 || saved.eduCoins !== 0) {
    throw new Error("Incorrect registration persistence");
  }
  await assertFails(profile.update({eduCoins: 5000, updatedAt: serverTimestamp()}));
});

test("Incomplete profile can finish onboarding as a 22-year-old university student", async () => {
  const db = googleAccount(ALICE_UID);
  const profile = db.collection("users").doc(ALICE_UID);
  await assertSucceeds(profile.set({
    ...validProfilePayload(ALICE_UID),
    onboardingCompleted: false,
    age: 16,
    grade: "decimo",
    createdAt: serverTimestamp(), updatedAt: serverTimestamp(),
  }));
  await authorizeRegistration(ALICE_UID, "adult");
  await assertSucceeds(profile.update({
    nickname: "Vale",
    age: 22,
    gender: "prefiero_no_responder",
    grade: "universitario",
    onboardingCompleted: true,
    updatedAt: serverTimestamp(),
  }));
  const saved = (await profile.get()).data();
  if (saved.grade !== "universitario" || saved.age !== 22 ||
      saved.onboardingCompleted !== true || saved.koinPolicy !== 1) {
    throw new Error("Incorrect onboarding update persistence");
  }
});


test("Only Google sessions can create or recover a profile for the same UID", async () => {
  const owner = googleAccount(ALICE_UID).collection("users").doc(ALICE_UID);
  const password = testEnv.authenticatedContext(ALICE_UID, {firebase: {sign_in_provider: "password"}})
    .firestore().collection("users").doc(ALICE_UID);
  const unverified = testEnv.authenticatedContext(ALICE_UID).firestore().collection("users").doc(ALICE_UID);
  await assertFails(password.set(validProfilePayload(ALICE_UID)));
  await assertFails(unverified.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(owner.set(validProfilePayload(ALICE_UID)));
  await assertFails(password.get());
  await assertFails(unverified.get());
  const reopened = googleAccount(ALICE_UID).collection("users").doc(ALICE_UID);
  assert.equal((await assertSucceeds(reopened.get())).data().nickname, "Valentina");
  await assertFails(googleAccount(BOB_UID).collection("users").doc(ALICE_UID).get());
});

test("Google can read its missing profile before approval, but cannot create it", async () => {
  const ownProfile = googleAccount(BOB_UID).collection("users").doc(BOB_UID);
  assert.equal((await assertSucceeds(ownProfile.get({source: "server"}))).exists, false);
  await assertFails(ownProfile.set({
    ...validProfilePayload(BOB_UID),
    age: 22,
    grade: "universitario",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  }));
  await assertFails(googleAccount(ALICE_UID).collection("users").doc(BOB_UID).get({source: "server"}));
});

test("Default-deny alone returns permission-denied even for an empty Google-owned profile", async () => {
  const denyEnvironment = await initializeTestEnvironment({
    projectId: `${PROJECT_ID}-deny`,
    firestore: {
      host: emulatorHost,
      port: emulatorPort,
      rules: "rules_version = '2'; service cloud.firestore { match /databases/{db}/documents { match /{doc=**} { allow read, write: if false; } } }",
    },
  });
  try {
    const db = denyEnvironment.authenticatedContext(BOB_UID, {firebase: {sign_in_provider: "google.com"}}).firestore();
    await assert.rejects(db.collection("users").doc(BOB_UID).get({source: "server"}), {
      code: "permission-denied",
    });
  } finally {
    await denyEnvironment.cleanup();
  }
});

test("All nine academic levels and the registration age limits round-trip", async () => {
  const levels = ["primaria", "secundaria", "decimo", "undecimo", "tecnico",
    "universitario", "posgrado", "autodidacta", "otro"];
  for (const [index, grade] of levels.entries()) {
    const uid = "student_" + index;
    const age = index === 0 ? 10 : index === levels.length - 1 ? 120 : 22;
    await authorizeRegistration(uid, age < 18 ? "minor" : "adult");
    const doc = googleAccount(uid).collection("users").doc(uid);
    await assertSucceeds(doc.set({...validProfilePayload(uid), age, grade, gender: "prefiero_no_responder"}));
    const stored = (await assertSucceeds(googleAccount(uid).collection("users").doc(uid).get())).data();
    assert.deepEqual([stored.userId, stored.age, stored.grade, stored.gender], [uid, age, grade, "prefiero_no_responder"]);
  }
  const ref = googleAccount(ALICE_UID).collection("users").doc(ALICE_UID);
  for (const invalid of [{age: 9}, {age: 121}, {grade: "sin_validar"}, {gender: "datos_privados"},
    {nickname: "prueba@example.com"}, {nickname: "3001234567"}, {nickname: " "}, {birthDate: "obligatoria_no"}]) {
    await assertFails(ref.set({...validProfilePayload(ALICE_UID), ...invalid}));
  }
});

test("Completed registration cannot be reopened or used to self-authorize as an adult or add personal data", async () => {
  const ref = googleAccount(ALICE_UID).collection("users").doc(ALICE_UID);
  await assertSucceeds(ref.set({...validProfilePayload(ALICE_UID), age: 17, nickname: "Luz Ágil"}));
  for (const changes of [{age: 18}, {onboardingCompleted: false}, {nickname: "cuenta@example.com"},
    {nickname: "300-123-4567"}, {email: "cuenta@example.com"}]) {
    await assertFails(ref.update({...changes, updatedAt: serverTimestamp()}));
  }
  await assertSucceeds(ref.update({nickname: "Luz-10", grade: "undecimo", updatedAt: serverTimestamp()}));
  const stored = (await assertSucceeds(ref.get())).data();
  assert.deepEqual([stored.age, stored.onboardingCompleted, stored.nickname], [17, true, "Luz-10"]);
});

test("New or incomplete minor registration requires trusted authorization, not profile fields", async () => {
  const unauthorized = googleAccount(ALICE_UID, false).collection("users").doc(ALICE_UID);
  const authorized = googleAccount(ALICE_UID).collection("users").doc(ALICE_UID);
  await assertFails(unauthorized.set({...validProfilePayload(ALICE_UID), age: 10}));
  await assertFails(unauthorized.set({...validProfilePayload(ALICE_UID), age: 10,
    kiani_minor_registration_authorized: true}));
  await assertSucceeds(authorized.set({...validProfilePayload(ALICE_UID), age: 10, onboardingCompleted: false}));
  await assertFails(authorized.update({testCompleted: true, updatedAt: serverTimestamp()}));
  await assertFails(unauthorized.update({onboardingCompleted: true, updatedAt: serverTimestamp()}));
  await assertSucceeds(authorized.update({onboardingCompleted: true, updatedAt: serverTimestamp()}));
  assert.equal((await assertSucceeds(authorized.get())).data().age, 10);
  await authorizeRegistration(BOB_UID, "adult");
  const adult = googleAccount(BOB_UID, false).collection("users").doc(BOB_UID);
  await assertSucceeds(adult.set({...validProfilePayload(BOB_UID), age: 22, grade: "universitario"}));
});

test("Declared adult age cannot replace independently verified registration authorization", async () => {
  const uid = "new_unverified";
  const profile = googleAccount(uid, false).doc(`users/${uid}`);
  await assertFails(profile.set({...validProfilePayload(uid), age: 18, onboardingCompleted: true}));
  await assertFails(profile.set({...validProfilePayload(uid), age: 18, onboardingCompleted: false}));
  await authorizeRegistration(uid, "minor");
  await assertFails(profile.set({...validProfilePayload(uid), age: 18}));
  await authorizeRegistration(uid, "adult");
  await assertSucceeds(profile.set({...validProfilePayload(uid), age: 18}));
});

test("The retired review queue rejects Google client reads and writes", async () => {
  const uid = "old_registration_request";
  const request = googleAccount(uid).doc(`registrationRequests/${uid}`);
  await testEnv.withSecurityRulesDisabled(ctx => ctx.firestore().doc(request.path).set({createdAt: pastDate()}));
  await assertFails(request.get({source: "server"}));
  await assertFails(request.set({createdAt: serverTimestamp()}));
  await assertFails(request.delete());
});

test("Clients cannot read or grant their own trusted eligibility", async () => {
  const uid = "client_self_authorization";
  const db = googleAccount(uid);
  const authorization = db.doc(`registrationAuthorizations/${uid}`);
  await assertFails(authorization.set({ageBand: "adult", expiresAt: new Date(Date.now() + 600_000)}));
  await authorizeRegistration(uid, "adult");
  await assertFails(authorization.get({source: "server"}));
  await assertFails(authorization.delete());
  await assertSucceeds(db.doc(`users/${uid}`).set({...validProfilePayload(uid), age: 22, grade: "universitario"}));
});

test("An unfinished minor profile cannot declare adulthood after switching accounts", async () => {
  const uid = "minor_pending";
  await authorizeRegistration(uid, "minor");
  const authorized = googleAccount(uid).doc(`users/${uid}`);
  await assertSucceeds(authorized.set({...validProfilePayload(uid), age: 17, onboardingCompleted: false}));
  const other = googleAccount(BOB_UID).doc(authorized.path);
  await assertFails(other.update({age: 18, onboardingCompleted: true, updatedAt: serverTimestamp()}));
  const reopened = googleAccount(uid, false).doc(authorized.path);
  await assertFails(reopened.update({age: 18, onboardingCompleted: true, updatedAt: serverTimestamp()}));
  const saved = (await authorized.get()).data();
  assert.deepEqual([saved.age, saved.onboardingCompleted], [17, false]);
});

test("Revocation and expiry override stale Google minor authorization and preserve UID isolation", async () => {
  const uid = "minor_approved";
  const otherUid = "minor_other";
  await authorizeRegistration(uid, "minor");
  const authorized = googleAccount(uid);
  const profile = authorized.doc(`users/${uid}`);
  const approval = authorized.doc(`registrationAuthorizations/${uid}`);
  const other = googleAccount(otherUid);
  await assertFails(approval.get());
  await assertFails(approval.set({ageBand: "adult", expiresAt: new Date(Date.now() + 600_000)}));
  await assertFails(other.doc(profile.path).set(validProfilePayload(uid)));
  await assertFails(other.doc(`users/${otherUid}`).set(validProfilePayload(otherUid)));
  await assertSucceeds(profile.set({...validProfilePayload(uid), onboardingCompleted: false}));
  await authorizeRegistration(uid, "minor", pastDate());
  await assertFails(profile.update({onboardingCompleted: true, updatedAt: serverTimestamp()}));
  await authorizeRegistration(uid, "minor");
  await testEnv.withSecurityRulesDisabled(ctx => ctx.firestore().doc(approval.path).delete());
  await assertFails(profile.update({onboardingCompleted: true, updatedAt: serverTimestamp()}));
  await authorizeRegistration(uid, "minor");
  await assertSucceeds(profile.update({onboardingCompleted: true, updatedAt: serverTimestamp()}));
});

test("Declared consent is private, timestamped, immutable and revocable without granting eligibility", async () => {
  const uid = BOB_UID;
  const db = googleAccount(uid, false);
  const doc = db.doc("electronicConsents/" + uid);
  const evidence = {role: "guardian_declared", version: "consent-v1", acceptedAt: serverTimestamp(), revoked: false};
  await assertFails(googleAccount(ALICE_UID).doc("electronicConsents/" + uid).set(evidence));
  await assertFails(doc.set({...evidence, acceptedAt: pastDate()}));
  await assertFails(doc.set({...evidence, verified: true}));
  await assertSucceeds(doc.set(evidence));
  await assertSucceeds(doc.get());
  await assertFails(googleAccount(ALICE_UID).doc("electronicConsents/" + uid).get());
  await assertFails(db.doc("users/" + uid).set(validProfilePayload(uid)));
  await assertFails(doc.update({role: "adult_self"}));
  await assertSucceeds(doc.update({revoked: true, revokedAt: serverTimestamp()}));
  await assertFails(doc.update({revoked: false}));
  await assertFails(doc.delete());
});

test("Revoked electronic consent blocks existing profile and pet updates", async () => {
  const db = googleAccount(ALICE_UID);
  const profile = db.doc("users/" + ALICE_UID);
  await assertSucceeds(profile.set(validProfilePayload(ALICE_UID)));
  const consent = db.doc("electronicConsents/" + ALICE_UID);
  await assertSucceeds(consent.set({role:"guardian_declared", version:"consent-v1", acceptedAt:serverTimestamp(), revoked:false}));
  await assertSucceeds(consent.update({revoked:true, revokedAt:serverTimestamp()}));
  await assertFails(profile.update({nickname:"Valeria", updatedAt:serverTimestamp()}));
  await assertFails(profile.collection("pets").doc("mochi").set(validPetPayload(ALICE_UID)));
});

test("Automatic minimal enrollment requires active consent but no administrative approval", async () => {
  const db = googleAccount(BOB_UID, false);
  const enrollment = db.doc("basicEnrollments/" + BOB_UID);
  const receipt = db.doc("electronicConsents/" + BOB_UID);
  const payload = {grade:"secundaria", createdAt:serverTimestamp()};
  await assertFails(enrollment.set(payload));
  await assertSucceeds(receipt.set({role:"guardian_declared",version:"consent-v1",acceptedAt:serverTimestamp(),revoked:false}));
  await assertFails(enrollment.set({...payload, age:13}));
  await assertSucceeds(enrollment.set(payload));
  await assertSucceeds(enrollment.get());
  await assertFails(googleAccount(ALICE_UID).doc("basicEnrollments/" + BOB_UID).get());
  await assertFails(db.doc("users/" + BOB_UID).set(validProfilePayload(BOB_UID)));
  await assertSucceeds(receipt.update({revoked:true,revokedAt:serverTimestamp()}));
  await assertSucceeds(enrollment.delete());
  await assertFails(enrollment.set(payload));
});

test("Revocation before first profile prevents registration even with trusted authorization", async () => {
  const db = googleAccount(ALICE_UID);
  const consent = db.doc("electronicConsents/" + ALICE_UID);
  await assertSucceeds(consent.set({role:"guardian_declared",version:"consent-v1",acceptedAt:serverTimestamp(),revoked:false}));
  await assertSucceeds(consent.update({revoked:true,revokedAt:serverTimestamp()}));
  await assertFails(db.doc("users/" + ALICE_UID).set(validProfilePayload(ALICE_UID)));
});


test("Minimal enrollment cannot grant diagnostic, progress, pet or AI write privileges", async () => {
  const uid = BOB_UID;
  const db = googleAccount(uid, false);
  await assertSucceeds(db.doc("electronicConsents/" + uid).set({role:"guardian_declared",version:"consent-v1",acceptedAt:serverTimestamp(),revoked:false}));
  await assertSucceeds(db.doc("basicEnrollments/" + uid).set({grade:"secundaria",createdAt:serverTimestamp()}));
  const profile = db.doc("users/" + uid);
  await assertFails(profile.set(validProfilePayload(uid)));
  await assertFails(profile.collection("pets").doc("mochi").set(validPetPayload(uid)));
  await assertFails(db.doc("basicEnrollments/" + uid).update({externalAi:true}));
  await assertFails(db.doc("basicEnrollments/" + uid).update({testCompleted:true}));
});


test("Expired or removed eligibility blocks completed-profile and pet writes", async () => {
  const db = googleAccount(ALICE_UID);
  const profile = db.doc("users/" + ALICE_UID);
  const pet = profile.collection("pets").doc("mochi");
  await assertSucceeds(profile.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(pet.set(validPetPayload(ALICE_UID)));
  await authorizeRegistration(ALICE_UID, "minor", pastDate());
  await assertFails(profile.update({nickname: "Valeria", updatedAt: serverTimestamp()}));
  await assertFails(pet.update({food: 90, updatedAt: serverTimestamp()}));
  await testEnv.withSecurityRulesDisabled(ctx => ctx.firestore().doc("registrationAuthorizations/" + ALICE_UID).delete());
  await assertFails(profile.update({nickname: "Valeria", updatedAt: serverTimestamp()}));
  await assertFails(pet.update({food: 90, updatedAt: serverTimestamp()}));
  await authorizeRegistration(ALICE_UID, "minor");
  await assertSucceeds(profile.update({nickname: "Valeria", updatedAt: serverTimestamp()}));
});


test("Diagnostic completion and companion creation commit atomically and retries preserve the pet", async () => {
  const db = googleAccount(ALICE_UID);
  const profile = db.doc(`users/${ALICE_UID}`);
  const pet = profile.collection("pets").doc("companion");
  await assertSucceeds(profile.set(validProfilePayload(ALICE_UID)));
  async function complete(food) {
    return db.runTransaction(async tx => {
      const student = await tx.get(profile);
      const companion = await tx.get(pet);
      assert.equal(student.data().onboardingCompleted, true);
      tx.update(profile, {testCompleted: true, updatedAt: serverTimestamp()});
      if (!companion.exists) {
        tx.set(pet, {...validPetPayload(ALICE_UID), name: "Kiani", hatched: false,
          stage: "huevo", petXp: 0, food, createdAt: serverTimestamp(), updatedAt: serverTimestamp()});
      }
    });
  }
  await assertFails(complete(101));
  assert.equal((await profile.get()).data().testCompleted, false);
  assert.equal((await pet.get()).exists, false);
  await assertSucceeds(complete(85));
  assert.equal((await profile.get()).data().testCompleted, true);
  assert.equal((await pet.get()).data().name, "Kiani");
  await assertSucceeds(pet.update({name: "Mi Mochi", hatched: true, stage: "bebe", updatedAt: serverTimestamp()}));
  await assertSucceeds(complete(101));
  assert.equal((await pet.get()).data().name, "Mi Mochi");
  assert.equal((await pet.get()).data().hatched, true);
});
