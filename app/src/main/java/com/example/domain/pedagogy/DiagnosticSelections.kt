package com.example.domain.pedagogy

import com.example.data.model.DiagnosticOption
import com.example.data.model.DiagnosticQuestion

/** Encodes a preference selection in the existing checkpoint fields. One record per question. */
internal object DiagnosticSelections {
    const val PREFERENCE = "Preferencia cotidiana"
    const val MAX = 3
    private const val PREFIX = "multi:"
    const val SEPARATOR = " | "

    fun allowsMultiple(question: DiagnosticQuestion): Boolean =
        question.categoryLabel == PREFERENCE && question.options.all { it.correctForMiniTask }

    fun combine(question: DiagnosticQuestion, ids: Set<String>): DiagnosticOption? {
        val options = question.options.filter { it.id in ids }
        if (ids.isEmpty() || options.size != ids.size) return null
        if (options.size == 1) return options.single()
        if (!allowsMultiple(question) || options.size > MAX ||
            options.any { it.id.contains(",") || it.text.contains(SEPARATOR) }) return null
        return DiagnosticOption(
            id = PREFIX + options.joinToString(",") { it.id },
            text = options.joinToString(SEPARATOR) { it.text },
            approachTag = options.joinToString(SEPARATOR) { it.approachTag },
            correctForMiniTask = true
        )
    }

    /** Trust the displayed question, never a caller-supplied answer key. */
    fun resolve(question: DiagnosticQuestion, submitted: DiagnosticOption): DiagnosticOption? {
        val ids = if (submitted.id.startsWith(PREFIX)) {
            val values = submitted.id.removePrefix(PREFIX).split(",")
            if (values.distinct().size != values.size) return null
            values.toSet()
        } else setOf(submitted.id)
        return combine(question, ids)
    }

    fun tags(value: String): List<String> = value.split(SEPARATOR).distinct()
}
