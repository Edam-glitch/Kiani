package com.example.ui.components

import com.example.domain.pedagogy.forPracticeSpeech
import com.example.domain.pedagogy.KaleMediaMode

internal fun lessonOrder(preference: KaleMediaMode?, exampleFirst: Boolean?): KaleMediaMode? {
    if (exampleFirst == null) return preference
    val reading = preference == KaleMediaMode.TEXT || preference == KaleMediaMode.EXAMPLE
    return when {
        reading && exampleFirst -> KaleMediaMode.EXAMPLE
        reading -> KaleMediaMode.TEXT
        exampleFirst -> KaleMediaMode.NARRATED_EXAMPLE
        else -> KaleMediaMode.VOICE
    }
}

internal fun OfflineLearningLibrary.Lesson.sections(media: KaleMediaMode?): List<Pair<String, String>> {
    val concept = "El concepto" to intro
    val sample = "Un ejemplo cercano" to example
    return when (media) {
        KaleMediaMode.EXAMPLE, KaleMediaMode.NARRATED_EXAMPLE -> listOf(sample, concept)
        else -> listOf(concept, sample)
    }
}

internal fun OfflineLearningLibrary.Lesson.speech(media: KaleMediaMode? = null): String =
    sections(media).joinToString("\n") { it.second }.forPracticeSpeech()

internal fun OfflineLearningLibrary.Lesson.conceptSpeech(): String = intro.forPracticeSpeech()

internal fun OfflineLearningLibrary.Lesson.initialPracticeResult(initialMisses: IntArray): String =
    "En la primera ronda acertaste ${questions.size - initialMisses.size} de ${questions.size}. El repaso no cambia tu nota ni tus Koins."

internal fun OfflineLearningLibrary.Lesson.resultSpeech(
    total: Int,
    initialMisses: IntArray,
    missed: IntArray
): String = buildString {
    val retry = initialMisses.isNotEmpty()
    append(if (retry) "Repaso completado. " else "Práctica completada. ")
    append("En esta ronda acertaste ${total - missed.size} de $total. ")
    if (retry) {
        append(initialPracticeResult(initialMisses)).append(' ')
        append(retrySummary(initialMisses, missed)).append(' ')
    }
    append(when (missed.size) {
        0 -> "Has resuelto todos los retos."
        1 -> "Puedes repetir el reto pendiente."
        else -> "Puedes repetir los ${missed.size} retos pendientes."
    })
}
