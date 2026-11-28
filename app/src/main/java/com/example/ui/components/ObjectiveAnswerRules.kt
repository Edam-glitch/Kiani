package com.example.ui.components

import java.text.Normalizer
import java.util.Locale

/**
 * Deterministic presentation-side validation for objective activities.
 * Does not authorize credits, persist scores or grade open answers.
 */
internal object ObjectiveAnswerRules {
    private fun normalized(text: String): String =
        Normalizer.normalize(text.trim().lowercase(Locale.ROOT), Normalizer.Form.NFC)
            .replace(Regex("\\s+"), " ")

    fun matchesText(answer: String, expected: String): Boolean {
        val actual = normalized(answer)
        val target = normalized(expected)
        return actual.isNotEmpty() && target.isNotEmpty() && actual == target
    }

    /** One right-side tile can be used only once. Reassigning a tile releases its old link. */
    fun link(current: Map<String, String>, left: String, right: String): Map<String, String> {
        require(left.isNotBlank() && right.isNotBlank())
        return current.filterKeys { it != left }.filterValues { it != right } + (left to right)
    }

    fun completeMatches(actual: Map<String, String>, expected: List<Pair<String, String>>): Boolean =
        expected.isNotEmpty() &&
            expected.map { it.first }.distinct().size == expected.size &&
            expected.map { it.second }.distinct().size == expected.size &&
            actual.keys == expected.map { it.first }.toSet() &&
            actual.values.toSet() == expected.map { it.second }.toSet()
}
