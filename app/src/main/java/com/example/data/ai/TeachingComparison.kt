package com.example.data.ai

/** Within-subject formative comparison, not a causal experiment or a fixed learning style. */
internal object TeachingComparison {
    enum class Method(val label: String) {
        THEORY_FIRST("Concepto primero"), EXAMPLE_FIRST("Ejemplo primero")
    }
    data class Trial(val method: Method, val day: Long, val variant: Int,
                     val immediateCorrect: Boolean, val delayedCorrect: Boolean? = null) {
        init { require(day in 0..1000000L && variant in 0..2) }
    }
    data class Summary(val observations: Int, val retained: Int, val immediate: Int) {
        val retentionRate: Double get() = if (observations == 0) 0.0 else retained.toDouble() / observations
    }
    fun summaries(subject: String, evidence: Map<String, KnowledgeProgress.Evidence>): Map<Method, Summary> {
        val ids = KianiKnowledgeBase.concepts.filter { it.subject == subject }.map { it.id }.toSet()
        val trials = evidence.filterKeys { it in ids }.values.flatMap { it.teachingTrials.values }
            .filter { it.delayedCorrect != null }
        return Method.entries.associateWith { method ->
            val selected = trials.filter { it.method == method }
            Summary(selected.size, selected.count { it.delayedCorrect == true }, selected.count { it.immediateCorrect })
        }
    }

    fun preferred(subject: String, evidence: Map<String, KnowledgeProgress.Evidence>): Method? {
        val summaries = summaries(subject, evidence)
        if (summaries.values.any { it.observations < 3 }) return null
        val ordered = Method.entries.sortedByDescending { summaries.getValue(it).retentionRate }
        return ordered.first().takeIf {
            summaries.getValue(it).retentionRate - summaries.getValue(ordered.last()).retentionRate >= 0.20
        }
    }

    /** Explore both presentations until there is enough delayed recall evidence; preserve choice. */
    fun choose(id: String, subject: String, evidence: Map<String, KnowledgeProgress.Evidence>, initial: Method): Method {
        val existing = evidence[id]?.teachingTrials.orEmpty()
        val summaries = summaries(subject, evidence)
        val untested = Method.entries.filter { it !in existing }
        val winner = preferred(subject, evidence)
        if (winner != null) return winner
        if (untested.isNotEmpty()) return untested.minWithOrNull(
            compareBy<Method> { summaries.getValue(it).observations }.thenBy { if (it == initial) 0 else 1 }
        ) ?: initial
        return initial
    }

    /**
     * Record a presentation only when actually consulted before answering.
     * A delayed observation requires a different variant at least one UTC day later,
     * without intervening exposure/practice. A repeated or assisted attempt invalidates
     * any pending comparison rather than falsely attributing the result.
     */
    fun update(previous: Map<Method, Trial>, shown: Method?, assisted: Boolean,
               right: Boolean, variant: Int, day: Long): Map<Method, Trial> {
        val pending = previous.values.firstOrNull { it.delayedCorrect == null }
        val stable = previous.filterValues { it.delayedCorrect != null }.toMutableMap()
        if (pending != null && !assisted && day > pending.day && day - pending.day <= 30 && variant != pending.variant) {
            stable[pending.method] = pending.copy(delayedCorrect = right)
        }
        if (assisted && shown != null && shown !in stable) {
            stable[shown] = Trial(shown, day, variant, right)
        }
        return stable
    }
}
