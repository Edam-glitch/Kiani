package com.example.data.ai

/** Objective practice history only; a correct answer is evidence, not proof of mastery. */
internal data class KnowledgeProgress(
    val concepts: Map<String, Evidence> = emptyMap()
) {
    data class Evidence(val attempts: Int, val correct: Int, val lastCorrect: Boolean) {
        init {
            require(attempts in 1..10000 && correct in 0..attempts)
            require(if (lastCorrect) correct > 0 else correct < attempts)
        }
    }

    fun record(id: String, choice: Int): KnowledgeProgress {
        val exercise = KnowledgePractice.exercise(id) ?: return this
        if (choice !in exercise.options.indices) return this
        val previous = concepts[id]
        val right = exercise.isCorrect(choice)
        val attempts = (previous?.attempts ?: 0).coerceAtMost(9999)
        val correct = (previous?.correct ?: 0).coerceAtMost(attempts)
        return copy(concepts = concepts + (id to Evidence(attempts + 1, correct + if (right) 1 else 0, right)))
    }

    fun needsReview(id: String) = concepts[id]?.lastCorrect == false

    /** Reinforce previous difficulties, then new concepts in curricular order. */
    fun plan(route: KnowledgePractice.Route): List<String> {
        val review = route.steps.filter(::needsReview)
        val unseen = route.steps.filter { it !in concepts }
        return (review + unseen).ifEmpty { route.steps }
    }

    fun recommendedRoute(): KnowledgePractice.Route? =
        KnowledgePractice.routes.firstOrNull { r -> r.steps.any(::needsReview) }
            ?: KnowledgePractice.routes.firstOrNull { r -> r.steps.any { it !in concepts } }
}
