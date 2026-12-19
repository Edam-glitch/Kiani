package com.example.data.repository

import com.example.data.model.DiagnosticQuestion
import com.example.data.model.LearningApproach
import java.text.Normalizer
import java.util.Locale

/** Reject malformed or unnecessarily long questions without silently truncating their meaning. */
internal object DiagnosticQuestionQuality {
    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    private fun words(value: String): Int =
        value.trim().split(Regex("\\s+")).count { it.isNotBlank() }

    fun requireUsable(question: DiagnosticQuestion, excludedQuestions: List<String>) {
        val normalized = normalize(question.questionText)
        require(normalized.length >= 6 && excludedQuestions.none { normalize(it) == normalized }) {
            "Se necesita un reto diferente."
        }
        // Generous validation ceilings; the prompt asks for shorter text.
        require(words(question.questionText) <= 35 && words(question.scenarioContext) <= 30 &&
            question.questionText.length <= 260 && question.scenarioContext.length <= 220) {
            "El reto debe ser breve."
        }
        val options = question.options
        require(options.size == 4 && options.map { normalize(it.text) }.distinct().size == 4 &&
            options.all { normalize(it.text).isNotBlank() && words(it.text) <= 16 && it.text.length <= 120 } &&
            options.map { it.id }.distinct().size == 4) { "Se necesitan cuatro opciones breves y distintas." }
        val validTags = LearningApproach.entries.map { it.key }.toSet()
        require(options.all { it.approachTag in validTags } &&
            options.map { it.approachTag }.distinct().size == 4 &&
            options.any { it.correctForMiniTask }) { "Las opciones no contienen evidencia válida." }
    }
}
