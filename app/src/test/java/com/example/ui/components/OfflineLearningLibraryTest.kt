package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class OfflineLearningLibraryTest {
    @Test fun cumulativeProgressCountsEachOriginalChallengeOnlyOnce() {
        for (card in OfflineLearningLibrary.cards) {
            val lesson = requireNotNull(OfflineLearningLibrary.open(card.id))
            val initial = intArrayOf(0, 2)
            assertEquals("Retos resueltos desde el inicio: 1 de 3.", lesson.retrySummary(initial, initial))
            assertEquals("Retos resueltos desde el inicio: 2 de 3. Retos corregidos en los repasos: 3.",
                lesson.retrySummary(initial, intArrayOf(0)))
            assertEquals("Retos resueltos desde el inicio: 3 de 3. Retos corregidos en los repasos: 1, 3.",
                lesson.retrySummary(initial, intArrayOf()))
        }
    }

    @Test fun retryKeepsOriginalIndicesAcrossRoundsForEveryLesson() {
        for (card in OfflineLearningLibrary.cards) {
            val lesson = requireNotNull(OfflineLearningLibrary.open(card.id))
            val retry = lesson.retryOrder(intArrayOf(2, 0, 2, -1, 3))
            assertArrayEquals(intArrayOf(0, 2), retry)
            assertArrayEquals(intArrayOf(2), lesson.retryOrder(intArrayOf(retry[1])))
            assertTrue(lesson.retryOrder(intArrayOf()).isEmpty())
        }
    }

    @Test fun allPublishedCardsOpenWithValidObjectiveQuestions() {
        val cards = OfflineLearningLibrary.cards
        assertEquals(11, cards.size)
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
        assertEquals(listOf("Aceptar propuestas escritas antes de decidir", "Los registros de asistencia de varios sábados", "Escuchar sus razones y comparar alternativas"), answers("citizenship"))
        assertEquals(listOf("Mantener distancia y pedir ayuda desde un lugar seguro", "La ubicación, una referencia y los peligros visibles", "Explicar que no puedes comprobarlo con seguridad"), answers("first_aid"))
        assertEquals(listOf("Cuesta 8 y llega a las ocho y cuarenta", "La que llega a las ocho y veinte", "Verificar el costo total y la nueva hora de llegada"), answers("problem_solving"))
        assertEquals(listOf("800", "130", "Reducir la compra a 90"), answers("budget"))
        assertEquals(listOf("Evaporación", "Condensación", "Cae granizo"), answers("water_cycle"))
        assertEquals(listOf("Planta", "Al comer hojas", "Se disipa como calor"), answers("ecosystem"))
    }
}
