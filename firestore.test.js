const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_10";
const BOB_UID = "bob_student_11";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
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
      eduCoins: 65,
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
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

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
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(8000);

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
  await assertSucceeds(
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

  // InventoryItem create & update
  const invRef = aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("fruta_lulo");
  await assertSucceeds(
    invRef.set({
      userId: ALICE_UID,
      catalogId: "fruta_lulo",
      name: "Lulo fresco",
      category: "comida",
      quantity: 2,
      equipped: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(invRef.update({ quantity: 1, updatedAt: pastDate(1000) }));

  // TutorMessage create succeeds; update forbidden
  const msgRef = aliceDb.collection("users").doc(ALICE_UID).collection("tutor_messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      sender: "user",
      text: "¿Cómo sé si una palabra es esdrújula?",
      topicContext: "Palabras esdrújulas",
      createdAt: ts,
    })
  );
  await assertFails(msgRef.update({ text: "Edited" }));
});

test("Extended Kiani pedagogy, adaptive mini-test, and mochi pet fields pass rules; invalid enums fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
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
      equippedAccessory: "accesorio_brote_mochi",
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

  // New inventory categories: regalo & accesorio
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("regalo_cajita_sorpresa").set({
      userId: ALICE_UID,
      catalogId: "regalo_cajita_sorpresa",
      name: "Cajita Sorpresa",
      category: "regalo",
      quantity: 1,
      equipped: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("accesorio_brote_mochi").set({
      userId: ALICE_UID,
      catalogId: "accesorio_brote_mochi",
      name: "Brote de Matcha",
      category: "accesorio",
      quantity: 1,
      equipped: true,
      createdAt: ts,
      updatedAt: ts,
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
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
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

  // 3. Legitimate single-session earn (+150 coins, +120 XP, streakDays 0 -> 1) succeeds
  await assertSucceeds(
    userRef.update({
      eduCoins: 150,
      xp: 120,
      level: 1,
      streakDays: 1,
      updatedAt: pastDate(3000),
    })
  );

  // 4. Legitimate spend (150 -> 110) succeeds
  await assertSucceeds(
    userRef.update({
      eduCoins: 110,
      updatedAt: pastDate(2500),
    })
  );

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

  // 10. Deterministic transaction succeeds once and cannot be overwritten/replayed
  const dupTxRef = userRef.collection("transactions").doc("tx_lesson_algebra_0");
  await assertSucceeds(
    dupTxRef.set({
      userId: ALICE_UID,
      txType: "earn",
      amount: 15,
      reason: "Lección completada",
      referenceKey: "tx_lesson_algebra_0",
      balanceAfter: 125,
      createdAt: pastDate(1200),
    })
  );
  await assertFails(
    dupTxRef.set({
      userId: ALICE_UID,
      txType: "earn",
      amount: 15,
      reason: "Lección completada",
      referenceKey: "tx_lesson_algebra_0",
      balanceAfter: 140,
      createdAt: pastDate(1000),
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
      eduCoins: 750,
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
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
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


test("Local backup is Google-owner only, bounded and revisioned; does not write a ledger", async () => {
  const firebase = require("firebase/compat/app");
  require("firebase/compat/firestore");
  const google = uid => testEnv.authenticatedContext(uid, {
    firebase: { sign_in_provider: "google.com" },
  }).firestore();
  const alice = google(ALICE_UID);
  const bob = google(BOB_UID);
  const unauth = testEnv.unauthenticatedContext().firestore();
  const anonymous = testEnv.authenticatedContext(ALICE_UID, {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();
  const ref = db => db.collection("users").doc(ALICE_UID).collection("local_backups").doc("progress");
  const payload = (revision = 1) => ({
    owner: ALICE_UID,
    format: 1,
    revision,
    payload: firebase.firestore.Blob.fromUint8Array(new Uint8Array([123,125])),
    checksum: "a".repeat(64),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  await assertFails(ref(unauth).get());
  await assertFails(ref(anonymous).set(payload()));
  await assertFails(ref(bob).set(payload()));
  await assertFails(ref(alice).set(payload(2)));
  await assertFails(ref(alice).set({ ...payload(), owner: BOB_UID }));
  await assertFails(ref(alice).set({ ...payload(), checksum: "bad" }));
  await assertFails(ref(alice).set({ ...payload(), payload: firebase.firestore.Blob.fromUint8Array(new Uint8Array(524289)) }));
  await assertSucceeds(ref(alice).set(payload()));
  await assertSucceeds(ref(alice).get());
  await assertFails(ref(bob).get());
  await assertFails(ref(alice).parent.get());
  await assertFails(ref(alice).set(payload(1)));
  await assertFails(ref(alice).set(payload(3)));
  await assertFails(ref(alice).set({ ...payload(2), eduCoins: 5000 }));
  await assertSucceeds(ref(alice).set(payload(2)));
  const section = (db, id) => db.collection("users").doc(ALICE_UID).collection("local_backups").doc(id);
  for (const id of ["knowledge","art","goals","memory","pattern","logic","color_sort","expedition"]) {
    await assertSucceeds(section(alice,id).set(payload()));
    await assertFails(section(bob,id).get());
    await assertFails(section(alice,id).set(payload(3)));
    await assertSucceeds(section(alice,id).set(payload(2)));
  }
  for (const [id,limit] of [["knowledge",65536],["goals",1024],["logic",8192],["art",524288]]) {
    await assertFails(section(alice,id).set({
      ...payload(3), payload: firebase.firestore.Blob.fromUint8Array(new Uint8Array(limit+1)),
    }));
  }
  await assertFails(section(alice,"unknown").set(payload()));

  const ledger = await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("transactions").get());
  if (!ledger.empty) throw new Error("Backup must not create ledger entries");
  await assertFails(ref(bob).delete());
  await assertSucceeds(ref(alice).delete());
});
