package com.example.data.local

import androidx.room.withTransaction
import java.util.UUID
import org.json.JSONObject
import com.example.data.model.EducationLevels
import com.example.data.security.RegistrationPolicy

class KianiRegistration(private val database: KianiDatabase) {
    suspend fun begin(nickname: String, educationLevel: String): String {
        val name = requireNotNull(RegistrationPolicy.nickname(nickname))
        val level = EducationLevels.requireValid(educationLevel.trim())
        return database.withTransaction {
            val dao = database.records()
            val existing = dao.get("installation", "identity", "active")
            if (existing != null) return@withTransaction existing.payload
            val id = UUID.randomUUID().toString()
            val profile = JSONObject().put("nickname", name).put("educationLevel", level)
                .put("onboardingCompleted", true).put("testCompleted", false)
            dao.insert(KianiRecord(id, "profile", "student", profile.toString(), 1))
            dao.insert(KianiRecord("installation", "identity", "active", id, 1))
            id
        }
    }
}
