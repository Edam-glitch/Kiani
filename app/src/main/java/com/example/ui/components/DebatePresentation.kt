package com.example.ui.components

internal data class DebateArgument(val speaker: String, val statement: String)
internal data class DebateEvidence(val kind: String, val statement: String, val source: String)

internal class DebatePresentation(
    context: List<String>,
    arguments: List<DebateArgument>,
    visibleCount: Int,
    evidence: List<DebateEvidence>,
    showEvidence: Boolean,
    prompts: List<String>
) {
    val turns = arguments.take(visibleCount.coerceAtLeast(0))
    val sources = if (showEvidence) evidence else emptyList()
    val speech = buildList {
        addAll(context)
        turns.forEach { add(it.speaker); add(it.statement) }
        if (sources.isNotEmpty()) add("Evidencias")
        sources.forEach { add(it.kind); add(it.statement); add(it.source) }
        addAll(prompts)
    }.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ") {
        if (it.last() in ".!?…") it else "$it."
    }
}
