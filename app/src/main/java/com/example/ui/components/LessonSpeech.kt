package com.example.ui.components

import com.example.domain.pedagogy.forPracticeSpeech
import com.example.domain.pedagogy.KaleMediaMode

// Preserve the written fractions: simplifying them would give away the exercise.
private val fractionNames = mapOf(
    "1/2" to "un medio", "1/4" to "un cuarto", "2/4" to "dos cuartos",
    "3/4" to "tres cuartos", "2/3" to "dos tercios", "2/9" to "dos novenos",
    "5/6" to "cinco sextos", "6/3" to "seis tercios", "6/9" to "seis novenos",
    "3/6" to "tres sextos"
)
private val fraction = Regex("""\b\d+/\d+\b""")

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

internal fun OfflineLearningLibrary.Question.speech(checked: Boolean): String {
    val script = buildString {
        if (checked) {
            append("La respuesta correcta es la opción " + (correctIndex + 1) + ". ")
            append(choices[correctIndex]).append(". ").append(explanation)
        } else {
            passage?.let { append(it).append(" ") }
            append(prompt.replace(" → ", ", luego "))
            choices.forEachIndexed { index, choice ->
                append(" Opción ").append(index + 1).append(". ").append(choice)
                if (choice.lastOrNull() !in listOf('.', '?', '!')) append('.')
            }
        }
    }
    val grouped = script.replace("× (", "× abre paréntesis ").replace(") =", " cierra paréntesis =")
    return fraction.replace(grouped) { fractionNames[it.value] ?: it.value.replace("/", " sobre ") }
        .forPracticeSpeech()
}

internal fun OfflineLearningLibrary.Lesson.resultSpeech(
    total: Int,
    initialMisses: IntArray,
    missed: IntArray
): String = buildString {
    val retry = initialMisses.isNotEmpty()
    append(if (retry) "Repaso completado. " else "Práctica completada. ")
    append("En esta ronda acertaste ${total - missed.size} de $total. ")
    if (retry) append(retrySummary(initialMisses, missed)).append(' ')
    append(when (missed.size) {
        0 -> "Has resuelto todos los retos."
        1 -> "Puedes repetir el reto pendiente."
        else -> "Puedes repetir los ${missed.size} retos pendientes."
    })
}
