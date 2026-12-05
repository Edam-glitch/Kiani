package com.example.domain.pedagogy

import com.example.data.model.EducationLevels

internal const val INDEPENDENT_LEVEL = "autodidacta"
private const val DAY_MS = 86_400_000L

internal data class LocalPractice(
    val session: String,
    val correct: Int,
    val total: Int,
    val best: Int,
    val nextReviewAt: Long,
    val strategy: PedagogicalStrategy
) {
    val mastered: Boolean get() = best == total
}

internal data class LocalStudentProfile(
    val level: String = INDEPENDENT_LEVEL,
    val progress: Map<String, LocalPractice> = emptyMap()
) {
    fun withLevel(value: String) = copy(level = EducationLevels.requireValid(value))

    fun finish(lessonId: String, session: String, correct: Int, total: Int, now: Long, strategy: PedagogicalStrategy): LocalStudentProfile {
        require(lessonId.matches(Regex("[a-z-]{1,40}")) && session.length in 1..80)
        require(total in 1..5 && correct in 0..total)
        val previous = progress[lessonId]
        if (previous?.session == session) return this
        val best = maxOf(correct, previous?.takeIf { it.total == total }?.best ?: 0)
        val days = if (correct == total) 3 else 1
        return copy(progress = progress + (lessonId to LocalPractice(session, correct, total, best, now + DAY_MS * days, strategy)))
    }

    fun recommendations(ids: List<String>, now: Long): List<String> = ids.sortedBy { id ->
        val practice = progress[id]
        when {
            practice == null -> 1
            practice.nextReviewAt <= now -> 0
            !practice.mastered -> 2
            else -> 3
        }
    }

    val achievements: List<String> get() = buildList {
        if (progress.isNotEmpty()) add("Primera práctica")
        if (progress.values.any { it.mastered }) add("Primer dominio")
        if (progress.size >= 3) add("Explorador de materias")
    }
}
