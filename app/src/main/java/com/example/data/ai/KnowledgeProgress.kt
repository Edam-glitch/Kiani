package com.example.data.ai

/** Objective practice history only; a correct answer is evidence, not proof of mastery. */
internal data class KnowledgeProgress(
    val concepts: Map<String, Evidence> = emptyMap()
) {
    data class Evidence(
        val attempts: Int, val correct: Int, val lastCorrect: Boolean,
        val stage: Int = 0, val dueDay: Long = 0, val lastVariant: Int = -1,
        val successfulVariants: Set<Int> = emptySet(),
        val teachingTrials: Map<TeachingComparison.Method, TeachingComparison.Trial> = emptyMap()
    ) {
        init {
            require(attempts in 1..10000 && correct in 0..attempts)
            require(if (lastCorrect) correct > 0 else correct < attempts)
            require(stage in 0..4 && dueDay in 0..MAX_DAY && lastVariant in -1..2)
            require(successfulVariants.all { it in 0..2 } && successfulVariants.size <= correct)
            require(teachingTrials.all { (method, trial) -> method == trial.method })
            require(teachingTrials.values.count { it.delayedCorrect == null } <= 1)
        }
    }

    data class Challenge(val variant: Int, val exercise: KnowledgePractice.Exercise) {
        val difficulty: String get() = when (variant) { 0 -> "Fundamentos"; 1 -> "Aplicación"; else -> "Transferencia" }
    }

    fun challenge(id: String): Challenge? {
        val base = KnowledgePractice.exercise(id) ?: return null
        val previous = concepts[id] ?: return Challenge(0, base)
        val variants = available(id)
        val preferred = if (previous.lastCorrect) {
            (previous.lastVariant + 1).coerceIn(0, variants.lastIndex)
        } else (previous.lastVariant - 1).coerceAtLeast(0)
        val index = if (preferred == previous.lastVariant && variants.size > 1) {
            if (previous.lastCorrect && preferred == variants.lastIndex) 0
            else if (!previous.lastCorrect && preferred == 0) 1 else preferred
        } else preferred
        return Challenge(index, variants[index])
    }

    fun record(id: String, choice: Int, variant: Int = 0, day: Long = today(), assisted: Boolean = false, method: TeachingComparison.Method? = null): KnowledgeProgress {
        val exercise = available(id).getOrNull(variant) ?: return this
        if (choice !in exercise.options.indices || day !in 0..MAX_DAY - 30) return this
        val previous = concepts[id]
        val right = exercise.isCorrect(choice)
        val attempts = (previous?.attempts ?: 0).coerceAtMost(9999)
        val correct = (previous?.correct ?: 0).coerceAtMost(attempts)
        val successes = (previous?.successfulVariants.orEmpty() + if (right && !assisted) setOf(variant) else emptySet())
        // Immediate retries can improve practice evidence but cannot accelerate spaced intervals.
        val spaced = previous == null || previous.dueDay == 0L || day >= previous.dueDay
        val stage = when {
            !right -> 0
            assisted -> previous?.stage ?: 0
            spaced -> ((previous?.stage ?: 0) + 1).coerceAtMost(4)
            else -> previous?.stage ?: 1
        }
        val due = when {
            !right -> day
            assisted -> minOf(previous?.dueDay?.takeIf { it > 0 } ?: day + 1, day + 1)
            !spaced -> previous!!.dueDay
            else -> day + INTERVALS[stage]
        }
        return copy(concepts = concepts + (id to Evidence(attempts + 1,
            correct + if (right) 1 else 0, right, stage, due, variant, successes,
            TeachingComparison.update(previous?.teachingTrials.orEmpty(), method, assisted, right, variant, day))))
    }

    fun needsReview(id: String, day: Long = today()): Boolean =
        concepts[id]?.let { !it.lastCorrect || it.dueDay == 0L || it.dueDay <= day } == true

    fun plan(route: KnowledgePractice.Route, day: Long = today()): List<String> {
        val review = route.steps.filter { needsReview(it, day) }
        val unseen = route.steps.filter { it !in concepts }
        return (review + unseen).distinct().ifEmpty { route.steps.distinct() }
    }

    fun recommendedRoute(day: Long = today()): KnowledgePractice.Route? =
        KnowledgePractice.routes.firstOrNull { r -> r.steps.any { needsReview(it, day) } }
            ?: KnowledgePractice.routes.firstOrNull { r -> r.steps.any { it !in concepts } }

    companion object {
        private const val MAX_DAY = 1000000L
        private val INTERVALS = longArrayOf(0, 1, 3, 7, 14)
        fun today(): Long = System.currentTimeMillis() / 86400000L
        fun available(id: String): List<KnowledgePractice.Exercise> = listOfNotNull(
            KnowledgePractice.exercise(id), KnowledgeVariants.applied[id], KnowledgeVariants.transfer[id])
    }
}
