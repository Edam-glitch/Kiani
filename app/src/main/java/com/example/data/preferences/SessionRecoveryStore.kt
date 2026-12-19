package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.LearningApproach
import com.example.data.sync.PortableRecoveryKey
import com.example.data.sync.PortableBackup
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

private val Context.sessionRecoveryDataStore by preferencesDataStore(name = "kiani_session_recovery")

data class DiagnosticRecoverySnapshot(
    val userId: String,
    val answers: List<DiagnosticAnswerRecord>,
    val latestInsight: String
)

internal enum class DiagnosticRestoreResult { RESTORED, UNCHANGED, CONFLICT, WRONG_ACCOUNT, INVALID }

/**
 * Account- and grade-bound in-progress diagnostics. This is a cache used only after
 * Google authorization; it is never a local account or an authentication credential.
 * Android backup includes this private DataStore only on compatible encrypted transport.
 */
class SessionRecoveryStore(context: Context) {
    private val context = context.applicationContext
    private val legacyKey = stringPreferencesKey("active_diagnostic_snapshot_v1")
    private val format = "KIANI-CONNECTED-DIAGNOSTIC-1"

    private fun key(userId: String, grade: String): androidx.datastore.preferences.core.Preferences.Key<String> {
        require(userId.isNotBlank() && userId.length <= 128 && !userId.any { it.isISOControl() })
        require(grade.length <= 64 && !grade.any { it.isISOControl() })
        val encoded = MessageDigest.getInstance("SHA-256").digest(
            (userId.length.toString() + ":" + userId + ":" + grade).toByteArray(Charsets.UTF_8)
        ).joinToString("") { "%02x".format(it.toInt() and 255) }
        return stringPreferencesKey("diagnostic_v2_" + encoded)
    }

    private fun encode(userId: String, grade: String, answers: List<DiagnosticAnswerRecord>, latestInsight: String): String {
        val arr = JSONArray()
        answers.filter { it.stepIndex in 0..11 }.distinctBy { it.stepIndex }
            .sortedBy { it.stepIndex }.take(12).forEach { record ->
                arr.put(JSONObject().apply {
                    put("stepIndex", record.stepIndex)
                    put("categoryLabel", record.categoryLabel.take(60))
                    put("questionText", record.questionText.take(420))
                    put("selectedOptionText", record.selectedOptionText.take(220))
                    put("approachTag", LearningApproach.fromKey(record.approachTag).key)
                    put("solvedCorrectly", record.solvedCorrectly)
                })
            }
        return JSONObject().apply {
            put("format", format)
            put("userId", userId)
            put("grade", grade)
            put("latestInsight", latestInsight.take(240))
            put("answers", arr)
        }.toString()
    }

    private fun decode(raw: String, userId: String, grade: String, legacy: Boolean = false): DiagnosticRecoverySnapshot? {
        return runCatching {
            require(raw.length <= 64_000)
            val obj = JSONObject(raw)
            require(obj.getString("userId") == userId)
            if (!legacy) require(obj.getString("format") == format && obj.getString("grade") == grade)
            val arr = obj.getJSONArray("answers")
            require(arr.length() in 1..12)
            val answers = (0 until arr.length()).map { i ->
                val item = arr.getJSONObject(i)
                val step = item.getInt("stepIndex")
                require(step in 0..11)
                DiagnosticAnswerRecord(
                    stepIndex = step,
                    categoryLabel = item.getString("categoryLabel").take(60),
                    questionText = item.getString("questionText").take(420),
                    selectedOptionText = item.getString("selectedOptionText").take(220),
                    approachTag = LearningApproach.fromKey(item.getString("approachTag")).key,
                    solvedCorrectly = item.getBoolean("solvedCorrectly")
                )
            }.sortedBy { it.stepIndex }
            require(answers.map { it.stepIndex }.distinct().size == answers.size)
            DiagnosticRecoverySnapshot(userId, answers, obj.optString("latestInsight").take(240))
        }.getOrNull()
    }

    suspend fun saveDiagnosticCheckpoint(userId: String, answers: List<DiagnosticAnswerRecord>, latestInsight: String, grade: String = "") {
        val scoped = key(userId, grade)
        val payload = encode(userId, grade, answers, latestInsight)
        context.sessionRecoveryDataStore.edit { prefs ->
            if (JSONObject(payload).getJSONArray("answers").length() == 0) prefs.remove(scoped)
            else prefs[scoped] = payload
            // Never clear another student's old checkpoint.
            if (prefs[legacyKey]?.let { decode(it, userId, grade, legacy = true) } != null) prefs.remove(legacyKey)
        }
    }

    suspend fun loadDiagnosticCheckpoint(userId: String, grade: String = ""): DiagnosticRecoverySnapshot? {
        val scoped = key(userId, grade)
        val before = context.sessionRecoveryDataStore.data.first()
        before[scoped]?.let { return decode(it, userId, grade) ?: throw java.io.IOException("Diagnostic checkpoint is invalid") }
        // A pre-v2 checkpoint belongs to exactly one UID; move it once into that
        // account's current grade, without overwriting an existing scoped draft.
        if (before[legacyKey]?.let { decode(it, userId, grade, legacy = true) } == null) return null
        val after = context.sessionRecoveryDataStore.edit { prefs ->
            if (prefs[scoped] == null) {
                prefs[legacyKey]?.let { decode(it, userId, grade, legacy = true) }?.let { old ->
                    prefs[scoped] = encode(userId, grade, old.answers, old.latestInsight)
                    prefs.remove(legacyKey)
                }
            }
        }
        return after[scoped]?.let { decode(it, userId, grade) }
    }

    suspend fun clearDiagnosticCheckpoint(userId: String, grade: String = "") {
        val scoped = key(userId, grade)
        context.sessionRecoveryDataStore.edit { prefs ->
            prefs.remove(scoped)
            if (prefs[legacyKey]?.let { decode(it, userId, grade, legacy = true) } != null) prefs.remove(legacyKey)
        }
    }

    private suspend fun exportPayload(userId: String, grade: String): String? =
        loadDiagnosticCheckpoint(userId, grade)?.let { encode(userId, grade, it.answers, it.latestInsight) }

    internal suspend fun exportKey(userId: String, grade: String): String? =
        exportPayload(userId, grade)?.let(PortableRecoveryKey::seal)

    internal suspend fun exportFile(userId: String, grade: String, key: String): ByteArray? =
        exportPayload(userId, grade)?.let { PortableBackup.seal(key, it) }

    internal suspend fun restoreKey(userId: String, grade: String, value: String): DiagnosticRestoreResult {
        val raw = runCatching { PortableRecoveryKey.open(value) }.getOrNull()
            ?: return DiagnosticRestoreResult.INVALID
        return restorePayload(userId, grade, raw)
    }

    internal suspend fun restoreFile(userId: String, grade: String, key: String, bytes: ByteArray): DiagnosticRestoreResult {
        val raw = runCatching { PortableBackup.open(key, bytes) }.getOrNull()
            ?: return DiagnosticRestoreResult.INVALID
        return restorePayload(userId, grade, raw)
    }

    internal suspend fun restorePayload(userId: String, grade: String, raw: String): DiagnosticRestoreResult {
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return DiagnosticRestoreResult.INVALID
        if (obj.optString("format") != format) return DiagnosticRestoreResult.INVALID
        if (obj.optString("userId") != userId || obj.optString("grade") != grade) return DiagnosticRestoreResult.WRONG_ACCOUNT
        val incoming = decode(raw, userId, grade) ?: return DiagnosticRestoreResult.INVALID
        val scoped = key(userId, grade)
        var result = DiagnosticRestoreResult.CONFLICT
        context.sessionRecoveryDataStore.edit { prefs ->
            val currentRaw = prefs[scoped]
            val old = prefs[legacyKey]?.let { decode(it, userId, grade, legacy = true) }
            val current = currentRaw?.let { decode(it, userId, grade) } ?: old
            when {
                current == incoming -> result = DiagnosticRestoreResult.UNCHANGED
                currentRaw != null || old != null -> result = DiagnosticRestoreResult.CONFLICT
                else -> {
                    prefs[scoped] = encode(userId, grade, incoming.answers, incoming.latestInsight)
                    result = DiagnosticRestoreResult.RESTORED
                }
            }
        }
        return result
    }
}
