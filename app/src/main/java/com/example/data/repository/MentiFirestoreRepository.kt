package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CoinTransaction
import com.example.data.model.DailyMissionsCatalog
import com.example.data.model.EduCoinRewards
import com.example.data.model.EvaluationRecord
import com.example.data.model.EvaluationType
import com.example.data.model.InventoryItem
import com.example.data.model.LearningApproach
import com.example.data.model.LearningProfileAnalysis
import com.example.data.model.LearningTopic
import com.example.data.model.MasteryStatus
import com.example.data.model.OrganizedTopicDraft
import com.example.data.model.PetStage
import com.example.data.model.ShopCatalog
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.data.model.StudentProfile
import com.example.data.model.TutorMessage
import com.example.data.model.VirtualPet
import com.example.data.security.PrivacySanitizer
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.SubjectCurriculumCatalog
import com.example.domain.pet.MochiEmotionalState
import com.example.domain.pet.MochiPetEngine
import com.example.domain.pet.MochiStateTransition
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class AssessmentOutcome(
    val grade: Double,
    val passed: Boolean,
    val coinsEarned: Long,
    val xpEarned: Long,
    val rewardDetails: List<String>,
    val newMasteryStatus: MasteryStatus,
    val nextReviewDays: Int,
    val streakUpdatedTo: Long,
    val petEvolvedTo: PetStage?
)

class MentiFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Debes iniciar sesión con Google para continuar.")
    }

    private fun todayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun yesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(110)
        return cleaned.ifBlank { "doc_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
    }

    // --- REALTIME OBSERVATION FLOWS ---

    fun observeProfile(userId: String): Flow<StudentProfile?> = flow {
        require(userId.isNotBlank()) { "userId requerido" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(StudentProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observePet(userId: String): Flow<VirtualPet?> = flow {
        require(userId.isNotBlank()) { "userId requerido" }
        val path = "users/$userId/pets/companion"
        emitAll(
            db.collection("users").document(userId)
                .collection("pets").document("companion")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(VirtualPet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeTopics(userId: String): Flow<List<LearningTopic>> = flow {
        require(userId.isNotBlank()) { "userId requerido" }
        val path = "users/$userId/topics"
        emitAll(
            db.collection("users").document(userId)
                .collection("topics")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LearningTopic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeEvaluations(userId: String): Flow<List<EvaluationRecord>> = flow {
        require(userId.isNotBlank()) { "userId requerido" }
        val path = "users/$userId/evaluations"
        emitAll(
            db.collection("users").document(userId)
                .collection("evaluations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EvaluationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<CoinTransaction>> = flow {
        require(userId.isNotBlank()) { "userId requerido" }
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId)
                .collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeInventory(userId: String): Flow<List<InventoryItem>> = flow {
        require(userId.isNotBlank()) { "userId requerido" }
        val path = "users/$userId/inventory"
        emitAll(
            db.collection("users").document(userId)
                .collection("inventory")
                .snapshots()
                .map { snap ->
                    snap.toObjects(InventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeTutorMessages(userId: String): Flow<List<TutorMessage>> = flow {
        require(userId.isNotBlank()) { "userId requerido" }
        val path = "users/$userId/tutor_messages"
        emitAll(
            db.collection("users").document(userId)
                .collection("tutor_messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TutorMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfSignedIn(
        error: Throwable,
        userId: String,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- ONBOARDING & LEARNING PROFILE ---

    suspend fun saveOnboardingProfile(
        nickname: String,
        age: Int,
        gender: String,
        grade: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val cleanNick = PrivacySanitizer.sanitizeNickname(nickname)
            val safeAge = age.coerceIn(10, 25).toLong()
            val safeGender = if (gender in listOf("femenino", "masculino", "no_binario", "prefiero_no_responder")) {
                gender
            } else "prefiero_no_responder"
            val safeGrade = if (grade == "undecimo") "undecimo" else "decimo"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "nickname" to cleanNick,
                        "age" to safeAge,
                        "gender" to safeGender,
                        "grade" to safeGrade,
                        "onboardingCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val today = todayDateString()
                val initialScores = LearningApproach.entries.associate { it.key to 50L }
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "nickname" to cleanNick,
                        "age" to safeAge,
                        "gender" to safeGender,
                        "grade" to safeGrade,
                        "onboardingCompleted" to true,
                        "testCompleted" to false,
                        "primaryApproach" to LearningApproach.EXPERIENCIAL.key,
                        "secondaryApproaches" to listOf(LearningApproach.ACTIVO.key),
                        "approachScores" to initialScores,
                        "strengths" to emptyList<String>(),
                        "strategies" to emptyList<String>(),
                        "profileExplanation" to "",
                        "confidencePercent" to 0L,
                        "evolutionNotice" to "",
                        "xp" to 0L,
                        "level" to 1L,
                        "eduCoins" to 0L,
                        "streakDays" to 0L,
                        "longestStreak" to 0L,
                        "streakProtectors" to 0L,
                        "xpMultiplierRemaining" to 0L,
                        "extraHints" to 2L,
                        "dailyGoalLessons" to 2L,
                        "dailyLessonsCompleted" to 0L,
                        "lastActiveDate" to "",
                        "activeDates" to emptyList<String>(),
                        "passingGrade" to 3.0,
                        "unlockedBadges" to emptyList<String>(),
                        "completedMissionsDate" to today,
                        "completedMissionIds" to emptyList<String>(),
                        "claimedStreakMilestones" to emptyList<Long>(),
                        "strategyEvidenceScores" to PedagogicalStrategy.entries.associate { it.key to 52L },
                        "subjectStrategyMap" to emptyMap<String, String>(),
                        "stagnationAlertTopicId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLearningTestResultsAndCreateEgg(
        analysis: LearningProfileAnalysis,
        existingProfile: StudentProfile?
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val userPath = "users/$uid"
        return try {
            val safePrimary = LearningApproach.fromKey(analysis.primaryApproach).key
            val safeSecondary = analysis.secondaryApproaches
                .map { LearningApproach.fromKey(it).key }
                .distinct()
                .filter { it != safePrimary }
                .take(4)
            val safeScores = analysis.approachScores.entries
                .take(12)
                .associate { (k, v) -> LearningApproach.fromKey(k).key to v.coerceIn(0L, 100L) }
                .ifEmpty { mapOf(safePrimary to 82L) }
            val safeStrengths = analysis.strengths.map { it.take(160) }.take(6)
            val safeStrategies = analysis.strategies.map { it.take(160) }.take(6)
            val safeExplanation = analysis.explanation.take(1400)
            val safeConfidence = analysis.confidencePercent.coerceIn(50L, 98L)

            db.collection("users").document(uid).update(
                mapOf(
                    "testCompleted" to true,
                    "primaryApproach" to safePrimary,
                    "secondaryApproaches" to safeSecondary,
                    "approachScores" to safeScores,
                    "strengths" to safeStrengths,
                    "strategies" to safeStrategies,
                    "profileExplanation" to safeExplanation,
                    "confidencePercent" to safeConfidence,
                    "evolutionNotice" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Award welcome badge "primer_paso" if not yet unlocked
            val currentBadges = existingProfile?.unlockedBadges ?: emptyList()
            if ("primer_paso" !in currentBadges) {
                db.collection("users").document(uid).update(
                    mapOf(
                        "unlockedBadges" to (currentBadges + "primer_paso").distinct().take(50),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Create mysterious mochi pet egg with random initial name ("Yuls" or "Kiani") if not yet created
            val petRef = db.collection("users").document(uid).collection("pets").document("companion")
            val petSnap = petRef.get().await()
            if (!petSnap.exists()) {
                val initialMochiName = MochiPetEngine.pickInitialPetName()
                petRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to initialMochiName,
                        "hatched" to false,
                        "stage" to PetStage.HUEVO.key,
                        "emotionalState" to MochiEmotionalState.CURIOSO.key,
                        "food" to 85L,
                        "happiness" to 90L,
                        "energy" to 90L,
                        "hygiene" to 95L,
                        "fitness" to 70L,
                        "education" to 75L,
                        "rest" to 90L,
                        "affection" to 90L,
                        "intelligence" to 12L,
                        "strength" to 10L,
                        "creativity" to 12L,
                        "agility" to 10L,
                        "curiosity" to 16L,
                        "petXp" to 0L,
                        "giftCount" to 0L,
                        "lastVisitEpochMs" to System.currentTimeMillis(),
                        "equippedSkin" to "skin_default",
                        "equippedOutfit" to "",
                        "equippedAccessory" to "",
                        "equippedDecor" to "",
                        "houseExpanded" to false,
                        "unlockedAnimations" to listOf("saludo"),
                        "lastDialogue" to "¡Algo suavecito late dentro del huevo! Toca para conocer a tu compañero mochi ($initialMochiName).",
                        "memories" to listOf("Apareció tras descubrir tu enfoque ${LearningApproach.fromKey(safePrimary).shortTitle}."),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun hatchPet(petName: String, studentNickname: String): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/pets/companion"
        return try {
            val cleanName = MochiPetEngine.normalizePetName(petName)
            val safeStudent = PrivacySanitizer.sanitizeNickname(studentNickname)
            val greeting = "¡Hola $safeStudent! Soy $cleanName, tu compañero mochi. ¡Hoy empieza nuestra aventura aprendiendo juntos!"
            db.collection("users").document(uid)
                .collection("pets").document("companion")
                .update(
                    mapOf(
                        "name" to cleanName,
                        "hatched" to true,
                        "stage" to PetStage.BEBE.key,
                        "emotionalState" to MochiEmotionalState.RADIANTE.key,
                        "lastVisitEpochMs" to System.currentTimeMillis(),
                        "lastDialogue" to greeting.take(580),
                        "memories" to listOf("Nació como mochi con el nombre $cleanName junto a $safeStudent."),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(cleanName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun renamePet(newName: String): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/pets/companion"
        return try {
            val cleanName = MochiPetEngine.normalizePetName(newName)
            db.collection("users").document(uid)
                .collection("pets").document("companion")
                .update(
                    mapOf(
                        "name" to cleanName,
                        "lastDialogue" to "¡Me encanta mi nuevo nombre, $cleanName!",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(cleanName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun persistGentlePetReturn(transition: MochiStateTransition): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/pets/companion"
        val pet = transition.updatedPet
        return try {
            db.collection("users").document(uid)
                .collection("pets").document("companion")
                .update(
                    mapOf(
                        "emotionalState" to transition.emotionalState.key,
                        "food" to pet.food,
                        "hygiene" to pet.hygiene,
                        "rest" to pet.rest,
                        "energy" to pet.energy,
                        "lastVisitEpochMs" to pet.lastVisitEpochMs,
                        "lastDialogue" to pet.lastDialogue.take(580),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileSettings(
        nickname: String,
        grade: String,
        dailyGoalLessons: Int,
        passingGrade: Double
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val cleanNick = nickname.trim().take(40).ifBlank { "Estudiante" }
            val safeGrade = if (grade == "undecimo") "undecimo" else "decimo"
            val safeGoal = dailyGoalLessons.coerceIn(1, 20).toLong()
            val safePassing = passingGrade.coerceIn(1.0, 5.0)
            db.collection("users").document(uid).update(
                mapOf(
                    "nickname" to cleanNick,
                    "grade" to safeGrade,
                    "dailyGoalLessons" to safeGoal,
                    "passingGrade" to safePassing,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun dismissEvolutionNotice(): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "evolutionNotice" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- TOPICS & PERSONALIZED LEARNING PATHS ---

    suspend fun createTopicsFromDrafts(drafts: List<OrganizedTopicDraft>): Result<List<String>> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val basePath = "users/$uid/topics"
        return try {
            val createdIds = mutableListOf<String>()
            for (draft in drafts.take(6)) {
                val docRef = db.collection("users").document(uid).collection("topics").document()
                val lessonTitles = draft.lessonTitles
                    .map { it.trim().take(100) }
                    .filter { it.isNotBlank() }
                    .take(6)
                    .ifEmpty { listOf("Fundamentos clave", "Práctica guiada", "Aplicación cotidiana", "Reto integrador") }

                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to draft.title.trim().take(115).ifBlank { "Tema de estudio" },
                        "subject" to draft.subject.trim().take(55).ifBlank { "General" },
                        "summary" to draft.summary.trim().take(580),
                        "masteryStatus" to MasteryStatus.NO_ESTUDIADO.key,
                        "recommendedApproach" to LearningApproach.fromKey(draft.recommendedApproach).key,
                        "totalLessons" to lessonTitles.size.toLong(),
                        "completedLessons" to 0L,
                        "lessonTitles" to lessonTitles,
                        "bestGrade" to 0.0,
                        "averageGrade" to 0.0,
                        "attemptsCount" to 0L,
                        "difficultyLevel" to 1L,
                        "reviewIntervalDays" to 1L,
                        "nextReviewEpochMs" to 0L,
                        "firstLessonBonusClaimed" to false,
                        "topicCompletionBonusClaimed" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                createdIds.add(docRef.id)
            }
            Result.success(createdIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, basePath)
            Result.failure(e)
        }
    }

    suspend fun deleteTopic(topicId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/topics/$topicId"
        return try {
            require(topicId.isNotBlank()) { "topicId requerido" }
            db.collection("users").document(uid).collection("topics").document(topicId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ACADEMIC EVALUATIONS, SPACED REPETITION, ADAPTIVE PROFILE & ECONOMY LEDGER ---

    suspend fun recordAssessmentOutcome(
        profile: StudentProfile,
        pet: VirtualPet?,
        topic: LearningTopic?,
        topicTitleFallback: String,
        lessonIndex: Int,
        evaluationType: EvaluationType,
        approachUsed: String,
        gradeRaw: Double,
        correctCount: Int,
        totalCount: Int,
        aiFeedback: String,
        weakConcepts: List<String>,
        strategyUsed: String = "",
        hintsUsed: Int = 0,
        evolvedNotice: String? = null,
        evolvedPrimaryApproach: String? = null,
        updatedApproachScores: Map<String, Long>? = null,
        updatedStrategyEvidenceScores: Map<String, Long>? = null,
        updatedSubjectStrategyMap: Map<String, String>? = null,
        stagnationAlertTopicId: String? = null
    ): Result<AssessmentOutcome> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val safeGrade = ((gradeRaw.coerceIn(0.0, 5.0)) * 10.0).roundToInt() / 10.0
        val passed = safeGrade >= profile.passingGrade
        val safeTotal = max(1, totalCount)
        val safeCorrect = correctCount.coerceIn(0, safeTotal)
        val topicId = topic?.id?.takeIf { it.isNotBlank() } ?: "general_review"
        val topicTitle = (topic?.title ?: topicTitleFallback).take(115).ifBlank { "Evaluación general" }
        val safeSubject = SubjectCurriculumCatalog.normalizeSubject(topic?.subject ?: "General").take(58)
        val safeStrategy = PedagogicalStrategy.fromKey(strategyUsed.ifBlank { approachUsed }).key

        return try {
            // 1. Write IMMUTABLE academic evaluation record (strictly decoupled from EduCoins)
            val evalRef = db.collection("users").document(uid).collection("evaluations").document()
            evalRef.set(
                mapOf(
                    "userId" to uid,
                    "topicId" to topicId,
                    "topicTitle" to topicTitle,
                    "subject" to safeSubject,
                    "evaluationType" to evaluationType.key,
                    "approachUsed" to LearningApproach.fromKey(approachUsed).key,
                    "strategyUsed" to safeStrategy,
                    "grade" to safeGrade,
                    "passed" to passed,
                    "correctCount" to safeCorrect.toLong(),
                    "totalCount" to safeTotal.toLong(),
                    "hintsUsed" to hintsUsed.coerceIn(0, 50).toLong(),
                    "miniTestReevaluation" to (evaluationType == EvaluationType.MINITEST_ADAPTATIVO),
                    "aiFeedback" to aiFeedback.take(1150),
                    "weakConcepts" to weakConcepts.map { it.take(100) }.take(8),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 2. Calculate Spaced Repetition & Dynamic Mastery Status for topic
            var newMastery = topic?.statusEnum ?: MasteryStatus.EN_APRENDIZAJE
            var nextReviewDays = 1
            var awardedFirstLessonBonus = false
            var awardedTopicCompletionBonus = false

            if (topic != null && topic.id.isNotBlank()) {
                val prevAttempts = topic.attemptsCount
                val newAttempts = prevAttempts + 1L
                val newAvg = (((topic.averageGrade * prevAttempts) + safeGrade) / newAttempts * 10.0).roundToInt() / 10.0
                val newBest = max(topic.bestGrade, safeGrade)

                val newCompletedLessons = if (evaluationType == EvaluationType.QUIZ_LECCION && passed) {
                    min(topic.totalLessons, max(topic.completedLessons, (lessonIndex + 1).toLong()))
                } else {
                    topic.completedLessons
                }

                // Spaced repetition intervals: 1 -> 3 -> 7 -> 14 -> 30 -> 60 days adapting to real performance
                val scheduleLadder = listOf(1, 3, 7, 14, 30, 60)
                val currentIdx = scheduleLadder.indexOfFirst { it >= topic.reviewIntervalDays.toInt() }
                    .let { if (it == -1) 0 else it }
                nextReviewDays = when {
                    safeGrade >= 4.3 -> scheduleLadder[min(scheduleLadder.lastIndex, currentIdx + 1)]
                    passed -> scheduleLadder[min(scheduleLadder.lastIndex, max(0, currentIdx))]
                    else -> 1 // Needs reinforcement soon
                }
                val nextReviewEpochMs = System.currentTimeMillis() + nextReviewDays * 86_400_000L

                val newDifficulty = when {
                    safeGrade >= 4.5 -> min(5L, topic.difficultyLevel + 1L)
                    safeGrade < profile.passingGrade -> max(1L, topic.difficultyLevel - 1L)
                    else -> topic.difficultyLevel
                }

                // Mastery is NOT automatically "Dominado" just by completing lessons — requires later verification!
                newMastery = when {
                    !passed -> MasteryStatus.NECESITA_REPASO
                    (evaluationType == EvaluationType.EXAMEN_TEMA ||
                        evaluationType == EvaluationType.REPASO_ESPACIADO ||
                        evaluationType == EvaluationType.EXAMEN_SORPRESA) &&
                        newCompletedLessons >= topic.totalLessons &&
                        safeGrade >= 4.0 &&
                        newAttempts >= 2L -> MasteryStatus.DOMINADO
                    newCompletedLessons >= topic.totalLessons && passed -> MasteryStatus.COMPRENDIDO
                    newCompletedLessons > 0L -> MasteryStatus.EN_APRENDIZAJE
                    else -> MasteryStatus.EN_APRENDIZAJE
                }

                if (evaluationType == EvaluationType.QUIZ_LECCION && passed && !topic.firstLessonBonusClaimed) {
                    awardedFirstLessonBonus = true
                }
                if (newCompletedLessons >= topic.totalLessons && passed && !topic.topicCompletionBonusClaimed) {
                    awardedTopicCompletionBonus = true
                }

                db.collection("users").document(uid)
                    .collection("topics").document(topic.id)
                    .update(
                        mapOf(
                            "masteryStatus" to newMastery.key,
                            "completedLessons" to newCompletedLessons,
                            "bestGrade" to newBest,
                            "averageGrade" to newAvg,
                            "attemptsCount" to newAttempts,
                            "difficultyLevel" to newDifficulty,
                            "reviewIntervalDays" to nextReviewDays.toLong(),
                            "nextReviewEpochMs" to nextReviewEpochMs,
                            "firstLessonBonusClaimed" to (topic.firstLessonBonusClaimed || awardedFirstLessonBonus),
                            "topicCompletionBonusClaimed" to (topic.topicCompletionBonusClaimed || awardedTopicCompletionBonus),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            // 3. Anti-farming EduCoins & XP computation with deterministic transaction ledger
            val today = todayDateString()
            val yesterday = yesterdayDateString()
            val rewardDetails = mutableListOf<String>()
            var totalCoinsToAdd = 0L
            val pendingTxs = mutableListOf<Triple<String, Long, String>>() // (refKey, amount, reason)

            suspend fun tryAddReward(refKey: String, amount: Long, reason: String) {
                if (amount <= 0L) return
                val txId = sanitizeDocId("tx_$refKey")
                val txRef = db.collection("users").document(uid).collection("transactions").document(txId)
                // Deduplicate against ledger so repeating easy lessons or double taps cannot farm coins
                val exists = txRef.get().await().exists()
                if (!exists) {
                    totalCoinsToAdd += amount
                    pendingTxs.add(Triple(txId, amount, reason))
                    rewardDetails.add("+$amount EduCoins · $reason")
                }
            }

            if (passed) {
                when (evaluationType) {
                    EvaluationType.QUIZ_LECCION -> {
                        tryAddReward(
                            "lesson_${topicId}_${lessonIndex}",
                            EduCoinRewards.COMPLETE_LESSON,
                            "Lección completada"
                        )
                        tryAddReward(
                            "quiz_${topicId}_${lessonIndex}_${today}",
                            EduCoinRewards.PASS_QUIZ,
                            "Quiz aprobado"
                        )
                    }
                    EvaluationType.EXAMEN_TEMA, EvaluationType.SEMANAL, EvaluationType.ACUMULATIVO -> {
                        tryAddReward(
                            "exam_${topicId}_${evaluationType.key}_${today}",
                            EduCoinRewards.PASS_QUIZ,
                            "${evaluationType.label} aprobado"
                        )
                    }
                    EvaluationType.EXAMEN_SORPRESA -> {
                        tryAddReward(
                            "surprise_${topicId}_${today}",
                            EduCoinRewards.PASS_SURPRISE_EXAM,
                            "Examen sorpresa aprobado"
                        )
                    }
                    EvaluationType.REPASO_ESPACIADO -> {
                        tryAddReward(
                            "recall_${topicId}_${today}",
                            EduCoinRewards.RECALL_OLD_TOPIC,
                            "Recordaste un tema anterior"
                        )
                    }
                    EvaluationType.MINIJUEGO -> {
                        tryAddReward(
                            "minigame_${topicId}_${today}",
                            EduCoinRewards.COMPLETE_LESSON,
                            "Minijuego educativo completado"
                        )
                    }
                    EvaluationType.MINITEST_ADAPTATIVO -> {
                        tryAddReward(
                            "minitest_${topicId}_${today}",
                            EduCoinRewards.RECALL_OLD_TOPIC,
                            "Minitest adaptativo superado"
                        )
                    }
                }

                if (awardedFirstLessonBonus) {
                    tryAddReward(
                        "new_topic_first_${topicId}",
                        EduCoinRewards.NEW_TOPIC_FIRST_LESSON_BONUS,
                        "Primera lección de tema nuevo"
                    )
                }
                if (awardedTopicCompletionBonus) {
                    tryAddReward(
                        "topic_complete_${topicId}",
                        EduCoinRewards.COMPLETE_TOPIC,
                        "Tema académico completado"
                    )
                }
                if (safeGrade >= 4.5) {
                    tryAddReward(
                        "outstanding_${topicId}_${evaluationType.key}_${today}",
                        EduCoinRewards.OUTSTANDING_GRADE_BONUS,
                        "Calificación sobresaliente (${String.format(Locale.US, "%.1f", safeGrade)})"
                    )
                }
            }

            // 4. Streak & Daily Missions (significant academic activity updates streak!)
            var newStreak = profile.streakDays
            var newLongest = profile.longestStreak
            var newProtectors = profile.streakProtectors
            val updatedActiveDates = (profile.activeDates + today).distinct().takeLast(365)
            val newDailyLessons = if (profile.lastActiveDate == today) {
                profile.dailyLessonsCompleted + 1L
            } else {
                1L
            }

            if (profile.lastActiveDate != today) {
                newStreak = when {
                    profile.lastActiveDate == yesterday -> profile.streakDays + 1L
                    profile.lastActiveDate.isNotBlank() && profile.streakProtectors > 0L -> {
                        newProtectors -= 1L
                        profile.streakDays + 1L
                    }
                    else -> 1L
                }
                newLongest = max(profile.longestStreak, newStreak)
                tryAddReward(
                    "streak_day_${today}",
                    EduCoinRewards.DAILY_STREAK_MAINTAINED,
                    "Racha diaria activa ($newStreak días)"
                )
            }

            val claimedMilestones = profile.claimedStreakMilestones.toMutableList()
            val badges = profile.unlockedBadges.toMutableList()
            if ("primera_leccion" !in badges && passed) badges.add("primera_leccion")
            if (safeGrade >= 4.5 && "nota_sobresaliente" !in badges) badges.add("nota_sobresaliente")
            if (newMastery == MasteryStatus.DOMINADO && "tema_dominado" !in badges) badges.add("tema_dominado")
            if ((evaluationType == EvaluationType.REPASO_ESPACIADO || evaluationType == EvaluationType.EXAMEN_SORPRESA) && passed && "memoria_fuerte" !in badges) {
                badges.add("memoria_fuerte")
            }

            if (newStreak >= 7L && 7L !in claimedMilestones) {
                claimedMilestones.add(7L)
                if ("racha_7" !in badges) badges.add("racha_7")
                tryAddReward("streak_milestone_7", EduCoinRewards.STREAK_7_DAYS, "¡Meta de 7 días de racha!")
            }
            if (newStreak >= 30L && 30L !in claimedMilestones) {
                claimedMilestones.add(30L)
                if ("racha_30" !in badges) badges.add("racha_30")
                tryAddReward("streak_milestone_30", EduCoinRewards.STREAK_30_DAYS, "¡Meta de 30 días de racha!")
            }
            if (newStreak >= 100L && 100L !in claimedMilestones) {
                claimedMilestones.add(100L)
                if ("racha_100" !in badges) badges.add("racha_100")
                tryAddReward("streak_milestone_100", EduCoinRewards.STREAK_100_DAYS, "¡Leyenda de 100 días de racha!")
            }

            // Daily missions completion check
            val missionIdsToday = if (profile.completedMissionsDate == today) {
                profile.completedMissionIds.toMutableList()
            } else {
                mutableListOf()
            }
            if (evaluationType == EvaluationType.QUIZ_LECCION && passed && "mision_leccion" !in missionIdsToday) {
                missionIdsToday.add("mision_leccion")
                tryAddReward("mission_leccion_${today}", EduCoinRewards.COMPLETE_DAILY_MISSION, "Misión diaria: 1 lección")
            }
            if ((evaluationType == EvaluationType.REPASO_ESPACIADO || evaluationType == EvaluationType.EXAMEN_SORPRESA) &&
                passed && "mision_tutor_o_repaso" !in missionIdsToday
            ) {
                missionIdsToday.add("mision_tutor_o_repaso")
                tryAddReward("mission_repaso_${today}", EduCoinRewards.COMPLETE_DAILY_MISSION, "Misión diaria: Repaso")
            }

            // 5. XP & Level calculation (respects temporary 2x XP advantage)
            val baseXp = if (passed) (30L + (safeGrade * 10.0).toLong()) else 15L
            val hasMultiplier = profile.xpMultiplierRemaining > 0L
            val xpEarned = if (hasMultiplier) baseXp * 2L else baseXp
            val newXp = profile.xp + xpEarned
            val newLevel = (newXp / 200L) + 1L
            val newMultiplierRemaining = if (hasMultiplier) max(0L, profile.xpMultiplierRemaining - 1L) else 0L
            val newCoinBalance = profile.eduCoins + totalCoinsToAdd

            // Commit transaction records
            var runningBalance = profile.eduCoins
            for ((txId, amount, reason) in pendingTxs) {
                runningBalance += amount
                db.collection("users").document(uid)
                    .collection("transactions").document(txId)
                    .set(
                        mapOf(
                            "userId" to uid,
                            "txType" to "earn",
                            "amount" to amount,
                            "reason" to reason.take(135),
                            "referenceKey" to txId.take(135),
                            "balanceAfter" to runningBalance,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            // Update student profile gamification + adaptive evolution if detected
            val profileUpdate = mutableMapOf<String, Any>(
                "xp" to newXp,
                "level" to newLevel,
                "eduCoins" to newCoinBalance,
                "streakDays" to newStreak,
                "longestStreak" to newLongest,
                "streakProtectors" to newProtectors,
                "xpMultiplierRemaining" to newMultiplierRemaining,
                "dailyLessonsCompleted" to newDailyLessons,
                "lastActiveDate" to today,
                "activeDates" to updatedActiveDates,
                "unlockedBadges" to badges.distinct().take(50),
                "completedMissionsDate" to today,
                "completedMissionIds" to missionIdsToday.distinct().take(20),
                "claimedStreakMilestones" to claimedMilestones.distinct().take(20),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!evolvedNotice.isNullOrBlank()) {
                profileUpdate["evolutionNotice"] = evolvedNotice.take(480)
            }
            if (!evolvedPrimaryApproach.isNullOrBlank()) {
                profileUpdate["primaryApproach"] = LearningApproach.fromKey(evolvedPrimaryApproach).key
            }
            if (!updatedApproachScores.isNullOrEmpty()) {
                profileUpdate["approachScores"] = updatedApproachScores.entries
                    .take(12)
                    .associate { (k, v) -> LearningApproach.fromKey(k).key to v.coerceIn(0L, 100L) }
            }
            if (!updatedStrategyEvidenceScores.isNullOrEmpty()) {
                profileUpdate["strategyEvidenceScores"] = updatedStrategyEvidenceScores.entries
                    .take(20)
                    .associate { (k, v) -> k.take(45) to v.coerceIn(0L, 100L) }
            }
            if (!updatedSubjectStrategyMap.isNullOrEmpty()) {
                profileUpdate["subjectStrategyMap"] = updatedSubjectStrategyMap.entries
                    .take(25)
                    .associate { (k, v) -> k.take(55) to v.take(45) }
            }
            if (stagnationAlertTopicId != null) {
                profileUpdate["stagnationAlertTopicId"] = stagnationAlertTopicId.take(128)
            }

            db.collection("users").document(uid).update(profileUpdate).await()

            // 6. Grow Virtual Pet with student's academic progress (isolated so pet sync error never breaks academic record)
            var evolvedStage: PetStage? = null
            if (pet != null && pet.hatched) {
                runCatching {
                    val petXpGain = if (passed) 35L else 15L
                    val nextPetXp = pet.petXp + petXpGain
                    val computedStage = PetStage.forXp(nextPetXp, hatched = true)
                    val finalStage = if (computedStage.order >= pet.petStage.order) computedStage else pet.petStage
                    if (finalStage.order > pet.petStage.order) {
                        evolvedStage = finalStage
                        if ("amigo_fiel" !in badges) {
                            db.collection("users").document(uid).update(
                                mapOf(
                                    "unlockedBadges" to (badges + "amigo_fiel").distinct().take(50),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                    val newMemory = "Estudiamos \"$topicTitle\" (nota ${String.format(Locale.US, "%.1f", safeGrade)})."
                    val memories = (pet.memories + newMemory).distinct().takeLast(25)
                    val petLine = when {
                        evolvedStage != null -> "¡Woooow! ¡Evolucioné a etapa ${evolvedStage!!.label} estudiando contigo!"
                        safeGrade >= 4.5 -> "¡Increíble nota en $topicTitle! Hoy aprendimos a lo grande."
                        passed -> "¡Genial! Hoy dominamos un paso más en $topicTitle."
                        else -> "¡Buen intento en $topicTitle! Practicar nos hace cada vez más fuertes."
                    }
                    val nextEmotion = if (evolvedStage != null) MochiEmotionalState.ORGULLOSO else if (passed) MochiEmotionalState.CELEBRANDO else MochiEmotionalState.CURIOSO
                    db.collection("users").document(uid)
                        .collection("pets").document("companion")
                        .update(
                            mapOf(
                                "stage" to finalStage.key,
                                "emotionalState" to nextEmotion.key,
                                "education" to min(100L, pet.education + 12L),
                                "happiness" to min(100L, pet.happiness + 8L),
                                "intelligence" to min(1000L, pet.intelligence + if (passed) 6L else 3L),
                                "curiosity" to min(1000L, pet.curiosity + 4L),
                                "petXp" to nextPetXp,
                                "lastVisitEpochMs" to System.currentTimeMillis(),
                                "lastDialogue" to petLine.take(580),
                                "memories" to memories,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    (err as? Exception)?.let { handleFirestoreError(it, OperationType.UPDATE, "users/$uid/pets/companion") }
                }
            }

            Result.success(
                AssessmentOutcome(
                    grade = safeGrade,
                    passed = passed,
                    coinsEarned = totalCoinsToAdd,
                    xpEarned = xpEarned,
                    rewardDetails = rewardDetails,
                    newMasteryStatus = newMastery,
                    nextReviewDays = nextReviewDays,
                    streakUpdatedTo = newStreak,
                    petEvolvedTo = evolvedStage
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/evaluations")
            Result.failure(e)
        }
    }

    // --- VIRTUAL PET CARE, WORLD ROOMS, SHOP & ADVANTAGES ---

    suspend fun performPetCareAction(
        profile: StudentProfile,
        pet: VirtualPet,
        action: String,
        customDialogue: String? = null,
        consumeInventoryItem: InventoryItem? = null
    ): Result<MochiStateTransition> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val petPath = "users/$uid/pets/companion"
        return try {
            val transition = MochiPetEngine.applyCareAction(
                pet = pet,
                action = action,
                item = consumeInventoryItem
            )
            val nextPet = transition.updatedPet

            if (consumeInventoryItem != null && consumeInventoryItem.id.isNotBlank() && consumeInventoryItem.quantity > 0L) {
                db.collection("users").document(uid)
                    .collection("inventory").document(consumeInventoryItem.id)
                    .update(
                        mapOf(
                            "quantity" to max(0L, consumeInventoryItem.quantity - 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            db.collection("users").document(uid)
                .collection("pets").document("companion")
                .update(
                    mapOf(
                        "stage" to nextPet.stage,
                        "emotionalState" to transition.emotionalState.key,
                        "food" to nextPet.food,
                        "happiness" to nextPet.happiness,
                        "energy" to nextPet.energy,
                        "hygiene" to nextPet.hygiene,
                        "fitness" to nextPet.fitness,
                        "education" to nextPet.education,
                        "rest" to nextPet.rest,
                        "affection" to nextPet.affection,
                        "intelligence" to nextPet.intelligence,
                        "strength" to nextPet.strength,
                        "creativity" to nextPet.creativity,
                        "agility" to nextPet.agility,
                        "curiosity" to nextPet.curiosity,
                        "petXp" to nextPet.petXp,
                        "giftCount" to nextPet.giftCount,
                        "lastVisitEpochMs" to nextPet.lastVisitEpochMs,
                        "lastDialogue" to (customDialogue ?: transition.feedbackMessage).take(580),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            // Secondary daily mission reward is isolated so a transient failure never fails pet care
            runCatching {
                completeDailyMissionIfEligible(profile, "mision_mascota", "Misión diaria: Cuidaste a tu mascota")
            }.onFailure { err ->
                if (err is CancellationException) throw err
            }

            Result.success(transition)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, petPath)
            Result.failure(e)
        }
    }

    suspend fun updatePetDialogue(dialogue: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/pets/companion"
        return try {
            db.collection("users").document(uid)
                .collection("pets").document("companion")
                .update(
                    mapOf(
                        "lastDialogue" to dialogue.take(580),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseShopItem(
        profile: StudentProfile,
        pet: VirtualPet?,
        item: ShopItem,
        existingInventory: List<InventoryItem>
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (profile.eduCoins < item.price) {
            return Result.failure(IllegalStateException("Necesitas ${item.price} EduCoins para comprar ${item.name}."))
        }
        val owned = existingInventory.firstOrNull { it.catalogId == item.catalogId }
        if (!item.consumable && owned != null && owned.quantity > 0L) {
            return Result.failure(IllegalStateException("Ya tienes ${item.name} en tu colección."))
        }

        return try {
            val newBalance = profile.eduCoins - item.price
            val txId = sanitizeDocId("spend_${item.catalogId}_${System.currentTimeMillis()}")

            // 1. Append spend ledger entry
            db.collection("users").document(uid)
                .collection("transactions").document(txId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "txType" to "spend",
                        "amount" to item.price,
                        "reason" to "Compra: ${item.name}".take(135),
                        "referenceKey" to txId.take(135),
                        "balanceAfter" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            // 2. Deduct EduCoins + apply immediate advantages (strictly non-grade advantages!)
            val profileUpdates = mutableMapOf<String, Any>(
                "eduCoins" to newBalance,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            when (item.catalogId) {
                "ventaja_pistas" -> profileUpdates["extraHints"] = min(500L, profile.extraHints + 3L)
                "ventaja_xp_2x" -> profileUpdates["xpMultiplierRemaining"] = min(100L, profile.xpMultiplierRemaining + 3L)
                "ventaja_protector_racha" -> profileUpdates["streakProtectors"] = min(100L, profile.streakProtectors + 1L)
            }
            db.collection("users").document(uid).update(profileUpdates).await()

            // 3. Upsert inventory item
            val invDocId = sanitizeDocId(item.catalogId)
            val invRef = db.collection("users").document(uid).collection("inventory").document(invDocId)
            val invSnap = invRef.get().await()
            if (invSnap.exists()) {
                val currentQty = invSnap.getLong("quantity") ?: 0L
                invRef.update(
                    mapOf(
                        "quantity" to min(999L, currentQty + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                invRef.set(
                    mapOf(
                        "userId" to uid,
                        "catalogId" to item.catalogId,
                        "name" to item.name.take(78),
                        "category" to item.category.key,
                        "quantity" to 1L,
                        "equipped" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 4. Auto-apply house expansion or unlocked animation to pet
            if (pet != null) {
                when (item.catalogId) {
                    "ampliacion_vivienda" -> {
                        db.collection("users").document(uid).collection("pets").document("companion")
                            .update(
                                mapOf(
                                    "houseExpanded" to true,
                                    "happiness" to 100L,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                    }
                    "ventaja_animacion_mascota" -> {
                        val anims = (pet.unlockedAnimations + "baile_estelar").distinct().take(30)
                        db.collection("users").document(uid).collection("pets").document("companion")
                            .update(
                                mapOf(
                                    "unlockedAnimations" to anims,
                                    "happiness" to min(100L, pet.happiness + 15L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                    }
                }
            }

            Result.success("¡Compraste ${item.name} por ${item.price} EduCoins!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/inventory/${item.catalogId}")
            Result.failure(e)
        }
    }

    suspend fun equipInventoryItem(pet: VirtualPet, item: InventoryItem): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val petPath = "users/$uid/pets/companion"
        return try {
            val field = when (item.category) {
                ShopCategory.SKIN.key -> "equippedSkin"
                ShopCategory.ROPA.key -> "equippedOutfit"
                ShopCategory.ACCESORIO.key -> "equippedAccessory"
                ShopCategory.DECORACION.key -> "equippedDecor"
                else -> return Result.failure(IllegalArgumentException("Este objeto no es equipable."))
            }
            val alreadyEquipped = when (field) {
                "equippedSkin" -> pet.equippedSkin == item.catalogId
                "equippedOutfit" -> pet.equippedOutfit == item.catalogId
                "equippedAccessory" -> pet.equippedAccessory == item.catalogId
                "equippedDecor" -> pet.equippedDecor == item.catalogId
                else -> false
            }
            val nextValue = if (alreadyEquipped) {
                if (field == "equippedSkin") "skin_default" else ""
            } else {
                item.catalogId
            }

            db.collection("users").document(uid)
                .collection("pets").document("companion")
                .update(
                    mapOf(
                        field to nextValue,
                        "emotionalState" to MochiEmotionalState.ORGULLOSO.key,
                        "happiness" to min(100L, pet.happiness + 5L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            db.collection("users").document(uid)
                .collection("inventory").document(item.id)
                .update(
                    mapOf(
                        "equipped" to !alreadyEquipped,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success(if (alreadyEquipped) "Objeto desequipado" else "¡${item.name} equipado!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, petPath)
            Result.failure(e)
        }
    }

    suspend fun consumeExtraHint(profile: StudentProfile): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (profile.extraHints <= 0L) {
            return Result.failure(IllegalStateException("No tienes pistas extra disponibles."))
        }
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "extraHints" to max(0L, profile.extraHints - 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- AI TUTOR MESSAGES ---

    suspend fun saveTutorMessage(
        sender: String,
        text: String,
        topicContext: String,
        profileForMission: StudentProfile? = null
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/tutor_messages"
        return try {
            val safeSender = if (sender == "model") "model" else "user"
            val sanitizedText = if (safeSender == "user") {
                PrivacySanitizer.redactPersonalData(text)
            } else text.trim()
            val docRef = db.collection("users").document(uid).collection("tutor_messages").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "sender" to safeSender,
                    "text" to sanitizedText.take(3950).ifBlank { "..." },
                    "topicContext" to topicContext.trim().take(115),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (safeSender == "user" && profileForMission != null) {
                runCatching {
                    completeDailyMissionIfEligible(
                        profileForMission,
                        "mision_tutor_o_repaso",
                        "Misión diaria: Consulta al Tutor IA"
                    )
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun completeDailyMissionIfEligible(
        profile: StudentProfile,
        missionId: String,
        reason: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        val today = todayDateString()
        val completedToday = if (profile.completedMissionsDate == today) {
            profile.completedMissionIds
        } else {
            emptyList()
        }
        if (missionId in completedToday) return

        val txId = sanitizeDocId("tx_mission_${missionId}_${today}")
        val txRef = db.collection("users").document(uid).collection("transactions").document(txId)
        if (txRef.get().await().exists()) return

        val reward = EduCoinRewards.COMPLETE_DAILY_MISSION
        val newBalance = profile.eduCoins + reward
        txRef.set(
            mapOf(
                "userId" to uid,
                "txType" to "earn",
                "amount" to reward,
                "reason" to reason.take(135),
                "referenceKey" to txId.take(135),
                "balanceAfter" to newBalance,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("users").document(uid).update(
            mapOf(
                "eduCoins" to newBalance,
                "completedMissionsDate" to today,
                "completedMissionIds" to (completedToday + missionId).distinct().take(20),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
