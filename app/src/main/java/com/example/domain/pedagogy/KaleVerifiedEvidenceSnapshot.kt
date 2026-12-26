package com.example.domain.pedagogy

internal data class KaleVerifiedEvidenceSnapshot(
    val userId: String,
    val topicId: String,
    val correct: Long,
    val total: Long,
    val strategyKey: String = "",
    val methodKey: String = ""
) {
    val recordedMethod: KaleMethod?
        get() = KaleMethod.entries.firstOrNull { it.key == methodKey && it.strategy.key == strategyKey }


    fun guidanceFor(ownerId: String, course: PracticeCourse): String? {
        if (!validFor(ownerId) || topicId != "verified_${course.id}") return null
        if (methodKey.isNotBlank()) {
            val method = recordedMethod ?: return null
            return MochiAssessment.summarize(correct.toInt(), total.toInt(), method).guidanceFor(course)
        }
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

    data class CourseProgress(
        val latest: KaleVerifiedEvidenceSnapshot,
        val attempts: Int,
        val previous: KaleVerifiedEvidenceSnapshot? = null
    )

    data class Review(val course: PracticeCourse, val correct: Long, val total: Long, val guidance: String? = null)

    data class HomePractice(val recent: KaleVerifiedEvidenceSnapshot, val additionalReview: Review?,
                            val previous: KaleVerifiedEvidenceSnapshot?)

    companion object {
        fun homePractice(ownerId: String, attempts: Sequence<KaleVerifiedEvidenceSnapshot>): HomePractice? {
            val courses = PracticeCourse.entries.associateBy { it.id }
            val results = progress(ownerId, attempts, courses.keys)
            val recent = results.entries.firstOrNull() ?: return null
            val review = selectReview(ownerId, courses, results)
            return HomePractice(recent.value.latest, review?.takeUnless { it.course.id == recent.key }, recent.value.previous)
        }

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
                    else prior.copy(attempts = prior.attempts + 1, previous = prior.previous ?: attempt)
            }
            return courses
        }

        /** Lowest latest accuracy first. Linked map order breaks ties by recency. */
        fun nextReview(ownerId: String, attempts: List<KaleVerifiedEvidenceSnapshot>): Review? {
            val courses = PracticeCourse.entries.associateBy { it.id }
            return selectReview(ownerId, courses, progress(ownerId, attempts.asSequence(), courses.keys))
        }

        private fun selectReview(
            ownerId: String,
            courses: Map<String, PracticeCourse>,
            results: Map<String, CourseProgress>
        ): Review? {
            val weakest = results.entries
                .filter { it.value.latest.run { correct < total } }
                .minByOrNull { it.value.latest.run { correct.toDouble() / total } }
            return weakest?.let { (id, result) ->
                val course = courses.getValue(id)
                Review(course, result.latest.correct, result.latest.total,
                    result.latest.guidanceFor(ownerId, course))
            }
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
