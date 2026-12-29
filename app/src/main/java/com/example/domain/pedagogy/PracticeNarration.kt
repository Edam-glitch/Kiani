package com.example.domain.pedagogy

/** Only reviewed content enters speech. No learner input or option identifiers are needed. */
internal data class PracticeNarration(val label: String, val text: String)

// Only the notation used by reviewed Spanish course material, never student input.
private val coefficientX = Regex("""(?<=\d)x\b""")
private val variableX = Regex("""\bx\b""")
private val negativeSign = Regex("""(?<!\w)-(?=\d)""")
private val decimalComma = Regex("""(?<=\d),(?=\d)""")
private val percentage = Regex("""(?<=\d) *%""")

internal fun String.forPracticeSpeech(): String = replace(coefficientX, " por equis")
    .replace(variableX, "equis")
    .replace(negativeSign, "menos ")
    .replace(decimalComma, " coma ")
    .replace(percentage, " por ciento")
    .replace(" × ", " por ")
    .replace(" ÷ ", " dividido entre ")
    .replace(" + ", " más ")
    .replace(" − ", " menos ")
    .replace(" - ", " menos ")
    .replace(" = ", " igual a ")

internal fun CheckedPracticeExercise.narration(result: MathAnswer?, hintIndex: Int = -1): PracticeNarration {
    if (result == MathAnswer.CORRECT || result == MathAnswer.INCORRECT) {
        val feedback = if (result == MathAnswer.CORRECT) "Respuesta correcta." else "Respuesta incorrecta."
        if (result == MathAnswer.INCORRECT && this is ReviewedOpenResponse) {
            hintAt(hintIndex)?.let { hint ->
                return PracticeNarration("Escuchar pista y explicación",
                    "$feedback Pista de Mochi. $hint $explanation".forPracticeSpeech())
            }
        }
        return PracticeNarration("Escuchar explicación", "$feedback $explanation".forPracticeSpeech())
    }
    if (result == MathAnswer.INVALID && this is ReviewedOpenResponse) {
        return PracticeNarration("Escuchar cómo corregir", "$correctionHint $prompt".forPracticeSpeech())
    }
    val spoken = buildString {
        append(prompt)
        if (this@narration is ChoicePracticeExercise) {
            options.forEachIndexed { index, option ->
                append(" Opción ${index + 1}. ")
                append(option.text)
                if (option.text.lastOrNull() !in listOf('.', '?', '!')) append('.')
            }
        }
    }
    return PracticeNarration("Escuchar reto", spoken.forPracticeSpeech())
}
