package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.LearningApproach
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
        val sanitized = answers
            .filter { it.stepIndex in 0..11 }
            .distinctBy { it.stepIndex }
            .sortedBy { it.stepIndex }
            .take(12)
        if (sanitized.isEmpty()) {
            clearDiagnosticCheckpoint()
            return
        }

        val arr = JSONArray()
        sanitized.forEach { record ->
            arr.put(
                JSONObject().apply {
                    put("stepIndex", record.stepIndex)
                    put("categoryLabel", record.categoryLabel.take(60))
                    put("questionText", record.questionText.take(420))
                    put("selectedOptionText", record.selectedOptionText.take(220))
                    put("approachTag", LearningApproach.fromKey(record.approachTag).key)
                    put("solvedCorrectly", record.solvedCorrectly)
                }
            )
        }
        val payload = JSONObject().apply {
            put("userId", userId)
            put("latestInsight", latestInsight.take(240))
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
            val answers = (0 until arr.length()).mapNotNull { i ->
                val item = arr.optJSONObject(i) ?: return@mapNotNull null
                val step = item.optInt("stepIndex", -1)
                if (step !in 0..11) return@mapNotNull null
                DiagnosticAnswerRecord(
                    stepIndex = step,
                    categoryLabel = item.optString("categoryLabel", "Reto adaptativo").take(60),
                    questionText = item.optString("questionText", "").take(420),
                    selectedOptionText = item.optString("selectedOptionText", "").take(220),
                    approachTag = LearningApproach.fromKey(item.optString("approachTag")).key,
                    solvedCorrectly = item.optBoolean("solvedCorrectly", true)
                )
            }
                .distinctBy { it.stepIndex }
                .sortedBy { it.stepIndex }
                .take(12)

            if (answers.isEmpty()) return null
            DiagnosticRecoverySnapshot(
                userId = userId,
                answers = answers,
                latestInsight = obj.optString("latestInsight", "").take(240)
            )
        }.getOrNull()
    }

    suspend fun clearDiagnosticCheckpoint() {
        context.sessionRecoveryDataStore.edit { prefs ->
            prefs.remove(keyDiagnosticJson)
        }
    }
}
