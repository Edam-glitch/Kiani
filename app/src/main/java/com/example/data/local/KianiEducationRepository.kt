package com.example.data.local

import androidx.room.withTransaction
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import org.json.JSONArray
import com.example.data.model.*
import com.example.data.repository.VerifiedPracticeEvidence
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pet.MochiPetEngine
import com.example.domain.pet.MochiStateTransition
import com.example.data.repository.AssessmentOutcome
import com.example.data.security.RegistrationPolicy
import com.example.ui.components.OfflineLearningLibrary
import com.example.domain.pedagogy.KaleVerifiedPractice
import java.text.Normalizer
import java.util.Locale

internal data class LocalWallet(val balance:Long=0,val inventory:List<InventoryItem> = emptyList(),
                                val transactions:List<CoinTransaction> = emptyList(),val consumptions:List<Pair<String,String>> = emptyList(),
                                val hints:Long=0,val multipliers:Long=0,val protectors:Long=0,val xp:Long=0,val streak:Long=0,
                                val day: String = "", val dayCompleted: Long = 0)

data class KianiEducationProfile(val accountId: String, val nickname: String, val educationLevel: String, val testCompleted: Boolean)

class KianiEducationRepository(
    internal val database: KianiDatabase,
    private val practiceClock: () -> Long = System::currentTimeMillis
) {
    private val dao = database.records()
    private val education = EducationalRecords(database)
    internal suspend fun protectPreviousProgress(account: String) = education.migrate(account)
    suspend fun activeAccount(): String? = dao.get("installation", "identity", "active")?.payload
    suspend fun registrationAvailable(): Boolean = database.withTransaction {
        activeAccount() == null && dao.profileAccounts().isEmpty()
    }
    suspend fun register(nickname: String, level: String): String = KianiRegistration(database).begin(nickname, level)
    fun observeProfile(accountId: String) = dao.observe(accountId, "profile", "student").map { record ->
        record?.let {
            val json = JSONObject(it.payload)
            KianiEducationProfile(accountId, json.getString("nickname"), json.getString("educationLevel"), json.getBoolean("testCompleted"))
        }
    }
    suspend fun dashboard(accountId: String): Pair<StudentProfile, VirtualPet?> {
        require(activeAccount() == accountId)
        val record = requireNotNull(dao.get(accountId, "profile", "student"))
        val json = JSONObject(record.payload)
        val analysis = education.get(accountId, "diagnostic", "analysis")?.payload?.let(::JSONObject)
        val scores = analysis?.optJSONObject("scores")
        val profile = StudentProfile(
            id = accountId, userId = accountId, nickname = json.getString("nickname"),
            age = 0, grade = json.getString("educationLevel"), onboardingCompleted = true,
            testCompleted = json.getBoolean("testCompleted"),
            primaryApproach = analysis?.optString("primaryApproach") ?: LearningApproach.EXPERIENCIAL.key,
            secondaryApproaches = strings(analysis?.optJSONArray("secondary")),
            approachScores = scores?.keys()?.asSequence()?.associateWith { scores.getLong(it) }.orEmpty(),
            strengths = strings(analysis?.optJSONArray("strengths")),
            strategies = strings(analysis?.optJSONArray("strategies")),
            profileExplanation = analysis?.optString("explanation").orEmpty(),
            confidencePercent = analysis?.optLong("confidence") ?: 0L,
            dailyGoalLessons = json.optLong("dailyGoal", 2),
            passingGrade = json.optDouble("passingGrade", 3.0)
        )
        val pet = dao.get(accountId, "pet", "mochi")?.payload?.let { decodePet(accountId, JSONObject(it)) }
        return profile to pet
    }

    // Local practice never credits a server wallet or records an official grade.
    suspend fun learning(accountId: String): Pair<List<LearningTopic>, List<EvaluationRecord>> {
        val snapshot = learningSnapshot(accountId)
        return snapshot.topics to snapshot.evaluations
    }

    internal data class LearningSnapshot(
        val topics: List<LearningTopic>,
        val evaluations: List<EvaluationRecord>,
        val hiddenTopics: Map<String, String>
    )

    internal suspend fun learningSnapshot(accountId: String): LearningSnapshot = database.withTransaction {
        val hidden = mutableMapOf<String, String>()
        require(activeAccount() == accountId)
        val records = dao.snapshot(accountId)
        val evaluations = records.filter { it.category == "local_practice" }.mapNotNull { record ->
            val j = JSONObject(education.decode(record).payload)
            val card = OfflineLearningLibrary.cards.firstOrNull { it.id == j.getString("topic") } ?: return@mapNotNull null
            EvaluationRecord(id = record.recordId, userId = accountId, topicId = card.id,
                topicTitle = card.title, subject = card.area, evaluationType = j.getString("type"),
                grade = j.getDouble("grade"), passed = j.getBoolean("passed"),
                correctCount = j.getLong("correct"), totalCount = j.getLong("total"),
                aiFeedback = "Práctica local de contenido revisado.")
        }
        // Preserve the original passing decision across review attempts and grade changes.
        val completed = evaluations.asSequence().filter { it.passed }.map { it.topicId }.toSet()
        val topics = records.filter { it.category == "local_topic" }.mapNotNull { record ->
            val card = OfflineLearningLibrary.cards.firstOrNull { it.id == record.recordId } ?: return@mapNotNull null
            val j = JSONObject(education.decode(record).payload)
            if (!j.optBoolean("enabled", true)) {
                hidden[card.id] = card.title
                return@mapNotNull null
            }
            val attempts = j.optLong("attempts")
            LearningTopic(id = card.id, userId = accountId, title = card.title, subject = card.area,
                summary = card.summary, totalLessons = 1, lessonTitles = listOf(card.title),
                completedLessons = if (card.id in completed) 1 else 0,
                localReviewIndices = j.optJSONArray("missed")?.let { list ->
                    (0 until list.length()).mapNotNull { list.opt(it) as? Int }
                }.orEmpty(),
                attemptsCount = attempts, bestGrade = j.optDouble("best", 0.0),
                averageGrade = if (attempts > 0) j.optDouble("sum", 0.0) / attempts else 0.0,
                masteryStatus = j.optString("mastery", MasteryStatus.NO_ESTUDIADO.key),
                reviewIntervalDays = 1, nextReviewEpochMs = j.optLong("review"))
        }
        val settings = JSONObject(requireNotNull(dao.get(accountId, "profile", "student")).payload)
        val level = settings.getString("educationLevel")
        val legacyLevel = settings.optString("legacyVerifiedLevel", level)
        val verified = records.filter { it.category == "verified_practice" }.mapNotNull { record ->
            val j = JSONObject(education.decode(record).payload)
            if (j.optString("educationLevel", legacyLevel) != level) return@mapNotNull null
            val course = PracticeCourse.values().first { it.id == j.getString("course") }
            val method = KaleMethod.values().first { it.key == j.getString("method") }
            val evidence = VerifiedPracticeEvidence(course, method, j.getInt("correct"),
                j.getInt("total"), record.recordId)
            j.getLong("sequence") to EvaluationRecord(
                id = evidence.documentId, userId = accountId, topicId = "verified_${course.id}",
                topicTitle = course.title, subject = course.subject, approachUsed = method.strategy.key,
                strategyUsed = method.strategy.key, grade = evidence.grade, passed = j.getBoolean("passed"),
                correctCount = evidence.correct.toLong(), totalCount = evidence.total.toLong(),
                localMethodKey = method.key, aiFeedback = evidence.decision.message
            )
        }.sortedByDescending { it.first }.map { it.second }
        // Only credit enabled catalog topics matched by KALE at the current level.
        // Keep local grades, review history and wallet independent from verified evidence.
        val passedCourses = verified.asSequence().filter { it.passed }.map { it.topicId }.toSet()
        val progress = topics.map { topic ->
            if (topic.completedLessons > 0 || passedCourses.isEmpty()) return@map topic
            val course = KaleVerifiedPractice.courseForTopic(topic.title, topic.subject) ?: return@map topic
            if ("verified_${course.id}" in passedCourses) topic.copy(completedLessons = 1L) else topic
        }
        LearningSnapshot(progress, verified + evaluations, hidden)
    }

    // Append only. A retry never changes the original order, grade threshold or wallet.
    internal suspend fun recordVerified(accountId: String, evidence: VerifiedPracticeEvidence, expectedLevel: String? = null) {
        database.withTransaction {
            require(activeAccount() == accountId)
            val settings = JSONObject(requireNotNull(dao.get(accountId, "profile", "student")).payload)
            val level = settings.getString("educationLevel")
            require(expectedLevel == null || expectedLevel == level)
            val previous = education.get(accountId, "verified_practice", evidence.attemptId)
            if (previous != null) {
                val old = JSONObject(previous.payload)
                val legacyLevel = settings.optString("legacyVerifiedLevel", level)
                require(old.optString("educationLevel", legacyLevel) == level)
                require(old.getString("course") == evidence.course.id &&
                    old.getString("method") == evidence.method.key &&
                    old.getInt("correct") == evidence.correct && old.getInt("total") == evidence.total)
                return@withTransaction
            }
            val profile = dashboard(accountId).first
            require(profile.userId == accountId && profile.onboardingCompleted)
            val result = JSONObject().put("course", evidence.course.id).put("method", evidence.method.key)
                .put("correct", evidence.correct).put("total", evidence.total)
                .put("educationLevel", profile.grade)
                .put("passed", evidence.grade >= profile.passingGrade)
                .put("sequence", dao.verifiedCount(accountId) + 1)
            education.insert(KianiRecord(accountId, "verified_practice", evidence.attemptId, result.toString(), 1))
        }
    }

    suspend fun addTopics(accountId: String, input: String): Int = database.withTransaction {
        require(activeAccount() == accountId)
        val queries = input.split(',', ';', '\n').map(::normalized).filter { it.isNotBlank() }.toSet()
        val cards = OfflineLearningLibrary.cards.filter { normalized(it.title) in queries || normalized(it.area) in queries }
        cards.forEach { card ->
            val j = education.get(accountId, "local_topic", card.id)?.payload?.let(::JSONObject) ?: JSONObject()
            putRecord(accountId, "local_topic", card.id, j.put("enabled", true).toString())
        }
        cards.size
    }

    internal suspend fun restoreTopic(owner: String, topicId: String): Boolean = database.withTransaction {
        require(activeAccount() == owner)
        if (OfflineLearningLibrary.cards.none { it.id == topicId }) return@withTransaction false
        val row = education.get(owner, "local_topic", topicId) ?: return@withTransaction false
        val payload = JSONObject(row.payload)
        if (payload.optBoolean("enabled", true)) return@withTransaction false
        putRecord(owner, "local_topic", topicId, payload.put("enabled", true).toString())
        true
    }

    suspend fun hideTopic(accountId: String, topicId: String) = database.withTransaction {
        require(activeAccount() == accountId)
        val record = requireNotNull(education.get(accountId, "local_topic", topicId))
        putRecord(accountId, "local_topic", topicId, JSONObject(record.payload).put("enabled", false).toString())
    }

    // Commit the final score separately so an interrupted reward transaction can be replayed.
    private fun validateMissed(missed: List<Int>, correct: Int, total: Int) {
        require(missed.size == total - correct && missed.distinct().size == missed.size &&
            missed.all { it in 0 until total })
    }

    internal suspend fun stagePractice(account: String, attempt: String, topic: String,
        type: EvaluationType, correct: Int, total: Int, missed: List<Int> = emptyList()) = database.withTransaction {
        require(activeAccount() == account && attempt.isNotBlank())
        require(total == OfflineLearningLibrary.open(topic)?.questions?.size && correct in 0..total)
        requireNotNull(education.get(account, "local_topic", topic))
        if (missed.isNotEmpty()) validateMissed(missed, correct, total)
        val payload = JSONObject().put("topic", topic).put("type", type.name)
            .apply { if (missed.isNotEmpty()) put("missed", JSONArray(missed)) }
            .put("correct", correct).put("total", total).toString()
        if (education.get(account, "local_practice", attempt) != null) return@withTransaction
        val previous = education.get(account, "pending_practice", attempt)
        if (previous == null) {
            education.insert(KianiRecord(account, "pending_practice", attempt, payload, 1))
        } else require(previous.payload == payload)
    }

    internal suspend fun saveFinalPractice(account: String, attempt: String, topic: String,
        type: EvaluationType, correct: Int, total: Int, missed: List<Int> = emptyList()): AssessmentOutcome {
        stagePractice(account, attempt, topic, type, correct, total, missed)
        return recordPractice(account, attempt, topic, type, correct, total)
    }

    internal data class Recovery(val recovered: Int, val pending: Int)

    internal suspend fun recoverPractices(account: String): Recovery {
        require(activeAccount() == account)
        val rows = dao.pendingPractices(account)
        var recovered = 0
        var failed = 0
        for (row in rows) {
            try {
                // Another recovery or a manual retry may already have consumed this attempt.
                val applied = database.withTransaction {
                    require(activeAccount() == account)
                    val current = education.get(account, "pending_practice", row.recordId)
                        ?: return@withTransaction false
                    val data = JSONObject(current.payload)
                    require(current.recordId.isNotBlank())
                    // Avoid implicit rounding and numeric string coercion.
                    val correct = data.get("correct") as Int
                    val total = data.get("total") as Int
                    // Older attempts omit indices. Never apply a partially corrupted review.
                    if (data.has("missed")) {
                        val indices = data.getJSONArray("missed")
                        validateMissed(List(indices.length()) { indices.get(it) as Int }, correct, total)
                    }
                    recordPractice(account, current.recordId, data.get("topic") as String,
                        EvaluationType.valueOf(data.get("type") as String),
                        correct, total)
                    true
                }
                if (applied) recovered++
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep the original row. Each attempt has its own reward transaction.
                require(activeAccount() == account)
                failed++
            }
        }
        return Recovery(recovered, failed)
    }

    suspend fun recordPractice(accountId: String, attemptId: String, topicId: String, type: EvaluationType,
                               correct: Int, total: Int): AssessmentOutcome = database.withTransaction {
        require(activeAccount() == accountId)
        val lesson = requireNotNull(OfflineLearningLibrary.open(topicId))
        require(total == lesson.questions.size && correct in 0..total)
        val profile = dashboard(accountId).first
        val topic = requireNotNull(education.get(accountId, "local_topic", topicId))
        val grade = correct * 5.0 / total
        val old = education.get(accountId, "local_practice", attemptId)
        val passed = old?.let { JSONObject(it.payload).getBoolean("passed") } ?: (grade >= profile.passingGrade)
        val mastery = if (passed) MasteryStatus.COMPRENDIDO else MasteryStatus.NECESITA_REPASO
        var previouslyRewarded = false
        var coins = 0L
        var xp = 0L
        if (old == null) {
            val wallet = offlineState(accountId)
            previouslyRewarded = wallet.alreadyRewarded(topicId)
            if (passed) {
                coins = wallet.reward(topicId, EduCoinRewards.COMPLETE_LESSON +
                    EduCoinRewards.COMPLETE_TOPIC + EduCoinRewards.NEW_TOPIC_FIRST_LESSON_BONUS)
                xp = wallet.recordXp(isLesson = type == EvaluationType.QUIZ_LECCION, nowMillis = practiceClock())
                putRecord(accountId, "local_wallet", "state", wallet.encode())
            }
            val result = JSONObject().put("topic", topicId).put("type", type.key)
                .put("grade", grade).put("passed", passed).put("correct", correct).put("total", total)
            education.insert(KianiRecord(accountId, "local_practice", attemptId, result.toString(), 1))
            val j = JSONObject(topic.payload)
            val pending = education.get(accountId, "pending_practice", attemptId)
            val missed = pending?.let { JSONObject(it.payload).optJSONArray("missed") }
            if (passed || missed == null) j.remove("missed") else j.put("missed", missed)
            putRecord(accountId, "local_topic", topicId, j.put("attempts", j.optLong("attempts") + 1)
                .put("best", maxOf(j.optDouble("best", 0.0), grade)).put("sum", j.optDouble("sum", 0.0) + grade)
                .put("mastery", mastery.key).put("review", System.currentTimeMillis() + 86_400_000L).toString())
        } else {
            val j = JSONObject(old.payload)
            require(j.getString("topic") == topicId && j.getString("type") == type.key &&
                j.getInt("correct") == correct && j.getInt("total") == total)
        }
        dao.delete(accountId, "pending_practice", attemptId)
        val rewardNotice = when {
            old != null -> "Este intento ya estaba registrado. Tu saldo y tu experiencia siguen iguales."
            previouslyRewarded -> "Ya recibiste los Koins de este tema. Puedes seguir practicando sin cambiar tu saldo."
            coins > 0 -> "Recibiste $coins Koins por aprobar este tema por primera vez."
            !passed -> {
                val minimum = (correct + 1..total).first { it * 5.0 / total >= profile.passingGrade }
                "Acertaste $correct de $total. En un nuevo intento, acierta al menos $minimum de $total para aprobar este tema y ganar Koins."
            }
            else -> "Práctica registrada sin añadir Koins."
        }
        AssessmentOutcome(grade, passed, coins, xp, listOf(rewardNotice),
            mastery, 1, 0, null)
    }

    private fun normalized(value: String): String = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)

    suspend fun loadAnswers(accountId: String): List<DiagnosticAnswerRecord> {
        require(activeAccount() == accountId)
        val array = education.get(accountId, "diagnostic", "checkpoint")?.payload?.let(::JSONArray) ?: return emptyList()
        return (0 until array.length()).map { index ->
            val j = array.getJSONObject(index)
            DiagnosticAnswerRecord(j.getInt("step"), j.getString("category"), j.getString("question"),
                j.getString("answer"), j.getString("approach"), j.getBoolean("correct"))
        }
    }

    suspend fun saveAnswers(accountId: String, answers: List<DiagnosticAnswerRecord>) = database.withTransaction {
        require(activeAccount() == accountId)
        require(answers.size <= 12 && answers.map { it.stepIndex } == answers.indices.toList())
        val array = JSONArray()
        answers.forEach { a -> array.put(JSONObject().put("step", a.stepIndex).put("category", a.categoryLabel)
            .put("question", a.questionText).put("answer", a.selectedOptionText).put("approach", a.approachTag)
            .put("correct", a.solvedCorrectly)) }
        putRecord(accountId, "diagnostic", "checkpoint", array.toString())
    }

    suspend fun saveDiagnostic(accountId: String, analysis: LearningProfileAnalysis) = database.withTransaction {
        val scores = JSONObject()
        analysis.approachScores.forEach { (key, value) -> scores.put(key, value) }
        val json = JSONObject().put("primaryApproach", analysis.primaryApproach)
            .put("secondary", JSONArray(analysis.secondaryApproaches)).put("scores", scores)
            .put("strengths", JSONArray(analysis.strengths)).put("strategies", JSONArray(analysis.strategies))
            .put("explanation", analysis.explanation).put("confidence", analysis.confidencePercent)
        saveDiagnostic(accountId, json.toString())
        putRecord(accountId, "diagnostic", "checkpoint", "[]")
        ensureCompanion(accountId)
    }

    // Shared by both completions. Never replace an existing pet or create a classic analysis for P1.
    internal suspend fun ensureCompanion(accountId: String) = database.withTransaction {
        require(activeAccount() == accountId)
        if (dao.get(accountId, "pet", "mochi") == null) {
            putRecord(accountId, "pet", "mochi", encodePet(VirtualPet(id = "mochi", userId = accountId,
                name = MochiPetEngine.pickInitialPetName())).toString())
        }
    }

    suspend fun updateSettings(accountId: String, nickname: String, level: String, goal: Int, passing: Double) = database.withTransaction {
        require(activeAccount() == accountId)
        val safeNickname = requireNotNull(RegistrationPolicy.nickname(nickname))
        require(goal in 1..20 && passing in 1.0..5.0)
        EducationLevels.requireValid(level)
        val profile = requireNotNull(dao.get(accountId, "profile", "student"))
        val json = JSONObject(profile.payload)
        // Older attempts had no level. Pin them once, before changing the active level.
        if (!json.has("legacyVerifiedLevel") && json.getString("educationLevel") != level) {
            json.put("legacyVerifiedLevel", json.getString("educationLevel"))
        }
        json.put("nickname", safeNickname).put("educationLevel", level)
            .put("dailyGoal", goal).put("passingGrade", passing)
        check(dao.update(accountId, "profile", "student", json.toString(), profile.revision) == 1)
    }

    suspend fun hatch(accountId: String, name: String) = database.withTransaction {
        require(activeAccount() == accountId)
        val record = requireNotNull(dao.get(accountId, "pet", "mochi"))
        val pet = decodePet(accountId, JSONObject(record.payload))
        if (!pet.hatched) putRecord(accountId, "pet", "mochi", encodePet(pet.copy(
            name = MochiPetEngine.normalizePetName(name), hatched = true, petXp = 1, stage = PetStage.BEBE.key)).toString())
    }

    suspend fun care(accountId: String, action: String): String = careTransition(accountId, action).feedbackMessage

    suspend fun careTransition(accountId: String, action: String): MochiStateTransition = database.withTransaction {
        require(activeAccount() == accountId)
        require(action in setOf("feed_free", "bathe", "sleep", "study_school", "train_gym", "play_park", "hug"))
        val record = requireNotNull(dao.get(accountId, "pet", "mochi"))
        val pet = decodePet(accountId, JSONObject(record.payload))
        require(pet.hatched)
        val transition = MochiPetEngine.applyCareAction(pet, action)
        putRecord(accountId, "pet", "mochi", encodePet(transition.updatedPet).toString())
        transition
    }

    private suspend fun offlineState(accountId: String): OfflineWallet =
        OfflineWallet.read(dao.get(accountId, "local_wallet", "state")?.payload?.let(::JSONObject))

    internal suspend fun offlineWallet(accountId: String): LocalWallet {
        require(activeAccount() == accountId)
        return offlineState(accountId).display(accountId)
    }

    internal suspend fun buyOffline(accountId: String, item: String): Long {
        val latest = offlineWallet(accountId).transactions.firstOrNull()?.id
        return checkNotNull(buyOffline(accountId, item, latest))
    }

    /** A stale confirmation cannot debit a newer ledger, even after a lost receipt. */
    internal suspend fun buyOffline(accountId: String, item: String, expectedLatest: String?): Long? =
        database.withTransaction {
            require(activeAccount() == accountId)
            val wallet = offlineState(accountId)
            if (wallet.display(accountId).transactions.firstOrNull()?.id != expectedLatest) return@withTransaction null
            wallet.buy(item, java.util.UUID.randomUUID().toString())
            wallet.applyPerk(item)
            putRecord(accountId, "local_wallet", "state", wallet.encode())
            val receipt = wallet.display(accountId)
            reconcileWallet(accountId, receipt)
            receipt.balance
        }

    internal suspend fun careWithOfflineItem(accountId: String, action: String, itemId: String): MochiStateTransition =
        database.withTransaction {
            require(activeAccount() == accountId)
            val categories = mapOf("feed_item" to ShopCategory.COMIDA, "give_gift" to ShopCategory.REGALO,
                "play_toy" to ShopCategory.JUGUETE)
            val offer = requireNotNull(ShopCatalog.byId(itemId))
            require(categories[action] == offer.category)
            val wallet = offlineState(accountId)
            val inventoryItem = requireNotNull(wallet.display(accountId).inventory.firstOrNull { it.catalogId == itemId })
            val pet = requireNotNull(dashboard(accountId).second)
            require(pet.hatched)
            if (offer.consumable) {
                wallet.consume(itemId)
                putRecord(accountId, "local_wallet", "state", wallet.encode())
            }
            val transition = MochiPetEngine.applyCareAction(pet, action, inventoryItem)
            putRecord(accountId, "pet", "mochi", encodePet(transition.updatedPet).toString())
            transition
        }

    internal suspend fun useOfflineHint(accountId: String) = database.withTransaction {
        require(activeAccount() == accountId)
        val wallet = offlineState(accountId)
        if (!wallet.useHint()) return@withTransaction false
        putRecord(accountId, "local_wallet", "state", wallet.encode())
        true
    }

    /** The wallet cache is a projection of an authenticated server response, not a minting authority. */
    internal suspend fun wallet(accountId:String):LocalWallet = storedWallet(accountId) ?: LocalWallet()

    internal suspend fun storedWallet(accountId: String): LocalWallet? {
        require(activeAccount()==accountId)
        val raw=dao.get(accountId,"sync_meta","wallet")?.payload ?: return null
        val j=JSONObject(raw)
        val balance=j.getLong("balance").also { require(it in 0..10_000_000) }
        val stock=j.getJSONArray("stock")
        val inventory=(0 until stock.length()).map { i ->
            val item=stock.getJSONObject(i);val offer=requireNotNull(ShopCatalog.byId(item.getString("id")))
            val quantity=item.getLong("quantity").also { require(it in 0..999 && (offer.consumable || it<=1)) }
            InventoryItem(id=offer.catalogId,userId=accountId,catalogId=offer.catalogId,name=offer.name,
                category=offer.category.key,quantity=quantity)
        }.also { require(it.map { it.id }.distinct().size==it.size) }
        val ledger=j.getJSONArray("ledger")
        val transactions=(0 until ledger.length()).map { i ->
            val row=ledger.getJSONObject(i);val kind=row.getString("kind");require(kind in setOf("earn","spend"))
            val amount=row.getLong("amount").also { require(it in 1..2500) }
            val label=if(kind=="spend") "Compra: "+requireNotNull(ShopCatalog.byId(row.getString("item"))).name else "Recompensa verificada"
            CoinTransaction(id=row.getString("id"),userId=accountId,txType=kind,amount=amount,reason=label,
                referenceKey = if (kind == "spend") row.getString("item") else row.getString("id"),
                balanceAfter=row.getLong("balanceAfter").also { require(it in 0..10_000_000) },
                createdAt = row.optLong("createdAt", -1L).takeIf { it in 0L..253402300799999L }
                    ?.let { com.google.firebase.Timestamp(java.util.Date(it)) })
        }
        val consumed=j.optJSONArray("consumptions")?:JSONArray()
        val receipts=(0 until consumed.length()).map { i ->
            val row=consumed.getJSONObject(i);val operation=row.getString("id")
            require(operation.startsWith("consume:"))
            val op=operation.removePrefix("consume:")
            require(java.util.UUID.fromString(op).toString()==op)
            val item=requireNotNull(ShopCatalog.byId(row.getString("item")))
            require(item.consumable && item.category in setOf(ShopCategory.COMIDA,ShopCategory.REGALO))
            op to item.catalogId
        }.also { require(it.map { it.first }.distinct().size==it.size) }
        val perks=j.optJSONObject("perks");val academic=j.optJSONObject("academic")
        return LocalWallet(balance,inventory,transactions,receipts,perks?.optLong("hints")?:0,
            perks?.optLong("multipliers")?:0,perks?.optLong("protectors")?:0,
            academic?.optLong("xp")?:0,academic?.optLong("streak")?:0)
    }

    /** Replay immutable consumption receipts once, with pet update and local receipt in one Room transaction. */
    internal suspend fun reconcileWallet(accountId:String,wallet:LocalWallet):MochiStateTransition?=database.withTransaction {
        require(activeAccount()==accountId)
        val record=dao.get(accountId,"pet","mochi")?:return@withTransaction null
        val before=decodePet(accountId,JSONObject(record.payload))
        if(!before.hatched)return@withTransaction null
        val owned=wallet.inventory.filter { it.quantity>0 }.associateBy { it.catalogId }
        var pet=before.copy(
            equippedSkin=before.equippedSkin.takeIf { it=="skin_default"||owned[it]?.category=="skin" }?:"skin_default",
            equippedOutfit=before.equippedOutfit.takeIf { owned[it]?.category=="ropa" }.orEmpty(),
            equippedAccessory=before.equippedAccessory.takeIf { owned[it]?.category=="accesorio" }.orEmpty(),
            equippedDecor=before.equippedDecor.takeIf { owned[it]?.category=="decoracion" }.orEmpty(),
            houseExpanded="ampliacion_vivienda" in owned,
            unlockedAnimations=if("ventaja_animacion_mascota" in owned)listOf("saludo","baile_estelar") else listOf("saludo"))
        if(!before.houseExpanded && pet.houseExpanded)pet=pet.copy(happiness=100)
        if("baile_estelar" !in before.unlockedAnimations && "baile_estelar" in pet.unlockedAnimations)
            pet=pet.copy(happiness=(pet.happiness+15).coerceAtMost(100))
        var last:MochiStateTransition?=null
        wallet.consumptions.forEach { (receipt,id) ->
            if(dao.get(accountId,"pet_effect",receipt)==null) {
                val offer=requireNotNull(ShopCatalog.byId(id))
                val item=InventoryItem(id=id,userId=accountId,catalogId=id,name=offer.name,category=offer.category.key,quantity=1)
                val action=if(offer.category==ShopCategory.COMIDA)"feed_item" else "give_gift"
                val transition=MochiPetEngine.applyCareAction(pet,action,item)
                pet=transition.updatedPet;last=transition
                dao.insert(KianiRecord(accountId,"pet_effect",receipt,JSONObject().put("item",id).toString(),1))
            }
        }
        if(pet!=before)putRecord(accountId,"pet","mochi",encodePet(pet).toString())
        last
    }

    internal suspend fun equip(accountId:String,id:String,wallet:LocalWallet):String=database.withTransaction {
        require(activeAccount()==accountId)
        val offer=requireNotNull(ShopCatalog.byId(id));require(!offer.consumable)
        require(wallet.inventory.any { it.userId==accountId&&it.catalogId==id&&it.quantity>0&&it.category==offer.category.key })
        val record=requireNotNull(dao.get(accountId,"pet","mochi"))
        val pet=decodePet(accountId,JSONObject(record.payload));require(pet.hatched)
        val next=when(offer.category) {
            ShopCategory.SKIN -> pet.copy(equippedSkin=if(pet.equippedSkin==id)"skin_default" else id)
            ShopCategory.ROPA -> pet.copy(equippedOutfit=if(pet.equippedOutfit==id)"" else id)
            ShopCategory.ACCESORIO -> pet.copy(equippedAccessory=if(pet.equippedAccessory==id)"" else id)
            ShopCategory.DECORACION -> pet.copy(equippedDecor=if(pet.equippedDecor==id)"" else id)
            else -> error("Objeto no equipable")
        }
        putRecord(accountId,"pet","mochi",encodePet(next.copy(happiness=(next.happiness+5).coerceAtMost(100))).toString())
        if (next.equippedFor(offer.category) == id) "Equipaste ${offer.name}."
        else "Quitaste ${offer.name}. Sigue en tu colección."
    }

    internal suspend fun playOwnedToy(accountId:String,wallet:LocalWallet):MochiStateTransition=database.withTransaction {
        require(activeAccount()==accountId)
        val item=requireNotNull(wallet.inventory.firstOrNull { it.catalogId=="juguete_basico" && it.quantity>0 })
        val record=requireNotNull(dao.get(accountId,"pet","mochi"))
        val pet=decodePet(accountId,JSONObject(record.payload));require(pet.hatched)
        val transition=MochiPetEngine.applyCareAction(pet,"play_toy",item)
        putRecord(accountId,"pet","mochi",encodePet(transition.updatedPet).toString())
        transition
    }

    private suspend fun putRecord(accountId: String, category: String, id: String, payload: String) {
        val previous = education.get(accountId, category, id)
        if (previous == null) education.insert(KianiRecord(accountId, category, id, payload, 1))
        else education.update(previous, payload)
    }

    private fun strings(array: JSONArray?): List<String> =
        (0 until (array?.length() ?: 0)).map { requireNotNull(array).getString(it) }

    private fun encodePet(p: VirtualPet): JSONObject = JSONObject()
        .put("name", p.name).put("hatched", p.hatched).put("stage", p.stage).put("emotion", p.emotionalState)
        .put("food", p.food).put("happiness", p.happiness).put("energy", p.energy).put("hygiene", p.hygiene)
        .put("fitness", p.fitness).put("education", p.education).put("rest", p.rest).put("affection", p.affection)
        .put("intelligence", p.intelligence).put("strength", p.strength).put("creativity", p.creativity)
        .put("agility", p.agility).put("curiosity", p.curiosity).put("xp", p.petXp)
        .put("lastVisit", p.lastVisitEpochMs).put("dialogue", p.lastDialogue)
        .put("gifts",p.giftCount).put("skin",p.equippedSkin).put("outfit",p.equippedOutfit)
        .put("accessory",p.equippedAccessory).put("decor",p.equippedDecor).put("house",p.houseExpanded)
        .put("animations",JSONArray(p.unlockedAnimations)).put("memories",JSONArray(p.memories))

    private fun decodePet(accountId: String, j: JSONObject): VirtualPet = VirtualPet(
        id = "mochi", userId = accountId, name = j.getString("name"), hatched = j.getBoolean("hatched"),
        stage = j.getString("stage"), emotionalState = j.getString("emotion"), food = j.getLong("food"),
        happiness = j.getLong("happiness"), energy = j.getLong("energy"), hygiene = j.getLong("hygiene"),
        fitness = j.getLong("fitness"), education = j.getLong("education"), rest = j.getLong("rest"),
        affection = j.getLong("affection"), intelligence = j.getLong("intelligence"), strength = j.getLong("strength"),
        creativity = j.getLong("creativity"), agility = j.getLong("agility"), curiosity = j.getLong("curiosity"),
        petXp = j.getLong("xp"), lastVisitEpochMs = j.getLong("lastVisit"), lastDialogue = j.getString("dialogue"),
        giftCount=j.optLong("gifts"),equippedSkin=j.optString("skin","skin_default"),equippedOutfit=j.optString("outfit"),
        equippedAccessory=j.optString("accessory"),equippedDecor=j.optString("decor"),houseExpanded=j.optBoolean("house"),
        unlockedAnimations=if(j.has("animations")) strings(j.optJSONArray("animations")) else listOf("saludo"),
        memories=strings(j.optJSONArray("memories"))
    )

    suspend fun saveDiagnostic(accountId: String, analysis: String) = database.withTransaction {
        require(activeAccount() == accountId)
        require(analysis.isNotBlank())
        val profile = requireNotNull(dao.get(accountId, "profile", "student"))
        val previous = education.get(accountId, "diagnostic", "analysis")
        if (previous == null) education.insert(KianiRecord(accountId, "diagnostic", "analysis", analysis, 1))
        else education.update(previous, analysis)
        val updated = JSONObject(profile.payload).put("testCompleted", true).toString()
        check(dao.update(accountId, "profile", "student", updated, profile.revision) == 1)
    }
}
