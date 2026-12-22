package com.example.ui.components

import com.example.domain.pedagogy.PracticeCourse

internal data class PracticeReview(val lessonId: String, val introduction: String, val button: String)

internal fun PracticeCourse.optionalReview(): PracticeReview? = when (this) {
    PracticeCourse.EQUATIONS -> PracticeReview(
        OpenMaicVerifiedEquations.card.id,
        "Practica cómo mantener la igualdad y comprobar el valor de la incógnita.",
        "Repasar ecuaciones sin calificación"
    )
    PracticeCourse.SAVINGS -> PracticeReview(
        OpenMaicVerifiedSavings.card.id,
        "Calcula cuánto te falta y ajusta el plazo sin descuidar tus gastos necesarios.",
        "Repasar el plan de ahorro sin calificación"
    )
    PracticeCourse.DIGITAL_SAFETY -> PracticeReview(
        OpenMaicVerifiedDigitalSafety.card.id,
        "Practica cómo verificar un aviso sospechoso y reportarlo sin exponer tus datos.",
        "Repasar la protección de cuentas sin calificación"
    )
    PracticeCourse.BUDGET -> PracticeReview(
        OpenMaicVerifiedBudget.card.id,
        "Organiza los gastos del mes y ajusta una compra ante un imprevisto.",
        "Repasar el presupuesto mensual sin calificación"
    )
    PracticeCourse.PERCENTAGE -> PracticeReview(
        OpenMaicVerifiedFractions.card.id,
        "Una mitad equivale a 50 de cada 100, es decir, al 50 %. Puedes repasar esta relación antes de empezar.",
        "Repasar fracciones equivalentes sin calificación"
    )
    PracticeCourse.READING -> PracticeReview(
        OpenMaicVerifiedMainIdea.card.id,
        "Antes de hacer una inferencia, identifica el mensaje central y busca detalles que apoyen tu interpretación.",
        "Repasar la idea principal sin calificación"
    )
    PracticeCourse.WATER -> PracticeReview(
        OpenMaicVerifiedEcosystem.card.id,
        "El Sol aporta energía para que el agua se evapore. Las plantas también usan la luz solar para producir azúcares a partir de agua y dióxido de carbono. Sigue esa energía en una cadena alimentaria.",
        "Explorar la energía en un ecosistema sin calificación"
    )
    else -> null
}
