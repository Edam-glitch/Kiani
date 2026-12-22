package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class OfflineLearningLibraryTest {
    @Test fun allPublishedCardsOpenWithValidObjectiveQuestions() {
        val cards = OfflineLearningLibrary.cards
        assertEquals(7, cards.size)
        assertEquals(cards.size, cards.map { it.id }.distinct().size)
        for (card in cards) {
            val lesson = requireNotNull(OfflineLearningLibrary.open(card.id))
            assertEquals(card, lesson.card)
            assertEquals(3, lesson.questions.size)
            assertTrue(lesson.questions.all {
                it.correctIndex in it.choices.indices && it.choices.distinct().size == it.choices.size
            })
        }
        assertNull(OfflineLearningLibrary.open("unknown"))
    }

    @Test fun correctAnswersMatchAuthoredConcepts() {
        fun answers(id: String) = requireNotNull(OfflineLearningLibrary.open(id)).questions
            .map { it.choices[it.correctIndex] }
        assertEquals(listOf("2/4", "6/9", "Ambas representan la mitad del todo"), answers("fractions"))
        assertEquals(listOf("La comunidad colaboró para cuidar el entorno", "Explica una acción concreta que apoya la idea principal", "No, si conserva el mensaje central"), answers("main-idea"))
        assertEquals(listOf("Restar 5 a ambos lados", "5", "2 × 9 + 4 = 22"), answers("equations"))
        assertEquals(listOf("175", "5 semanas", "Ampliar el plazo a cinco semanas"), answers("savings"))
        assertEquals(listOf(
            "Exige que le envíes un código de acceso de inmediato",
            "Abrir la aplicación oficial desde tu dispositivo",
            "Usar la opción de reportar fraude del correo"
        ), answers("digital_safety"))
        assertEquals(listOf("800", "130", "Reducir la compra a 90"), answers("budget"))
        assertEquals(listOf("Planta", "Al comer hojas", "Se disipa como calor"), answers("ecosystem"))
    }
}
