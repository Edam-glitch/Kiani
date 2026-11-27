package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DiagnosticAnswerRecord
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.sessionRecoveryDataStore by preferencesDataStore(name = "kiani_session_recovery")

data class DiagnosticRecoverySnapshot(
    val userId: String,
    val answers: List<DiagnosticAnswerRecord>,
    val latestInsight: String
)

/**
 * Persists lightweight in-progress session checkpoints locally via DataStore so
 * app process death or transient network drops never lose a student's active diagnostic progress.
 * Stores strictly non-PII academic answer metadata scoped by UID.
 */
class SessionRecoveryStore(private val context: Context) {

    private val keyDiagnosticJson = stringPreferencesKey("active_diagnostic_snapshot_v1")

    suspend fun saveDiagnosticCheckpoint(
        userId: String,
        answers: List<DiagnosticAnswerRecord>,
        latestInsight: String
    ) {
        if (userId.isBlank()) return
        val arr = JSONArray()
        answers.forEach { record ->
            arr.put(
                JSONObject().apply {
                    put("stepIndex", record.stepIndex)
                    put("categoryLabel", record.categoryLabel)
                    put("questionText", record.questionText)
                    put("selectedOptionText", record.selectedOptionText)
                    put("approachTag", record.approachTag)
                    put("solvedCorrectly", record.solvedCorrectly)
                }
            )
        }
        val payload = JSONObject().apply {
            put("userId", userId)
            put("latestInsight", latestInsight)
            put("answers", arr)
        }.toString()

        context.sessionRecoveryDataStore.edit { prefs ->
            prefs[keyDiagnosticJson] = payload
        }
    }

    suspend fun loadDiagnosticCheckpoint(userId: String): DiagnosticRecoverySnapshot? {
        if (userId.isBlank()) return null
        val raw = context.sessionRecoveryDataStore.data.first()[keyDiagnosticJson] ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            if (obj.optString("userId") != userId) return null
            val arr = obj.optJSONArray("answers") ?: JSONArray()
            val answers = (0 until arr.length()).map { i ->
                val item = arr.getJSONObject(i)
                DiagnosticAnswerRecord(
                    stepIndex = item.getInt("stepIndex"),
                    categoryLabel = item.optString("categoryLabel", ""),
                    questionText = item.optString("questionText", ""),
                    selectedOptionText = item.optString("selectedOptionText", ""),
                    approachTag = item.optString("approachTag", ""),
                    solvedCorrectly = item.optBoolean("solvedCorrectly", true)
                )
            }.distinctBy { it.stepIndex }.sortedBy { it.stepIndex }
            if (answers.isEmpty()) return null
            DiagnosticRecoverySnapshot(
                userId = userId,
                answers = answers,
                latestInsight = obj.optString("latestInsight", "")
            )
        }.getOrNull()
    }

    suspend fun clearDiagnosticCheckpoint() {
        context.sessionRecoveryDataStore.edit { prefs ->
            prefs.remove(keyDiagnosticJson)
        }
    }
}
