/**
 * Trusted administrator tool, not Android app code or a public endpoint.
 * Requires firebase-admin installed in the executing environment and authorized ADC.
 * Dry run by default. Close Kiani on all devices for this test account first.
 * KIANI_PROJECT_ID=<verified project> KIANI_TEST_EMAIL=<verified Google email> node tools/admin/reset-test-profile.mjs
 * To apply, also set KIANI_CONFIRM_RESET_EMAIL to the exact email and pass --apply.
 * Never put emails or service account credentials in the repository.
 */
import { initializeApp, applicationDefault } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore, FieldValue } from "firebase-admin/firestore";

const database = "ai-studio-android-menti-7c76bbea-dc3b-43b6-8b11-1e1922534184";
const projectId = process.env.KIANI_PROJECT_ID?.trim();
const email = process.env.KIANI_TEST_EMAIL?.trim().toLowerCase();
const apply = process.argv.includes("--apply");
if (!projectId || !email || !/^[^@\s]+@[^@\s]+$/.test(email)) {
    throw new Error("A verified Firebase project ID and one exact test email are required.");
}
if (apply && process.env.KIANI_CONFIRM_RESET_EMAIL?.trim().toLowerCase() !== email) {
    throw new Error("Reset confirmation must match the selected test email.");
}
const app = initializeApp({ credential: applicationDefault(), projectId });
const auth = getAuth(app);
const db = getFirestore(app, database);
const user = await auth.getUserByEmail(email);
if (!user.emailVerified || user.email?.toLowerCase() !== email ||
    !user.providerData.some(p => p.providerId === "google.com" && p.email?.toLowerCase() === email)) {
    throw new Error("The selected user is not the expected verified Google account.");
}
const profile = db.collection("users").doc(user.uid);
const descendants = [];
async function inspect(parent) {
    for (const collection of await parent.listCollections()) {
        for (const doc of await collection.listDocuments()) {
            if (!doc.path.startsWith(profile.path + "/")) throw new Error("Out-of-scope document");
            descendants.push(doc);
            if (descendants.length > 450) {
                throw new Error("More than 450 documents: stop before writing; a separate reviewed migration is required.");
            }
            await inspect(doc);
        }
    }
}
await inspect(profile);
console.log(JSON.stringify({ projectId, database, accountMatched: true,
    existingProfile: (await profile.get()).exists,
    documentsToRemove: descendants.length, initialKoins: 5000000,
    mode: apply ? "apply" : "dry-run" }, null, 2));
if (!apply) process.exit(0);

// A single atomic batch removes the account's existing child documents and
// overwrites its profile, avoiding a partly reset account if the batch fails.
// The original Google/Firebase Authentication identity and UID are untouched.
// Valid placeholder fields are replaced by the normal onboarding screen.
const batch = db.batch();
for (const doc of descendants) batch.delete(doc);
batch.set(profile, {
    userId: user.uid,
    nickname: "Nuevo perfil",
    age: 18,
    gender: "prefiero_no_responder",
    grade: "otro",
    onboardingCompleted: false,
    testCompleted: false,
    primaryApproach: "experiencial",
    secondaryApproaches: [],
    approachScores: {},
    strengths: [],
    strategies: [],
    profileExplanation: "",
    confidencePercent: 0,
    evolutionNotice: "",
    xp: 0,
    level: 1,
    eduCoins: 5000000,
    streakDays: 0,
    longestStreak: 0,
    streakProtectors: 0,
    xpMultiplierRemaining: 0,
    extraHints: 2,
    dailyGoalLessons: 2,
    dailyLessonsCompleted: 0,
    lastActiveDate: "",
    activeDates: [],
    passingGrade: 3.0,
    unlockedBadges: [],
    completedMissionsDate: "",
    completedMissionIds: [],
    claimedStreakMilestones: [],
    strategyEvidenceScores: {},
    subjectStrategyMap: {},
    stagnationAlertTopicId: "",
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp()
});
await batch.commit();
const fresh = await profile.get();
if (fresh.get("eduCoins") !== 5000000 ||
    fresh.get("onboardingCompleted") !== false ||
    fresh.get("testCompleted") !== false ||
    (await profile.listCollections()).length !== 0) {
    throw new Error("Post-reset verification failed. Review this account before signing in.");
}
console.log("Reset verified: same Google login, fresh onboarding, 5,000,000 Koins.");
console.log("Clear Kiani's local app data on the test phone before logging in again. Do not clear Google account data.");
