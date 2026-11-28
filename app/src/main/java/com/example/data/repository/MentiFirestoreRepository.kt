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
import com.example.data.model.EducationLevels
import com.example.data.model.StudentProfile
import com.example.data.model.TutorMessage
import com.example.data.model.VirtualPet
import com.example.data.resilience.EduCoinLedgerGuard
import com.example.data.resilience.PendingCoinReward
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
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.filter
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
    private val auth: FirebaseAuth = Firebase.auth,
    private val expectedUserId: String? = null
) : KianiProgressRepository {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Debes iniciar sesión con Google para continuar.")
        check(expectedUserId == null || expectedUserId == uid) { "La sesión cambió. Vuelve a abrir tu espacio Kiani." }
        return uid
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

    override fun observeProfile(userId: String): Flow<StudentProfile?> = flow {
        require(userId.isNotBlank()) { "userId requerido" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots(MetadataChanges.INCLUDE)
                .filter { snap -> snap.exists() || !snap.metadata.isFromCache }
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

    override fun observePet(userId: String): Flow<VirtualPet?> = flow {
        require(userId.isNotBlank()) { "userId requerido" }
        val path = "users/$userId/pets/companion"
        emitAll(
            db.collection("users").document(userId)
                .collection("pets").document("companion")
                .snapshots(MetadataChanges.INCLUDE)
                .filter { snap -> snap.exists() || !snap.metadata.isFromCache }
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

    override fun observeTopics(userId: String): Flow<List<LearningTopic>> = flow {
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

    override fun observeEvaluations(userId: String): Flow<List<EvaluationRecord>> = flow {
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

    override fun observeTransactions(userId: String): Flow<List<CoinTransaction>> = flow {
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

    override fun observeInventory(userId: String): Flow<List<InventoryItem>> = flow {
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

    override fun observeTutorMessages(userId: String): Flow<List<TutorMessage>> = flow {
        require(userId.isNotBlank()) { "userId requerido" }
        val path = "users/$userId/tutor_messages"
        emitAll(
            db.collection("users").document(userId)
                .collection("tutor_messages")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TutorMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).asReversed()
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

    override suspend fun saveOnboardingProfile(
        nickname: String,
        age: Int,
        gender: String,
        grade: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val cleanNick = PrivacySanitizer.sanitizeNickname(nickname)
            require(age in EducationLevels.MIN_AGE..EducationLevels.MAX_AGE) { "Edad fuera del rango admitido." }
            val safeAge = age.toLong()
            val safeGender = if (gender in listOf("femenino", "masculino", "no_binario", "prefiero_no_responder")) {
                gender
            } else "prefiero_no_responder"
            val safeGrade = EducationLevels.requireValid(grade)
            val docRef = db.collection("users").document(uid)
            // A temporary, server-controlled grant. Production rules deny access
            // to this document and release builds never attempt to read it.
            val grantRef = db.collection("internalTesting").document("initialCoins")
            val eligibleForTestGrant = if (com.example.BuildConfig.DEBUG &&
                auth.currentUser?.isEmailVerified == true &&
                auth.currentUser?.providerData?.any { it.providerId == "google.com" } == true) {
                try {
                    val grant = grantRef.get(com.google.firebase.firestore.Source.SERVER).await()
                    grant.getBoolean("enabled") == true &&
                        grant.getString("email") == auth.currentUser?.email &&
                        grant.getLong("amount") == 5000L &&
                        grant.getString("claimedUid") == ""
                } catch (e: CancellationException) {
                    throw e
                } catch (_: FirebaseFirestoreException) {
                    false
                }
            } else false
            db.runTransaction { transaction ->
            val snap = transaction.get(docRef)
            if (snap.exists()) {
                if (snap.getBoolean("onboardingCompleted") == true) return@runTransaction Unit
                transaction.update(docRef,
                    mapOf(
                        "nickname" to cleanNick,
                        "age" to safeAge,
                        "gender" to safeGender,
                        "grade" to safeGrade,
                        "onboardingCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val grant = if (eligibleForTestGrant) transaction.get(grantRef) else null
                val initialCoins = if (grant?.getBoolean("enabled") == true &&
                    grant.getString("email") == auth.currentUser?.email &&
                    grant.getLong("amount") == 5000L &&
                    grant.getString("claimedUid") == "") 5000L else 0L
                val today = todayDateString()
                val initialScores = LearningApproach.entries.associate { it.key to 50L }
                transaction.set(docRef,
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
                        "eduCoins" to initialCoins,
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
                )
                if (initialCoins == 5000L) {
                    transaction.update(grantRef, mapOf(
                        "claimedUid" to uid,
                        "claimedAt" to FieldValue.serverTimestamp()
                    ))
                }
            }
            Unit
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveLearningTestResultsAndCreateEgg(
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

    override suspend fun hatchPet(petName: String, studentNickname: String): Result<String> {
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

    override suspend fun renamePet(newName: String): Result<String> {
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

    override suspend fun persistGentlePetReturn(transition: MochiStateTransition): Result<Unit> {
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

    override suspend fun updateProfileSettings(
        nickname: String,
        grade: String,
        dailyGoalLessons: Int,
        passingGrade: Double
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val cleanNick = PrivacySanitizer.sanitizeNickname(nickname)
            val safeGrade = EducationLevels.requireValid(grade)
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

    override suspend fun dismissEvolutionNotice(): Result<Unit> {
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

    override suspend fun createTopicsFromDrafts(drafts: List<OrganizedTopicDraft>): Result<List<String>> {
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

    override suspend fun deleteTopic(topicId: String): Result<Unit> {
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

    override suspend fun recordAssessmentOutcome(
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
        strategyUsed: String,
        hintsUsed: Int,
        evolvedNotice: String?,
        evolvedPrimaryApproach: String?,
        updatedApproachScores: Map<String, Long>?,
        updatedStrategyEvidenceScores: Map<String, Long>?,
        updatedSubjectStrategyMap: Map<String, String>?,
        stagnationAlertTopicId: String?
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

            // 3. Anti-farming EduCoins, Streak, XP & Profile commit inside ONE atomic Firestore transaction
            val today = todayDateString()
            val yesterday = yesterdayDateString()
            val candidateRewards = mutableListOf<PendingCoinReward>()

            fun enqueueReward(refKey: String, amount: Long, reason: String) {
                if (amount <= 0L) return
                candidateRewards.add(
                    PendingCoinReward(
                        txId = EduCoinLedgerGuard.deterministicTxId(refKey),
                        amount = amount,
                        reason = reason
                    )
                )
            }

            if (passed) {
                when (evaluationType) {
                    EvaluationType.QUIZ_LECCION -> {
                        enqueueReward("lesson_${topicId}_${lessonIndex}", EduCoinRewards.COMPLETE_LESSON, "Lección completada")
                        enqueueReward("quiz_${topicId}_${lessonIndex}_${today}", EduCoinRewards.lessonQuizReward(safeGrade), "Quiz aprobado según calificación")
                    }
                    EvaluationType.EXAMEN_TEMA, EvaluationType.SEMANAL, EvaluationType.ACUMULATIVO -> {
                        enqueueReward("exam_${topicId}_${evaluationType.key}_${today}", EduCoinRewards.PASS_QUIZ, "${evaluationType.label} aprobado")
                    }
                    EvaluationType.EXAMEN_SORPRESA -> {
                        enqueueReward("surprise_${topicId}_${today}", EduCoinRewards.PASS_SURPRISE_EXAM, "Examen sorpresa aprobado")
                    }
                    EvaluationType.REPASO_ESPACIADO -> {
                        enqueueReward("recall_${topicId}_${today}", EduCoinRewards.RECALL_OLD_TOPIC, "Recordaste un tema anterior")
                    }
                    EvaluationType.MINIJUEGO -> {
                        enqueueReward("minigame_${topicId}_${today}", EduCoinRewards.COMPLETE_LESSON, "Minijuego educativo completado")
                    }
                    EvaluationType.MINITEST_ADAPTATIVO -> {
                        enqueueReward("minitest_${topicId}_${today}", EduCoinRewards.RECALL_OLD_TOPIC, "Minitest adaptativo superado")
                    }
                }
                if (awardedFirstLessonBonus) {
                    enqueueReward("new_topic_first_${topicId}", EduCoinRewards.NEW_TOPIC_FIRST_LESSON_BONUS, "Primera lección de tema nuevo")
                }
                if (awardedTopicCompletionBonus) {
                    enqueueReward("topic_complete_${topicId}", EduCoinRewards.COMPLETE_TOPIC, "Tema académico completado")
                }
                if (safeGrade >= 4.5 && evaluationType != EvaluationType.QUIZ_LECCION) {
                    enqueueReward(
                        "outstanding_${topicId}_${evaluationType.key}_${today}",
                        EduCoinRewards.OUTSTANDING_GRADE_BONUS,
                        "Calificación sobresaliente (${String.format(Locale.US, "%.1f", safeGrade)})"
                    )
                }
            }

            // Conditional daily streak & mission deterministic candidates (evaluated against live profile inside tx)
            val dailyStreakTxId = EduCoinLedgerGuard.deterministicTxId("streak_day_${today}")
            val streak7TxId = EduCoinLedgerGuard.deterministicTxId("streak_milestone_7")
            val streak30TxId = EduCoinLedgerGuard.deterministicTxId("streak_milestone_30")
            val streak100TxId = EduCoinLedgerGuard.deterministicTxId("streak_milestone_100")
            val missionLessonTxId = EduCoinLedgerGuard.deterministicTxId("mission_mision_leccion_${today}")
            val missionReviewTxId = EduCoinLedgerGuard.deterministicTxId("mission_mision_tutor_o_repaso_${today}")

            val allCandidateTxIds = (candidateRewards.map { it.txId } +
                listOf(dailyStreakTxId, streak7TxId, streak30TxId, streak100TxId, missionLessonTxId, missionReviewTxId))
                .distinct()

            val userRef = db.collection("users").document(uid)
            val txRefs = allCandidateTxIds.associateWith { txId ->
                userRef.collection("transactions").document(txId)
            }

            data class AtomicCreditResult(
                val coinsEarned: Long,
                val xpEarned: Long,
                val rewardDetails: List<String>,
                val streakUpdatedTo: Long,
                val badgesAfter: List<String>
            )

            val atomicResult = db.runTransaction { tx ->
                // PHASE A: Read ALL documents first (Firestore transaction requirement)
                val liveUserSnap = tx.get(userRef)
                val existingTxIds = txRefs.entries
                    .filter { (_, ref) -> tx.get(ref).exists() }
                    .map { it.key }
                    .toSet()

                val liveCoins = liveUserSnap.getLong("eduCoins") ?: profile.eduCoins
                val liveXp = liveUserSnap.getLong("xp") ?: profile.xp
                val liveStreak = liveUserSnap.getLong("streakDays") ?: profile.streakDays
                val liveLongest = liveUserSnap.getLong("longestStreak") ?: profile.longestStreak
                val liveProtectors = liveUserSnap.getLong("streakProtectors") ?: profile.streakProtectors
                val liveMultiplier = liveUserSnap.getLong("xpMultiplierRemaining") ?: profile.xpMultiplierRemaining
                val liveLastActive = liveUserSnap.getString("lastActiveDate") ?: profile.lastActiveDate
                val liveDailyLessons = liveUserSnap.getLong("dailyLessonsCompleted") ?: profile.dailyLessonsCompleted
                @Suppress("UNCHECKED_CAST")
                val liveActiveDates = (liveUserSnap.get("activeDates") as? List<String>) ?: profile.activeDates
                @Suppress("UNCHECKED_CAST")
                val liveBadges = ((liveUserSnap.get("unlockedBadges") as? List<String>) ?: profile.unlockedBadges).toMutableList()
                @Suppress("UNCHECKED_CAST")
                val liveClaimedMilestones = ((liveUserSnap.get("claimedStreakMilestones") as? List<Number>)?.map { it.toLong() }
                    ?: profile.claimedStreakMilestones).toMutableList()
                val liveMissionDate = liveUserSnap.getString("completedMissionsDate") ?: profile.completedMissionsDate
                @Suppress("UNCHECKED_CAST")
                val liveMissionIds = (if (liveMissionDate == today) {
                    (liveUserSnap.get("completedMissionIds") as? List<String>) ?: profile.completedMissionIds
                } else emptyList()).toMutableList()

                // Compute streak & dynamic milestone/mission rewards against LIVE server state
                var newStreak = liveStreak
                var newLongest = liveLongest
                var newProtectors = liveProtectors
                val updatedActiveDates = (liveActiveDates + today).distinct().takeLast(365)
                val newDailyLessons = if (liveLastActive == today) liveDailyLessons + 1L else 1L

                val sessionRewards = candidateRewards.toMutableList()

                if (liveLastActive != today) {
                    newStreak = when {
                        liveLastActive == yesterday -> liveStreak + 1L
                        liveLastActive.isNotBlank() && liveProtectors > 0L -> {
                            newProtectors -= 1L
                            liveStreak + 1L
                        }
                        else -> 1L
                    }
                    newLongest = max(liveLongest, newStreak)
                    sessionRewards.add(
                        PendingCoinReward(dailyStreakTxId, EduCoinRewards.DAILY_STREAK_MAINTAINED, "Racha diaria activa ($newStreak días)")
                    )
                }

                if ("primera_leccion" !in liveBadges && passed) liveBadges.add("primera_leccion")
                if (safeGrade >= 4.5 && "nota_sobresaliente" !in liveBadges) liveBadges.add("nota_sobresaliente")
                if (newMastery == MasteryStatus.DOMINADO && "tema_dominado" !in liveBadges) liveBadges.add("tema_dominado")
                if ((evaluationType == EvaluationType.REPASO_ESPACIADO || evaluationType == EvaluationType.EXAMEN_SORPRESA) &&
                    passed && "memoria_fuerte" !in liveBadges
                ) {
                    liveBadges.add("memoria_fuerte")
                }

                if (newStreak >= 7L && 7L !in liveClaimedMilestones) {
                    liveClaimedMilestones.add(7L)
                    if ("racha_7" !in liveBadges) liveBadges.add("racha_7")
                    sessionRewards.add(PendingCoinReward(streak7TxId, EduCoinRewards.STREAK_7_DAYS, "¡Meta de 7 días de racha!"))
                }
                if (newStreak >= 30L && 30L !in liveClaimedMilestones) {
                    liveClaimedMilestones.add(30L)
                    if ("racha_30" !in liveBadges) liveBadges.add("racha_30")
                    sessionRewards.add(PendingCoinReward(streak30TxId, EduCoinRewards.STREAK_30_DAYS, "¡Meta de 30 días de racha!"))
                }
                if (newStreak >= 100L && 100L !in liveClaimedMilestones) {
                    liveClaimedMilestones.add(100L)
                    if ("racha_100" !in liveBadges) liveBadges.add("racha_100")
                    sessionRewards.add(PendingCoinReward(streak100TxId, EduCoinRewards.STREAK_100_DAYS, "¡Leyenda de 100 días de racha!"))
                }

                if (evaluationType == EvaluationType.QUIZ_LECCION && passed && "mision_leccion" !in liveMissionIds) {
                    liveMissionIds.add("mision_leccion")
                    sessionRewards.add(PendingCoinReward(missionLessonTxId, EduCoinRewards.COMPLETE_DAILY_MISSION, "Misión diaria: 1 lección"))
                }
                if ((evaluationType == EvaluationType.REPASO_ESPACIADO || evaluationType == EvaluationType.EXAMEN_SORPRESA) &&
                    passed && "mision_tutor_o_repaso" !in liveMissionIds
                ) {
                    liveMissionIds.add("mision_tutor_o_repaso")
                    sessionRewards.add(PendingCoinReward(missionReviewTxId, EduCoinRewards.COMPLETE_DAILY_MISSION, "Misión diaria: Repaso"))
                }

                val claimed30Now = newStreak >= 30L && 30L in liveClaimedMilestones && streak30TxId !in existingTxIds &&
                    sessionRewards.any { it.txId == streak30TxId }
                val claimed100Now = newStreak >= 100L && 100L in liveClaimedMilestones && streak100TxId !in existingTxIds &&
                    sessionRewards.any { it.txId == streak100TxId }
                val maxSessionDelta = when {
                    claimed100Now -> EduCoinLedgerGuard.MAX_MILESTONE_100_SESSION_EARN_DELTA
                    claimed30Now -> EduCoinLedgerGuard.MAX_MILESTONE_30_SESSION_EARN_DELTA
                    else -> EduCoinLedgerGuard.MAX_NORMAL_SESSION_EARN_DELTA
                }
                val acceptedRewards = EduCoinLedgerGuard.filterNewRewards(
                    candidates = sessionRewards,
                    existingTxIds = existingTxIds,
                    maxSessionDelta = maxSessionDelta
                )
                val totalCoinsToAdd = acceptedRewards.sumOf { it.amount }
                val rewardDetails = acceptedRewards.map { "+${it.amount} EduCoins · ${it.reason}" }

                // XP & Level calculation (bounded <= 500 per update to match Firestore rules)
                val baseXp = if (passed) (30L + (safeGrade * 10.0).toLong()) else 15L
                val hasMultiplier = liveMultiplier > 0L && evaluationType == EvaluationType.QUIZ_LECCION
                val xpEarned = min(500L, if (hasMultiplier) baseXp * 2L else baseXp)
                val newXp = liveXp + xpEarned
                val newLevel = (newXp / 200L) + 1L
                val newMultiplierRemaining = EduCoinLedgerGuard.multiplierAfterAssessment(liveMultiplier, evaluationType == EvaluationType.QUIZ_LECCION)
                val newCoinBalance = liveCoins + totalCoinsToAdd

                // PHASE B: Commit all ledger entries and profile update atomically
                var runningBalance = liveCoins
                for (reward in acceptedRewards) {
                    runningBalance += reward.amount
                    val txDocRef = txRefs[reward.txId] ?: userRef.collection("transactions").document(reward.txId)
                    tx.set(
                        txDocRef,
                        mapOf(
                            "userId" to uid,
                            "txType" to "earn",
                            "amount" to reward.amount,
                            "reason" to reward.reason.take(135),
                            "referenceKey" to reward.txId,
                            "balanceAfter" to runningBalance,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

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
                    "unlockedBadges" to liveBadges.distinct().take(50),
                    "completedMissionsDate" to today,
                    "completedMissionIds" to liveMissionIds.distinct().take(20),
                    "claimedStreakMilestones" to liveClaimedMilestones.distinct().take(20),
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

                tx.update(userRef, profileUpdate)

                AtomicCreditResult(
                    coinsEarned = totalCoinsToAdd,
                    xpEarned = xpEarned,
                    rewardDetails = rewardDetails,
                    streakUpdatedTo = newStreak,
                    badgesAfter = liveBadges.distinct()
                )
            }.await()

            val totalCoinsToAdd = atomicResult.coinsEarned
            val xpEarned = atomicResult.xpEarned
            val rewardDetails = atomicResult.rewardDetails
            val newStreak = atomicResult.streakUpdatedTo
            val badges = atomicResult.badgesAfter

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

    override suspend fun performPetCareAction(
        profile: StudentProfile,
        pet: VirtualPet,
        action: String,
        customDialogue: String?,
        consumeInventoryItem: InventoryItem?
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

    override suspend fun updatePetDialogue(dialogue: String): Result<Unit> {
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

    override suspend fun purchaseShopItem(
        profile: StudentProfile,
        pet: VirtualPet?,
        item: ShopItem,
        existingInventory: List<InventoryItem>
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val localValidationError = EduCoinLedgerGuard.validatePurchase(
            liveEduCoins = profile.eduCoins,
            item = item,
            liveOwnedQuantity = existingInventory.firstOrNull { it.catalogId == item.catalogId }?.quantity ?: 0L
        )
        if (localValidationError != null) {
            return Result.failure(IllegalStateException(localValidationError))
        }

        return try {
            val userRef = db.collection("users").document(uid)
            val invDocId = sanitizeDocId(item.catalogId)
            val invRef = userRef.collection("inventory").document(invDocId)
            val petRef = userRef.collection("pets").document("companion")
            val txId = if (item.consumable) {
                sanitizeDocId("spend_${item.catalogId}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}")
            } else {
                // Deterministic ID for non-consumables prevents duplicate purchase even under multi-device races
                sanitizeDocId("spend_unique_${item.catalogId}")
            }
            val txRef = userRef.collection("transactions").document(txId)

            db.runTransaction { tx ->
                // PHASE A: Read all live server documents first
                val liveUserSnap = tx.get(userRef)
                val liveInvSnap = tx.get(invRef)
                val liveTxSnap = tx.get(txRef)
                val needsPetUpdate = item.catalogId == "ampliacion_vivienda" || item.catalogId == "ventaja_animacion_mascota"
                val livePetSnap = if (needsPetUpdate) tx.get(petRef) else null

                if (liveTxSnap.exists()) {
                    throw IllegalStateException("Esta compra ya fue procesada anteriormente.")
                }

                val liveCoins = liveUserSnap.getLong("eduCoins") ?: 0L
                val liveOwnedQty = if (liveInvSnap.exists()) (liveInvSnap.getLong("quantity") ?: 0L) else 0L
                val serverError = EduCoinLedgerGuard.validatePurchase(liveCoins, item, liveOwnedQty)
                if (serverError != null) {
                    throw IllegalStateException(serverError)
                }

                val newBalance = liveCoins - item.price
                val liveExtraHints = liveUserSnap.getLong("extraHints") ?: profile.extraHints
                val liveMultiplier = liveUserSnap.getLong("xpMultiplierRemaining") ?: profile.xpMultiplierRemaining
                val liveProtectors = liveUserSnap.getLong("streakProtectors") ?: profile.streakProtectors
                val capacityError = EduCoinLedgerGuard.validateBenefitCapacity(
                    item.catalogId, liveExtraHints, liveMultiplier, liveProtectors
                )
                if (capacityError != null) throw IllegalStateException(capacityError)
                if (needsPetUpdate && livePetSnap?.exists() != true) {
                    throw IllegalStateException("Necesitas una mascota activa para comprar esta mejora.")
                }
                if (item.catalogId == "ampliacion_vivienda" && livePetSnap?.getBoolean("houseExpanded") == true) {
                    throw IllegalStateException("Tu vivienda ya está ampliada.")
                }
                if (item.catalogId == "ventaja_animacion_mascota") {
                    val animations = (livePetSnap?.get("unlockedAnimations") as? List<*>).orEmpty()
                    if ("baile_estelar" in animations || animations.size >= 30) {
                        throw IllegalStateException("No puedes añadir esta animación a tu colección.")
                    }
                }

                // PHASE B: Atomic ledger write + EduCoins deduction + inventory upsert + pet perk
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "spend",
                        "amount" to item.price,
                        "reason" to "Compra: ${item.name}".take(135),
                        "referenceKey" to txId,
                        "balanceAfter" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val profileUpdates = mutableMapOf<String, Any>(
                    "eduCoins" to newBalance,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                when (item.catalogId) {
                    "ventaja_pistas" -> profileUpdates["extraHints"] = min(500L, liveExtraHints + 3L)
                    "ventaja_xp_2x" -> profileUpdates["xpMultiplierRemaining"] = min(100L, liveMultiplier + 3L)
                    "ventaja_protector_racha" -> profileUpdates["streakProtectors"] = min(100L, liveProtectors + 1L)
                }
                tx.update(userRef, profileUpdates)

                if (liveInvSnap.exists()) {
                    tx.update(
                        invRef,
                        mapOf(
                            "quantity" to min(999L, liveOwnedQty + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        invRef,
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
                    )
                }

                if (livePetSnap != null && livePetSnap.exists()) {
                    when (item.catalogId) {
                        "ampliacion_vivienda" -> {
                            tx.update(
                                petRef,
                                mapOf(
                                    "houseExpanded" to true,
                                    "happiness" to 100L,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        "ventaja_animacion_mascota" -> {
                            @Suppress("UNCHECKED_CAST")
                            val currentAnims = (livePetSnap.get("unlockedAnimations") as? List<String>) ?: (pet?.unlockedAnimations ?: emptyList())
                            val currentHappiness = livePetSnap.getLong("happiness") ?: (pet?.happiness ?: 85L)
                            tx.update(
                                petRef,
                                mapOf(
                                    "unlockedAnimations" to (currentAnims + "baile_estelar").distinct().take(30),
                                    "happiness" to min(100L, currentHappiness + 15L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }
            }.await()

            Result.success("¡Compraste ${item.name} por ${item.price} EduCoins!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/inventory/${item.catalogId}")
            Result.failure(e)
        }
    }

    override suspend fun equipInventoryItem(pet: VirtualPet, item: InventoryItem): Result<String> {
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

    override suspend fun consumeExtraHint(profile: StudentProfile): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (profile.extraHints <= 0L) {
            return Result.failure(IllegalStateException("No tienes pistas extra disponibles."))
        }
        return try {
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snapshot = tx.get(userRef)
                val remaining = snapshot.getLong("extraHints") ?: 0L
                if (!snapshot.exists() || remaining <= 0L) {
                    throw IllegalStateException("No tienes pistas extra disponibles.")
                }
                tx.update(userRef, mapOf(
                    "extraHints" to remaining - 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- AI TUTOR MESSAGES ---

    override suspend fun saveTutorMessage(
        sender: String,
        text: String,
        topicContext: String,
        profileForMission: StudentProfile?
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
        val uid = requireUserId()
        if (profile.userId != uid) return
        val today = todayDateString()
        val txId = EduCoinLedgerGuard.deterministicTxId("mission_${missionId}_${today}")
        val userRef = db.collection("users").document(uid)
        val txRef = userRef.collection("transactions").document(txId)

        db.runTransaction { tx ->
            val userSnap = tx.get(userRef)
            val txSnap = tx.get(txRef)
            if (txSnap.exists() || !userSnap.exists()) return@runTransaction

            val liveMissionDate = userSnap.getString("completedMissionsDate").orEmpty()
            @Suppress("UNCHECKED_CAST")
            val completedToday = if (liveMissionDate == today) {
                (userSnap.get("completedMissionIds") as? List<String>).orEmpty()
            } else emptyList()
            if (missionId in completedToday) return@runTransaction

            val liveCoins = userSnap.getLong("eduCoins") ?: profile.eduCoins
            val reward = EduCoinRewards.COMPLETE_DAILY_MISSION
            val newBalance = liveCoins + reward

            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "txType" to "earn",
                    "amount" to reward,
                    "reason" to reason.take(135),
                    "referenceKey" to txId,
                    "balanceAfter" to newBalance,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            tx.update(
                userRef,
                mapOf(
                    "eduCoins" to newBalance,
                    "completedMissionsDate" to today,
                    "completedMissionIds" to (completedToday + missionId).distinct().take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }
}
