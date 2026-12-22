package com.example.ui.components

import com.example.domain.pedagogy.PracticeCourse

internal data class PracticeReview(val lessonId: String, val introduction: String, val button: String)

internal fun PracticeCourse.optionalReview(): PracticeReview? = when (this) {
    PracticeCourse.PERCENTAGE -> PracticeReview(
        OpenMaicVerifiedFractions.card.id,
        "Una mitad equivale a 50 de cada 100, es decir, al 50 %. Puedes repasar esta relación antes de empezar.",
        "Repasar fracciones equivalentes sin calificación"
    )
    PracticeCourse.READING -> PracticeReview(
        "main-idea",
        "Antes de hacer una inferencia, identifica el mensaje central y busca detalles que apoyen tu interpretación.",
        "Repasar la idea principal sin calificación"
    )
    else -> null
}
