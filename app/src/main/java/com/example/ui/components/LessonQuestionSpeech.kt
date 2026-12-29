package com.example.ui.components

import com.example.domain.pedagogy.forPracticeSpeech
import com.example.data.repository.AssessmentOutcome

// Preserve the written fractions: simplifying them would give away the exercise.
private val fractionNames = mapOf(
    "1/2" to "un medio", "1/4" to "un cuarto", "2/4" to "dos cuartos",
    "3/4" to "tres cuartos", "2/3" to "dos tercios", "2/9" to "dos novenos",
    "5/6" to "cinco sextos", "6/3" to "seis tercios", "6/9" to "seis novenos",
    "3/6" to "tres sextos"
)
private val fraction = Regex("""\b\d+/\d+\b""")

internal fun OfflineLearningLibrary.Question.speech(checked: Boolean): String {
    val script = buildString {
        if (checked) {
            append("La respuesta correcta es la opción " + (correctIndex + 1) + ". ")
            append(choices[correctIndex]).append(". ").append(explanation)
        } else {
            passage?.let { append(it).append(" ") }
            append(prompt)
            choices.forEachIndexed { index, choice ->
                append(" Opción ").append(index + 1).append(". ").append(choice)
                if (choice.lastOrNull() !in listOf('.', '?', '!')) append('.')
            }
        }
    }
    return script.spokenNotation()
}

internal fun OfflineLearningLibrary.Question.reviewSpeech(): String = buildString {
    passage?.let { append(it).append(" ") }
    append(prompt).append(" La respuesta correcta es ").append(choices[correctIndex])
    if (last() !in listOf('.', '?', '!')) append('.')
    append(" ").append(explanation)
}.spokenNotation()

internal fun String.spokenNotation(): String {
    val grouped = replace(" → ", ", luego ").replace("× (", "× abre paréntesis ").replace(") =", " cierra paréntesis =")
    return fraction.replace(grouped) { fractionNames[it.value] ?: it.value.replace("/", " sobre ") }
        .forPracticeSpeech()
}

internal fun retrySpeech(position: Int, total: Int, original: Int, script: String): String {
    require(position in 1..total && original >= position)
    return "Repaso. Reto $position de $total. Reto original $original. $script"
}

internal fun AssessmentOutcome.reviewTiming(): String = when {
    nextReviewDays <= 0 -> "Próximo repaso hoy"
    nextReviewDays == 1 -> "Próximo repaso mañana"
    else -> "Próximo repaso en $nextReviewDays días"
}

internal fun AssessmentOutcome.resultSpeech(summary: String = "", currency: String = "EduCoins"): String {
    val score = java.lang.String.format(java.util.Locale.US, "%.1f", grade)
        .removeSuffix(".0").replace(".", " coma ")
    return buildList {
        add("Tu nota es $score sobre 5.")
        add(if (passed) "Aprobaste." else "Puedes seguir practicando.")
        val points = if (xpEarned == 1L) "punto" else "puntos"
        val coins = if (coinsEarned == 1L) currency.removeSuffix("s") else currency
        val notice = rewardDetails.singleOrNull()?.takeIf { currency == "Koins" && it.isNotBlank() }
        if (notice != null) {
            if (xpEarned > 0) add("Ganaste $xpEarned $points de experiencia.")
            add(notice)
        } else {
            add("Ganaste $xpEarned $points de experiencia y $coinsEarned $coins.")
        }
        add("${reviewTiming()}.")
        if (summary.isNotBlank()) add("Para recordar. ${summary.spokenNotation()}")
    }.joinToString(" ")
}
