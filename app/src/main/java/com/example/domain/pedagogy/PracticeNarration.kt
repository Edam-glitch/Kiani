package com.example.domain.pedagogy

/** Only reviewed content enters speech. No learner input or option identifiers are needed. */
internal data class PracticeNarration(val label: String, val text: String)

internal fun CheckedPracticeExercise.narration(result: MathAnswer?): PracticeNarration {
    if (result == MathAnswer.CORRECT || result == MathAnswer.INCORRECT) {
        val feedback = if (result == MathAnswer.CORRECT) "Respuesta correcta." else "Respuesta incorrecta."
        return PracticeNarration("Escuchar explicación", "$feedback $explanation")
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
    return PracticeNarration("Escuchar reto", spoken)
}
