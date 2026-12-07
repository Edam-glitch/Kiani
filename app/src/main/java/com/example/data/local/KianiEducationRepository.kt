package com.example.data.local

import androidx.room.withTransaction
import kotlinx.coroutines.flow.map
import org.json.JSONObject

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
