package com.example.domain.pedagogy

internal data class KaleVerifiedEvidenceSnapshot(
    val userId: String,
    val topicId: String,
    val correct: Long,
    val total: Long,
    val strategyKey: String = ""
) {
    fun guidanceFor(ownerId: String, course: PracticeCourse): String? {
        if (!validFor(ownerId) || topicId != "verified_${course.id}") return null
        // Several methods share a stored strategy. Only show advice when they agree.
        return KaleMethod.entries.filter { it.strategy.key == strategyKey }
            .map { MochiAssessment.summarize(correct.toInt(), total.toInt(), it).guidanceFor(course) }
            .distinct().singleOrNull()
    }

    fun validFor(ownerId: String): Boolean =
        ownerId.isNotBlank() && userId == ownerId && total in 1L..20L && correct in 0L..total

    fun isAcademicFor(ownerId: String): Boolean =
        ownerId.isNotBlank() && userId == ownerId && !topicId.startsWith("verified_")

    private fun courseIdFor(ownerId: String, courseIds: Set<String>): String? {
        if (!validFor(ownerId) || !topicId.startsWith("verified_")) return null
        return topicId.removePrefix("verified_").takeIf { it in courseIds }
    }

    data class CourseProgress(val latest: KaleVerifiedEvidenceSnapshot, val attempts: Int)

    companion object {
        /** Keep the first (newest) result per course, in recency order. */
        fun progress(
            ownerId: String,
            attempts: Sequence<KaleVerifiedEvidenceSnapshot>,
            courseIds: Set<String>
        ): Map<String, CourseProgress> {
            val courses = linkedMapOf<String, CourseProgress>()
            for (attempt in attempts) {
                val id = attempt.courseIdFor(ownerId, courseIds) ?: continue
                val prior = courses[id]
                courses[id] = if (prior == null) CourseProgress(attempt, 1)
                    else prior.copy(attempts = prior.attempts + 1)
            }
            return courses
        }

        /** Room supplies immutable attempts newest first. Never infer a course from display text. */
        fun latest(
            ownerId: String,
            attempts: Sequence<KaleVerifiedEvidenceSnapshot>,
            courseIds: Set<String>
        ): KaleVerifiedEvidenceSnapshot? = attempts.firstOrNull {
            it.courseIdFor(ownerId, courseIds) != null
        }
    }
}
