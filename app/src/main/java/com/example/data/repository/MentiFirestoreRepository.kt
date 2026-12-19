package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CoinTransaction
import com.example.data.model.DailyMissionsCatalog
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
import com.example.data.model.VirtualPet
import com.example.data.resilience.EduCoinLedgerGuard
import com.example.data.security.PrivacySanitizer
import com.example.data.security.RegistrationPolicy
import com.example.firebase.hasGoogleIdentity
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
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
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

class MentiFirestoreRepository private constructor(
    private val db: FirebaseFirestore,
    private val accountUid: String,
    private val purchaseAttempts: android.content.SharedPreferences,
    private val auth: FirebaseAuth = Firebase.auth
) {
    @Volatile private var profileRequiresServerSnapshot = false

    constructor(context: Context, accountUid: String) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        accountUid = accountUid,
        purchaseAttempts = context.applicationContext.getSharedPreferences("kiani_koin_attempts", Context.MODE_PRIVATE)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.takeIf { it.uid == accountUid && it.hasGoogleIdentity() }?.uid
            ?: throw FirebaseFirestoreException(
                "No Google session for the current account.",
                FirebaseFirestoreException.Code.UNAUTHENTICATED
            )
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
        check(userId == requireUserId()) { "El perfil pertenece a otra cuenta." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots(MetadataChanges.INCLUDE)
                .filter { snapshot ->
                    val fromCache = snapshot.metadata.isFromCache
                    !snapshot.metadata.hasPendingWrites() &&
                        (!fromCache || (snapshot.exists() && !profileRequiresServerSnapshot))
                }
                .map { snap ->
                    requireUserId()
                    if (!snap.metadata.isFromCache) profileRequiresServerSnapshot = false
                    if (snap.exists()) {
                        snap.toObject(StudentProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.also { check(it.userId == userId) { "El perfil pertenece a otra cuenta." } }
                            ?.let { if (snap.getLong("koinPolicy") == 1L) it else it.copy(eduCoins = 0L) }
                    } else null
                }
                .withFirstProfileDeadline()
                .catch { error ->
                    val code = (error as? FirebaseFirestoreException)?.code
                    if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                        code == FirebaseFirestoreException.Code.UNAUTHENTICATED
                    ) profileRequiresServerSnapshot = true
                    logStreamErrorIfSignedIn(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observePet(userId: String): Flow<VirtualPet?> = flow {
        check(userId == requireUserId()) { "El perfil pertenece a otra cuenta." }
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
        check(userId == requireUserId()) { "El perfil pertenece a otra cuenta." }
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
        check(userId == requireUserId()) { "El perfil pertenece a otra cuenta." }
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
        check(userId == requireUserId()) { "El perfil pertenece a otra cuenta." }
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId)
                .collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.documents.filter { it.getBoolean("koinVerified") == true }
                        .mapNotNull { it.toObject(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeInventory(userId: String): Flow<List<InventoryItem>> = flow {
        check(userId == requireUserId()) { "El perfil pertenece a otra cuenta." }
        val path = "users/$userId/inventory"
        emitAll(
            db.collection("users").document(userId)
                .collection("inventory")
                .snapshots()
                .map { snap ->
                    snap.documents.filter { it.getBoolean("koinVerified") == true }
                        .mapNotNull { it.toObject(InventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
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

    // Basic enrollment is separate from privileged profile and AI eligibility.
    suspend fun saveBasicEnrollment(grade: String): Result<String> {
        return try {
            val uid = requireUserId()
            val safeGrade = EducationLevels.requireValid(grade)
            val ref = db.collection("basicEnrollments").document(uid)
            val savedGrade = db.runTransaction { transaction ->
                check(requireUserId() == uid)
                val snapshot = transaction.get(ref)
                if (snapshot.exists()) {
                    EducationLevels.requireValid(requireNotNull(snapshot.getString("grade")))
                } else {
                    transaction.set(ref, mapOf("grade" to safeGrade, "createdAt" to FieldValue.serverTimestamp()))
                    safeGrade
                }
            }.await()
            check(requireUserId() == uid)
            Result.success(savedGrade)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveOnboardingProfile(
        nickname: String,
        age: Int,
        gender: String,
        grade: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val cleanNick = requireNotNull(RegistrationPolicy.nickname(nickname)) { "Escribe un apodo sin datos de contacto." }
            require(RegistrationPolicy.validAge(age)) { "Edad fuera del rango admitido." }
            val safeAge = age.toLong()
            val safeGender = gender.takeIf { it in RegistrationPolicy.genders } ?: RegistrationPolicy.PRIVATE_GENDER
            val safeGrade = EducationLevels.requireValid(grade)
            val docRef = db.collection("users").document(uid)
            db.runTransaction { transaction ->
            requireUserId()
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
                        "eduCoins" to 0L,
                        "koinPolicy" to 1L,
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
            val safeConfidence = analysis.confidencePercent.coerceIn(0L, 100L)

            val profileRef = db.collection("users").document(uid)
            val petRef = profileRef.collection("pets").document("companion")
            val initialMochiName = MochiPetEngine.pickInitialPetName()
            val diagnosticUpdate = mapOf(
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

            // Both writes succeed together, or neither does. Firestore reads precede all
            // writes, and retries preserve any already-created companion.
            db.runTransaction { transaction ->
                check(requireUserId() == uid)
                val liveProfile = transaction.get(profileRef)
                val petSnap = transaction.get(petRef)
                check(liveProfile.getBoolean("onboardingCompleted") == true &&
                    liveProfile.getString("userId") == uid) { "El registro no está completo." }
                if (existingProfile != null) check(liveProfile.getString("grade") == existingProfile.grade) {
                    "El nivel educativo cambió. Vuelve a abrir el diagnóstico."
                }
                transaction.update(profileRef, diagnosticUpdate)
                if (!petSnap.exists()) transaction.set(petRef,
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
                )
                check(requireUserId() == uid)
                Unit
            }.await()
            check(requireUserId() == uid)

            // Rules intentionally separate gamification changes from diagnostic changes.
            // Read badges live rather than overwriting another device's awards with a stale list.
            // A badge failure cannot undo an already-confirmed diagnostic and pet.
            try {
                db.runTransaction { transaction ->
                    check(requireUserId() == uid)
                    val live = transaction.get(profileRef)
                    val badges = live.toObject(StudentProfile::class.java)?.unlockedBadges.orEmpty()
                    if ("primer_paso" !in badges && badges.size < 50) {
                        transaction.update(profileRef, mapOf(
                            "unlockedBadges" to (badges + "primer_paso"),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ))
                    }
                    check(requireUserId() == uid)
                    Unit
                }.await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("MentiFirestoreRepository", "Welcome badge could not be updated after diagnostic")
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
            val cleanNick = requireNotNull(RegistrationPolicy.nickname(nickname)) { "Escribe un apodo sin datos de contacto." }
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

    /**
     * Persists reviewed native-practice evidence once. It deliberately does not update topics,
     * streaks, XP, inventory or Koins; those require a separately verified reward authority.
     */
    internal suspend fun recordVerifiedPracticeEvidence(
        profile: StudentProfile,
        topic: LearningTopic?,
        evidence: VerifiedPracticeEvidence
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/evaluations/${evidence.documentId}"
        return try {
            val fields = evidence.fields(uid, profile, topic)
            val ref = db.collection("users").document(uid)
                .collection("evaluations").document(evidence.documentId)
            db.runTransaction { tx ->
                val existing = tx.get(ref)
                if (!existing.exists()) {
                    tx.set(ref, fields + ("createdAt" to FieldValue.serverTimestamp()))
                } else {
                    // A retry is successful only for the same immutable evidence.
                    require(existing.getString("userId") == fields["userId"])
                    require(existing.getString("topicId") == fields["topicId"])
                    require(existing.getString("topicTitle") == fields["topicTitle"])
                    require(existing.getString("subject") == fields["subject"])
                    require(existing.getString("evaluationType") == fields["evaluationType"])
                    require(existing.getString("approachUsed") == fields["approachUsed"])
                    require(existing.getString("strategyUsed") == fields["strategyUsed"])
                    require(existing.getDouble("grade") == fields["grade"])
                    require(existing.getBoolean("passed") == fields["passed"])
                    require(existing.getLong("correctCount") == fields["correctCount"])
                    require(existing.getLong("totalCount") == fields["totalCount"])
                    require(existing.getLong("hintsUsed") == fields["hintsUsed"])
                    require(existing.getBoolean("miniTestReevaluation") == fields["miniTestReevaluation"])
                    require(existing.getString("aiFeedback") == fields["aiFeedback"])
                    @Suppress("UNCHECKED_CAST")
                    require((existing.get("weakConcepts") as? List<String>).orEmpty() == fields["weakConcepts"])
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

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

            // Academic progress remains available without authority to credit the wallet.
            val today = todayDateString()
            val yesterday = yesterdayDateString()
            val userRef = db.collection("users").document(uid)

            data class AtomicCreditResult(
                val xpEarned: Long,
                val streakUpdatedTo: Long,
                val badgesAfter: List<String>
            )

            val atomicResult = db.runTransaction { tx ->
                val liveUserSnap = tx.get(userRef)
                val liveXp = liveUserSnap.getLong("xp") ?: profile.xp
                val liveStreak = liveUserSnap.getLong("streakDays") ?: profile.streakDays
                val liveLongest = liveUserSnap.getLong("longestStreak") ?: profile.longestStreak
                val liveProtectors = liveUserSnap.getLong("streakProtectors") ?: profile.streakProtectors
                val liveMultiplier = liveUserSnap.getLong("xpMultiplierRemaining") ?: 0L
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
                }
                if (newStreak >= 30L && 30L !in liveClaimedMilestones) {
                    liveClaimedMilestones.add(30L)
                    if ("racha_30" !in liveBadges) liveBadges.add("racha_30")
                }
                if (newStreak >= 100L && 100L !in liveClaimedMilestones) {
                    liveClaimedMilestones.add(100L)
                    if ("racha_100" !in liveBadges) liveBadges.add("racha_100")
                }

                if (evaluationType == EvaluationType.QUIZ_LECCION && passed && "mision_leccion" !in liveMissionIds) {
                    liveMissionIds.add("mision_leccion")
                }
                if ((evaluationType == EvaluationType.REPASO_ESPACIADO || evaluationType == EvaluationType.EXAMEN_SORPRESA) &&
                    passed && "mision_tutor_o_repaso" !in liveMissionIds
                ) {
                    liveMissionIds.add("mision_tutor_o_repaso")
                }

                // XP & Level calculation (bounded <= 500 per update to match Firestore rules)
                val baseXp = if (passed) (30L + (safeGrade * 10.0).toLong()) else 15L
                val hasMultiplier = liveMultiplier > 0L
                val xpEarned = min(500L, if (hasMultiplier) baseXp * 2L else baseXp)
                val newXp = liveXp + xpEarned
                val newLevel = (newXp / 200L) + 1L
                val newMultiplierRemaining = if (hasMultiplier) max(0L, liveMultiplier - 1L) else 0L
                val profileUpdate = mutableMapOf<String, Any>(
                    "xp" to newXp,
                    "level" to newLevel,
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
                    xpEarned = xpEarned,
                    streakUpdatedTo = newStreak,
                    badgesAfter = liveBadges.distinct()
                )
            }.await()

            val xpEarned = atomicResult.xpEarned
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
                    coinsEarned = 0L,
                    xpEarned = xpEarned,
                    rewardDetails = emptyList(),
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
            val userRef = db.collection("users").document(uid)
            val petRef = userRef.collection("pets").document("companion")
            val expectedCategory = when (action) {
                "feed_item" -> ShopCategory.COMIDA
                "give_gift" -> ShopCategory.REGALO
                "play_toy" -> ShopCategory.JUGUETE
                else -> null
            }
            require((consumeInventoryItem != null) == (expectedCategory != null)) {
                "Selecciona un objeto válido para esta actividad."
            }
            val invRef = consumeInventoryItem?.let {
                require(it.id.isNotBlank() && !it.id.contains('/')) { "Objeto inválido." }
                userRef.collection("inventory").document(it.id)
            }
            val transition = db.runTransaction { tx ->
                val livePet = tx.get(petRef).toObject(VirtualPet::class.java)
                    ?: throw IllegalStateException("No encontramos a tu mascota.")
                require(livePet.hatched) { "Primero debe nacer tu mascota." }
                val liveItem = invRef?.let { ref ->
                    val snapshot = tx.get(ref)
                    require(snapshot.getBoolean("koinVerified") == true) {
                        "El objeto necesita verificación."
                    }
                    val owned = snapshot.toObject(InventoryItem::class.java)
                        ?: throw IllegalStateException("El objeto ya no está disponible.")
                    val catalog = ShopCatalog.byId(owned.catalogId)
                        ?: throw IllegalStateException("El objeto no pertenece al catálogo.")
                    require(owned.userId == uid && owned.quantity > 0L &&
                        owned.catalogId == consumeInventoryItem?.catalogId &&
                        owned.category == catalog.category.key && catalog.category == expectedCategory) {
                        "No tienes un objeto válido para esta actividad."
                    }
                    owned
                }
                val result = MochiPetEngine.applyCareAction(livePet, action, liveItem)
                val nextPet = result.updatedPet
                if (invRef != null && liveItem != null &&
                    ShopCatalog.byId(liveItem.catalogId)?.consumable == true) {
                    tx.update(invRef, mapOf(
                        "quantity" to liveItem.quantity - 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
                tx.update(petRef,
                    mapOf(
                        "stage" to nextPet.stage,
                        "emotionalState" to result.emotionalState.key,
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
                        "lastDialogue" to (customDialogue ?: result.feedbackMessage).take(580),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                result
            }.await()

            // Secondary daily mission reward is isolated so a transient failure never fails pet care
            runCatching {
                completeDailyMissionIfEligible(uid, "mision_mascota")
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

    suspend fun purchaseShopItem(
        profile: StudentProfile,
        pet: VirtualPet?,
        item: ShopItem
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (profile.userId != uid || !EduCoinLedgerGuard.isCanonicalOffer(item)) {
            return Result.failure(IllegalArgumentException("El artículo o su precio no coincide con el catálogo."))
        }

        return try {
            val userRef = db.collection("users").document(uid)
            val invDocId = sanitizeDocId(item.catalogId)
            val invRef = userRef.collection("inventory").document(invDocId)
            val petRef = userRef.collection("pets").document("companion")
            val attemptKey = "${uid}_${item.catalogId}"
            val txId = if (item.consumable) {
                withContext(Dispatchers.IO) {
                    synchronized(purchaseAttempts) {
                        purchaseAttempts.getString(attemptKey, null) ?: run {
                            val id = "koin_buy_${item.catalogId}_${UUID.randomUUID().toString().replace("-", "")}"
                            check(purchaseAttempts.edit().putString(attemptKey, id).commit()) {
                                "No pudimos guardar el identificador de compra."
                            }
                            id
                        }
                    }
                }
            } else "koin_buy_${item.catalogId}"
            val txRef = userRef.collection("transactions").document(txId)

            db.runTransaction { tx ->
                // PHASE A: Read all live server documents first
                val liveUserSnap = tx.get(userRef)
                val liveInvSnap = tx.get(invRef)
                val liveTxSnap = tx.get(txRef)
                val needsPetUpdate = item.catalogId == "ampliacion_vivienda" || item.catalogId == "ventaja_animacion_mascota"
                val livePetSnap = if (needsPetUpdate) tx.get(petRef) else null

                if (liveTxSnap.exists()) {
                    require(liveTxSnap.getBoolean("koinVerified") == true &&
                        liveTxSnap.getString("catalogId") == item.catalogId &&
                        liveTxSnap.getString("txType") == "spend") { "Identificador de compra inválido." }
                    return@runTransaction
                }

                require(liveUserSnap.getLong("koinPolicy") == 1L) { "Tu saldo requiere revisión antes de comprar." }
                require(!liveInvSnap.exists() || liveInvSnap.getBoolean("koinVerified") == true) {
                    "Este artículo requiere revisión en tu inventario."
                }
                val liveCoins = liveUserSnap.getLong("eduCoins") ?: 0L
                val liveOwnedQty = if (liveInvSnap.exists()) (liveInvSnap.getLong("quantity") ?: 0L) else 0L
                val serverError = EduCoinLedgerGuard.validatePurchase(liveCoins, item, liveOwnedQty)
                if (serverError != null) {
                    throw IllegalStateException(serverError)
                }

                val newBalance = liveCoins - item.price
                val liveExtraHints = liveUserSnap.getLong("extraHints") ?: 0L
                val liveMultiplier = liveUserSnap.getLong("xpMultiplierRemaining") ?: 0L
                val liveProtectors = liveUserSnap.getLong("streakProtectors") ?: 0L

                // PHASE B: Atomic ledger write + EduCoins deduction + inventory upsert + pet perk
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "spend",
                        "catalogId" to item.catalogId,
                        "koinVerified" to true,
                        "amount" to item.price,
                        "reason" to "Compra: ${item.name}".take(135),
                        "referenceKey" to txId,
                        "balanceAfter" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val profileUpdates = mutableMapOf<String, Any>(
                    "eduCoins" to newBalance,
                    "lastKoinReceipt" to txId,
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
                            "quantity" to liveOwnedQty + 1L,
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
                            "koinVerified" to true,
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

            if (item.consumable) {
                withContext(Dispatchers.IO) {
                    synchronized(purchaseAttempts) {
                        if (purchaseAttempts.getString(attemptKey, null) == txId) {
                            purchaseAttempts.edit().remove(attemptKey).commit()
                        }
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
            val catalog = ShopCatalog.byId(item.catalogId)
                ?: throw IllegalArgumentException("Objeto desconocido.")
            require(!catalog.consumable && catalog.category.key == item.category &&
                item.id.isNotBlank() && !item.id.contains('/')) { "Objeto no equipable." }
            val field = when (catalog.category) {
                ShopCategory.SKIN -> "equippedSkin"
                ShopCategory.ROPA -> "equippedOutfit"
                ShopCategory.ACCESORIO -> "equippedAccessory"
                ShopCategory.DECORACION -> "equippedDecor"
                else -> throw IllegalArgumentException("Este objeto no es equipable.")
            }
            val userRef = db.collection("users").document(uid)
            val petRef = userRef.collection("pets").document("companion")
            val invRef = userRef.collection("inventory").document(item.id)
            val equipped = db.runTransaction { tx ->
                val livePet = tx.get(petRef)
                require(livePet.exists() && livePet.getBoolean("hatched") == true) {
                    "Primero debe nacer tu mascota."
                }
                val snapshot = tx.get(invRef)
                require(snapshot.getBoolean("koinVerified") == true) {
                    "El objeto necesita verificación."
                }
                val owned = snapshot.toObject(InventoryItem::class.java)
                    ?: throw IllegalStateException("No tienes este objeto.")
                require(owned.userId == uid && owned.catalogId == catalog.catalogId &&
                    owned.category == catalog.category.key && owned.quantity > 0L) {
                    "No tienes este objeto."
                }
                val previous = livePet.getString(field).orEmpty()
                val alreadyEquipped = previous == catalog.catalogId
                val previousRef = previous.takeIf {
                    it.isNotBlank() && it != "skin_default" && !alreadyEquipped
                }?.let { userRef.collection("inventory").document(sanitizeDocId(it)) }
                val previousOwned = previousRef?.let { tx.get(it) }
                val nextValue = if (alreadyEquipped) {
                    if (field == "equippedSkin") "skin_default" else ""
                } else catalog.catalogId
                tx.update(petRef, mapOf(
                    field to nextValue,
                    "emotionalState" to MochiEmotionalState.ORGULLOSO.key,
                    "happiness" to min(100L, (livePet.getLong("happiness") ?: 85L) + 5L),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                tx.update(invRef, mapOf(
                    "equipped" to !alreadyEquipped,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                if (previousRef != null && previousRef != invRef &&
                    previousOwned?.getBoolean("koinVerified") == true &&
                    previousOwned.getString("catalogId") == previous &&
                    previousOwned.getString("category") == catalog.category.key) {
                    tx.update(previousRef, mapOf(
                        "equipped" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
                !alreadyEquipped
            }.await()
            Result.success(if (equipped) "¡${catalog.name} equipado!" else "Objeto desequipado")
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

    private suspend fun completeDailyMissionIfEligible(uid: String, missionId: String) {
        val today = todayDateString()
        val userRef = db.collection("users").document(uid)
        db.runTransaction { tx ->
            val user = tx.get(userRef)
            if (!user.exists()) return@runTransaction
            val completed = if (user.getString("completedMissionsDate") == today) {
                (user.get("completedMissionIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
            } else emptyList()
            if (missionId !in completed) {
                tx.update(userRef, mapOf(
                    "completedMissionsDate" to today,
                    "completedMissionIds" to (completed + missionId).take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }
        }.await()
    }
}
