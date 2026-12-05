package com.example.data.preferences

import android.content.Context
import com.example.data.model.EducationLevels
import com.example.domain.pedagogy.INDEPENDENT_LEVEL
import com.example.domain.pedagogy.LocalPractice
import com.example.domain.pedagogy.LocalStudentProfile
import com.example.domain.pedagogy.PedagogicalStrategy
import java.security.MessageDigest
import org.json.JSONObject

/** This preference file is excluded by the app's backup allowlist. */
internal class LocalEducationStore(context: Context, accountId: String) {
    private val prefs = context.getSharedPreferences("kiani_local_education", Context.MODE_PRIVATE)
    private val key = MessageDigest.getInstance("SHA-256").digest(accountId.toByteArray()).joinToString("") { "%02x".format(it) }

    fun exists(): Boolean = prefs.contains(key)

    fun initialize(): LocalStudentProfile? = if (exists()) load() else update { it }

    fun load(): LocalStudentProfile {
        val encoded = prefs.getString(key, null) ?: return LocalStudentProfile()
        return runCatching {
            val data = JSONObject(encoded)
            val level = data.optString("level", INDEPENDENT_LEVEL).takeIf { it in EducationLevels.labels } ?: INDEPENDENT_LEVEL
            val practices = data.getJSONObject("progress")
            val progress = buildMap {
                for (id in practices.keys()) {
                    val item = practices.optJSONObject(id) ?: continue
                    val total = item.optInt("total")
                    val correct = item.optInt("correct", -1)
                    val best = item.optInt("best", -1)
                    val session = item.optString("session")
                    if (total !in 1..5 || correct !in 0..total || best !in correct..total || session.isBlank()) continue
                    put(id, LocalPractice(session, correct, total, best, item.getLong("nextReviewAt"),
                        PedagogicalStrategy.fromKey(item.optString("strategy"))))
                }
            }
            LocalStudentProfile(level, progress)
        }.getOrDefault(LocalStudentProfile())
    }

    fun update(change: (LocalStudentProfile) -> LocalStudentProfile): LocalStudentProfile? = synchronized(lock) {
        val next = change(load())
        val progress = JSONObject()
        next.progress.forEach { (id, item) ->
            progress.put(id, JSONObject().put("session", item.session).put("correct", item.correct)
                .put("total", item.total).put("best", item.best).put("nextReviewAt", item.nextReviewAt)
                .put("strategy", item.strategy.key))
        }
        val saved = prefs.edit().putString(key, JSONObject().put("level", next.level).put("progress", progress).toString()).commit()
        next.takeIf { saved }
    }

    private companion object { val lock = Any() }
}
