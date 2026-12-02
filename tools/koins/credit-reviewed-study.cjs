"use strict";

const {createHash} = require("node:crypto");

const rewards = Object.freeze({
  COMPLETE_LESSON: [15, "Lección completada"],
  COMPLETE_TOPIC: [50, "Tema académico completado"],
  NEW_TOPIC_FIRST_LESSON_BONUS: [10, "Primera lección del tema"],
  PASS_QUIZ: [25, "Evaluación aprobada"],
  OUTSTANDING_GRADE_BONUS: [40, "Calificación sobresaliente"],
  PASS_SURPRISE_EXAM: [35, "Examen sorpresa aprobado"],
  RECALL_OLD_TOPIC: [30, "Repaso aprobado"],
  COMPLETE_DAILY_MISSION: [25, "Misión diaria completada"],
  DAILY_STREAK_MAINTAINED: [20, "Racha diaria"],
  STREAK_7_DAYS: [150, "Racha de 7 días"],
  STREAK_30_DAYS: [600, "Racha de 30 días"],
  STREAK_100_DAYS: [2500, "Racha de 100 días"],
});

function documentId(value) {
  return typeof value === "string" && /^[A-Za-z0-9_-]{1,128}$/.test(value);
}

function rewardKey(kind, sourceKey) {
  if (!Object.hasOwn(rewards, kind) || !documentId(sourceKey)) throw new Error("Evidencia o tipo inválido.");
  const identity = kind.startsWith("STREAK_") ? kind : kind + ":" + sourceKey;
  return "koin_earn_" + createHash("sha256").update(identity).digest("hex");
}

// The caller must use privileged Firestore credentials. Review records can only
// be supplied by a trusted operator or a service that verifies study evidence.
async function creditReviewedStudy(db, serverTimestamp, uid, evidenceId) {
  if (!documentId(uid) || !documentId(evidenceId)) throw new Error("Identificador inválido.");
  const user = db.collection("users").doc(uid);
  const evidence = user.collection("reviewedStudy").doc(evidenceId);
  return db.runTransaction(async (tx) => {
    const review = (await tx.get(evidence)).data();
    if (!review || review.userId !== uid || review.approved !== true ||
        typeof review.reviewRef !== "string" || !review.reviewRef.trim() ||
        rewardKey(review.kind, review.sourceKey) !== evidenceId) {
      throw new Error("Falta una revisión de estudio válida.");
    }
    const profile = (await tx.get(user)).data();
    const [credit] = await applyStudyCredits(tx, serverTimestamp, user, profile, [review]);
    return credit;
  });
}

// Call after reading other transaction inputs, before writing any changes.
async function applyStudyCredits(tx, serverTimestamp, user, profile, reviews) {
  const entries = reviews.map((review) => {
    const id = rewardKey(review.kind, review.sourceKey);
    return {id, review, receipt: user.collection("transactions").doc(id)};
  });
  if (new Set(entries.map(({id}) => id)).size !== entries.length) throw new Error("Recompensa repetida.");
  const previous = await Promise.all(entries.map(({receipt}) => tx.get(receipt)));
  if (profile?.koinPolicy !== 1 || !Number.isSafeInteger(profile.eduCoins) || profile.eduCoins < 0) {
    throw new Error("La cuenta requiere conciliación.");
  }
  let balanceAfter = profile.eduCoins;
  const credits = entries.map(({id, review, receipt}, index) => {
    if (previous[index].exists) {
      const old = previous[index].data();
      if (old.evidenceId !== id || old.txType !== "earn" || old.userId !== user.id || old.koinVerified !== true) {
        throw new Error("El identificador ya tiene otro recibo.");
      }
      return {amount: old.amount, balanceAfter: old.balanceAfter, replayed: true};
    }
    const [amount, reason] = rewards[review.kind];
    balanceAfter += amount;
    if (balanceAfter > 10000000) throw new Error("Saldo fuera de límite.");
    const timestamp = serverTimestamp();
    if (review.automatic === true) {
      tx.set(user.collection("reviewedStudy").doc(id), {userId: user.id, kind: review.kind,
        sourceKey: review.sourceKey, approved: true, reviewRef: review.reviewRef, createdAt: timestamp});
    }
    tx.set(receipt, {userId: user.id, txType: "earn", amount, reason, referenceKey: id, balanceAfter,
      createdAt: timestamp, evidenceId: id, koinVerified: true});
    return {amount, balanceAfter, replayed: false};
  });
  if (balanceAfter !== profile.eduCoins) {
    tx.update(user, {eduCoins: balanceAfter, updatedAt: serverTimestamp()});
  }
  return credits;
}

// The protected approval must be populated after checking independent evidence.
// Undocumented leftovers retain their legacy flag and remain unavailable.
async function reconcileReviewedWallet(db, serverTimestamp, uid) {
  if (!documentId(uid)) throw new Error("Identificador inválido.");
  const user = db.collection("users").doc(uid);
  const approval = user.collection("koinReconciliation").doc("approval");
  return db.runTransaction(async (tx) => {
    const profile = (await tx.get(user)).data();
    if (!profile) throw new Error("No existe la cuenta.");
    if (profile.koinPolicy === 1) return false;
    const reviewed = (await tx.get(approval)).data();
    if (!reviewed || reviewed.approved !== true || reviewed.userId !== uid ||
        typeof reviewed.reviewRef !== "string" || !reviewed.reviewRef.trim() ||
        reviewed.observedBalance !== profile.eduCoins ||
        !Number.isSafeInteger(reviewed.balance) || reviewed.balance < 0 ||
        reviewed.balance > reviewed.observedBalance || reviewed.balance > 10000000 ||
        !Array.isArray(reviewed.stock) || reviewed.stock.length > 20) {
      throw new Error("Falta una conciliación válida para este saldo.");
    }
    const seen = new Set();
    const verified = [];
    for (const {itemId, quantity} of reviewed.stock) {
      if (!documentId(itemId) || seen.has(itemId) || !Number.isInteger(quantity) || quantity < 0 || quantity > 999) {
        throw new Error("Existencias de la conciliación inválidas.");
      }
      seen.add(itemId);
      const ref = user.collection("inventory").doc(itemId);
      const original = (await tx.get(ref)).data();
      if (!original || original.userId !== uid || original.catalogId !== itemId ||
          !Number.isSafeInteger(original.quantity) || original.quantity < quantity) {
        throw new Error("El inventario cambió tras la revisión.");
      }
      verified.push({ref, quantity});
    }
    const companion = user.collection("pets").doc("companion");
    const pet = await tx.get(companion);
    if (pet.exists) {
      const owns = (itemId) => verified.some(({ref, quantity}) => ref.id === itemId && quantity > 0);
      tx.update(companion, {equippedSkin: "skin_default", equippedOutfit: "", equippedAccessory: "",
        equippedDecor: "", houseExpanded: owns("ampliacion_vivienda"),
        unlockedAnimations: owns("ventaja_animacion_mascota") ? ["saludo", "baile_estelar"] : ["saludo"],
        updatedAt: serverTimestamp()});
    }
    for (const {ref, quantity} of verified) {
      tx.update(ref, {quantity, equipped: false, koinVerified: true, updatedAt: serverTimestamp()});
    }
    tx.update(user, {eduCoins: reviewed.balance, extraHints: 0, xpMultiplierRemaining: 0,
      streakProtectors: 0, koinPolicy: 1, updatedAt: serverTimestamp()});
    tx.update(approval, {appliedAt: serverTimestamp()});
    return true;
  });
}

module.exports = { creditReviewedStudy, applyStudyCredits, documentId, rewardKey, rewards, reconcileReviewedWallet };

if (require.main === module) {
  (async () => {
    const [operation, project, database, uid, evidenceId] = process.argv.slice(2);
    if (!process.env.FIRESTORE_EMULATOR_HOST || !project?.startsWith("demo-") || !database ||
        !uid || !(operation === "reconcile" || (operation === "credit" && evidenceId))) {
      throw new Error("Uso local: FIRESTORE_EMULATOR_HOST=host:puerto node credit-reviewed-study.cjs credit|reconcile demo-proyecto '(default)' UID [ID_EVIDENCIA]");
    }
    const { initializeApp } = require("firebase-admin/app");
    const { getFirestore, FieldValue } = require("firebase-admin/firestore");
    const db = getFirestore(initializeApp({projectId: project}), database);
    try {
      console.log(await (operation === "credit"
        ? creditReviewedStudy(db, FieldValue.serverTimestamp, uid, evidenceId)
        : reconcileReviewedWallet(db, FieldValue.serverTimestamp, uid)));
    } finally {
      await db.terminate();
    }
  })().catch((error) => {
    console.error(error.message);
    process.exitCode = 1;
  });
}
