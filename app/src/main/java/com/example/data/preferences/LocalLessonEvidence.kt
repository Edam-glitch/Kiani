package com.example.data.preferences

/** Formative results, never official grades. Older completed lessons may have no evidence. */
internal data class LocalLessonEvidence(
    val attempts: Int,
    val bestIndependent: Int,
    val lastCorrect: Int,
    val lastTotal: Int,
    val lastAssisted: Boolean,
    val lastDay: Int
) {
    fun valid(questionCount: Int): Boolean = questionCount in 2..5 &&
        attempts in 1..10000 && bestIndependent in 0..questionCount &&
        lastTotal in 1..questionCount && lastCorrect in 0..lastTotal &&
        lastDay in 0..100000

    fun needsReview(day: Int, questionCount: Int): Boolean = lastCorrect < lastTotal ||
        lastAssisted || bestIndependent < questionCount || day >= lastDay + 3

    companion object {
        /** Immediate corrective retries may follow displayed answers; they are formative, not independent missions. */
        fun qualifiesForIndependentMission(questionCount: Int, correct: Int, total: Int,
                                            assisted: Boolean, correctiveRetry: Boolean): Boolean =
            questionCount in 2..5 && total == questionCount && correct == total && !assisted && !correctiveRetry

        fun record(previous: LocalLessonEvidence?, questionCount: Int, correct: Int,
                   total: Int, assisted: Boolean, day: Int): LocalLessonEvidence {
            require(questionCount in 2..5 && total in 1..questionCount && correct in 0..total && day in 0..100000)
            // A targeted retry is useful, but cannot claim full independent mastery.
            val independent = if (!assisted && total == questionCount) correct else 0
            return LocalLessonEvidence(
                ((previous?.attempts ?: 0) + 1).coerceAtMost(10000),
                maxOf(previous?.bestIndependent ?: 0,independent),
                correct,total,assisted,maxOf(previous?.lastDay ?: 0,day)
            )
        }
    }
}
