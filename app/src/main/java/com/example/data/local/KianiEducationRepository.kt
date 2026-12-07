package com.example.data.local

import androidx.room.withTransaction
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import org.json.JSONArray
import com.example.data.model.*
import com.example.domain.pet.MochiPetEngine
import com.example.domain.pet.MochiStateTransition
import com.example.data.repository.AssessmentOutcome
import com.example.data.security.RegistrationPolicy
import com.example.ui.components.OfflineLearningLibrary
import java.text.Normalizer
import java.util.Locale

data class KianiEducationProfile(val accountId: String, val nickname: String, val educationLevel: String, val testCompleted: Boolean)

class KianiEducationRepository(private val database: KianiDatabase) {
    private val dao = database.records()
    suspend fun activeAccount(): String? = dao.get("installation", "identity", "active")?.payload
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
        val analysis = dao.get(accountId, "diagnostic", "analysis")?.payload?.let(::JSONObject)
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

    // Local results are practice only; no server-issued reward or official evaluation is minted.
    suspend fun learning(accountId: String): Pair<List<LearningTopic>, List<EvaluationRecord>> = database.withTransaction {
        require(activeAccount() == accountId)
        val records = dao.snapshot(accountId)
        val topics = records.filter { it.category == "local_topic" }.mapNotNull { record ->
            val card = OfflineLearningLibrary.cards.firstOrNull { it.id == record.recordId } ?: return@mapNotNull null
            val j = JSONObject(record.payload)
            if (!j.optBoolean("enabled", true)) return@mapNotNull null
            val attempts = j.optLong("attempts")
            LearningTopic(id = card.id, userId = accountId, title = card.title, subject = card.area,
                summary = card.summary, totalLessons = 1, lessonTitles = listOf(card.title),
                completedLessons = if (attempts > 0) 1 else 0,
                attemptsCount = attempts, bestGrade = j.optDouble("best", 0.0),
                averageGrade = if (attempts > 0) j.optDouble("sum", 0.0) / attempts else 0.0,
                masteryStatus = j.optString("mastery", MasteryStatus.NO_ESTUDIADO.key),
                reviewIntervalDays = 1, nextReviewEpochMs = j.optLong("review"))
        }
        val evaluations = records.filter { it.category == "local_practice" }.mapNotNull { record ->
            val j = JSONObject(record.payload)
            val card = OfflineLearningLibrary.cards.firstOrNull { it.id == j.getString("topic") } ?: return@mapNotNull null
            EvaluationRecord(id = record.recordId, userId = accountId, topicId = card.id,
                topicTitle = card.title, subject = card.area, evaluationType = j.getString("type"),
                grade = j.getDouble("grade"), passed = j.getBoolean("passed"),
                correctCount = j.getLong("correct"), totalCount = j.getLong("total"),
                aiFeedback = "Práctica local de contenido revisado; sin recompensa verificada.")
        }
        topics to evaluations
    }

    suspend fun addTopics(accountId: String, input: String): Int = database.withTransaction {
        require(activeAccount() == accountId)
        val queries = input.split(',', ';', '\n').map(::normalized).filter { it.isNotBlank() }.toSet()
        val cards = OfflineLearningLibrary.cards.filter { normalized(it.title) in queries || normalized(it.area) in queries }
        cards.forEach { card ->
            val j = dao.get(accountId, "local_topic", card.id)?.payload?.let(::JSONObject) ?: JSONObject()
            putRecord(accountId, "local_topic", card.id, j.put("enabled", true).toString())
        }
        cards.size
    }

    suspend fun hideTopic(accountId: String, topicId: String) = database.withTransaction {
        require(activeAccount() == accountId)
        val record = requireNotNull(dao.get(accountId, "local_topic", topicId))
        putRecord(accountId, "local_topic", topicId, JSONObject(record.payload).put("enabled", false).toString())
    }

    suspend fun recordPractice(accountId: String, attemptId: String, topicId: String, type: EvaluationType,
                               correct: Int, total: Int): AssessmentOutcome = database.withTransaction {
        require(activeAccount() == accountId)
        val lesson = requireNotNull(OfflineLearningLibrary.open(topicId))
        require(total == lesson.questions.size && correct in 0..total)
        val profile = dashboard(accountId).first
        val topic = requireNotNull(dao.get(accountId, "local_topic", topicId))
        val grade = correct * 5.0 / total
        val old = dao.get(accountId, "local_practice", attemptId)
        val passed = old?.let { JSONObject(it.payload).getBoolean("passed") } ?: (grade >= profile.passingGrade)
        val mastery = if (passed) MasteryStatus.COMPRENDIDO else MasteryStatus.NECESITA_REPASO
        if (old == null) {
            val result = JSONObject().put("topic", topicId).put("type", type.key)
                .put("grade", grade).put("passed", passed).put("correct", correct).put("total", total)
            dao.insert(KianiRecord(accountId, "local_practice", attemptId, result.toString(), 1))
            val j = JSONObject(topic.payload)
            putRecord(accountId, "local_topic", topicId, j.put("attempts", j.optLong("attempts") + 1)
                .put("best", maxOf(j.optDouble("best", 0.0), grade)).put("sum", j.optDouble("sum", 0.0) + grade)
                .put("mastery", mastery.key).put("review", System.currentTimeMillis() + 86_400_000L).toString())
        } else {
            val j = JSONObject(old.payload)
            require(j.getString("topic") == topicId && j.getString("type") == type.key &&
                j.getInt("correct") == correct && j.getInt("total") == total)
        }
        AssessmentOutcome(grade, passed, 0, 0, listOf("Práctica local. No concede Koins verificados."),
            mastery, 1, 0, null)
    }

    private fun normalized(value: String): String = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)

    suspend fun loadAnswers(accountId: String): List<DiagnosticAnswerRecord> {
        require(activeAccount() == accountId)
        val array = dao.get(accountId, "diagnostic", "checkpoint")?.payload?.let(::JSONArray) ?: return emptyList()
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
        val json = JSONObject(profile.payload).put("nickname", safeNickname).put("educationLevel", level)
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

    private suspend fun putRecord(accountId: String, category: String, id: String, payload: String) {
        val previous = dao.get(accountId, category, id)
        if (previous == null) dao.insert(KianiRecord(accountId, category, id, payload, 1))
        else check(dao.update(accountId, category, id, payload, previous.revision) == 1)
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

    private fun decodePet(accountId: String, j: JSONObject): VirtualPet = VirtualPet(
        id = "mochi", userId = accountId, name = j.getString("name"), hatched = j.getBoolean("hatched"),
        stage = j.getString("stage"), emotionalState = j.getString("emotion"), food = j.getLong("food"),
        happiness = j.getLong("happiness"), energy = j.getLong("energy"), hygiene = j.getLong("hygiene"),
        fitness = j.getLong("fitness"), education = j.getLong("education"), rest = j.getLong("rest"),
        affection = j.getLong("affection"), intelligence = j.getLong("intelligence"), strength = j.getLong("strength"),
        creativity = j.getLong("creativity"), agility = j.getLong("agility"), curiosity = j.getLong("curiosity"),
        petXp = j.getLong("xp"), lastVisitEpochMs = j.getLong("lastVisit"), lastDialogue = j.getString("dialogue")
    )

    suspend fun saveDiagnostic(accountId: String, analysis: String) = database.withTransaction {
        require(activeAccount() == accountId)
        require(analysis.isNotBlank())
        val profile = requireNotNull(dao.get(accountId, "profile", "student"))
        val previous = dao.get(accountId, "diagnostic", "analysis")
        if (previous == null) dao.insert(KianiRecord(accountId, "diagnostic", "analysis", analysis, 1))
        else check(dao.update(accountId, "diagnostic", "analysis", analysis, previous.revision) == 1)
        val updated = JSONObject(profile.payload).put("testCompleted", true).toString()
        check(dao.update(accountId, "profile", "student", updated, profile.revision) == 1)
    }
}
