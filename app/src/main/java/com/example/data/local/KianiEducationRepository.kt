package com.example.data.local

import androidx.room.withTransaction
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import org.json.JSONArray
import com.example.data.model.*
import com.example.domain.pet.MochiPetEngine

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
        require(nickname.trim().length in 1..80 && goal in 1..20 && passing in 1.0..5.0)
        EducationLevels.requireValid(level)
        val profile = requireNotNull(dao.get(accountId, "profile", "student"))
        val json = JSONObject(profile.payload).put("nickname", nickname.trim()).put("educationLevel", level)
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

    suspend fun care(accountId: String, action: String): String = database.withTransaction {
        require(activeAccount() == accountId)
        require(action in setOf("feed_free", "bathe", "sleep", "study_school", "train_gym", "play_park", "hug"))
        val record = requireNotNull(dao.get(accountId, "pet", "mochi"))
        val pet = decodePet(accountId, JSONObject(record.payload))
        require(pet.hatched)
        val transition = MochiPetEngine.applyCareAction(pet, action)
        putRecord(accountId, "pet", "mochi", encodePet(transition.updatedPet).toString())
        transition.feedbackMessage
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
