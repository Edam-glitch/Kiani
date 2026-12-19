package com.example.data.repository

import com.example.data.model.GeneratedLesson
import java.security.MessageDigest

/**
 * One prepared lesson per repository instance. No durable personal data, no
 * exam cache and no reuse after the student opens the first activity.
 */
internal class PreparedLessonCache(
    private val now: () -> Long = { android.os.SystemClock.elapsedRealtime() },
    private val ttlMs: Long = 15 * 60 * 1000L
) {
    private data class Entry(val key: String, val lesson: GeneratedLesson, val savedAt: Long)
    private var entry: Entry? = null

    @Synchronized
    fun get(key: String): GeneratedLesson? {
        val value = entry ?: return null
        val elapsed = now() - value.savedAt
        if (elapsed !in 0 until ttlMs || value.key != key) {
            entry = null
            return null
        }
        return value.lesson
    }

    @Synchronized
    fun put(key: String, lesson: GeneratedLesson) {
        // Cap the retained content; never hold multiple generated lessons.
        val characters = lesson.microIntroBody.length + lesson.colombianExample.length +
            lesson.activities.sumOf { activity ->
                activity.prompt.length + activity.contextCard.length + activity.correctAnswer.length +
                    activity.hint.length + activity.explanation.length + activity.alternativeExample.length +
                    activity.options.sumOf { it.length } + activity.matchPairs.sumOf { it.left.length + it.right.length }
            }
        if (lesson.activities.size <= 12 && characters <= 32_000) entry = Entry(key, lesson, now())
        else entry = null
    }

    @Synchronized
    fun clear() { entry = null }

    companion object {
        fun key(vararg parts: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            for (part in parts) {
                val bytes = part.toByteArray(Charsets.UTF_8)
                digest.update(bytes.size.toString().toByteArray(Charsets.UTF_8))
                digest.update(0.toByte())
                digest.update(bytes)
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
