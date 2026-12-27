package com.example.ui.components

import com.example.domain.pedagogy.MathAnswer
import com.example.domain.pedagogy.privateReflection
import org.junit.Assert.*
import org.junit.Test

class PrivateReflectionTest {
    @Test fun catalogOffersLocalReflectionWithoutGuessingUnknownTopics() {
        OfflineLearningLibrary.cards.forEach { card ->
            val task = requireNotNull(privateReflection(card.id)) { card.id }
            assertTrue(task.prompt.isNotBlank())
            assertEquals(card.id, MathAnswer.CORRECT, task.evaluate(task.explanation))
            assertNull(card.id, task.partialHint(task.explanation))
            assertEquals(MathAnswer.INVALID, task.evaluate("correo@example.org"))
        }
        assertNull(privateReflection("unknown"))
    }

    @Test fun reviewedExplanationsGiveSpecificHintsBeforeRevealingTheExample() {
        for ((id, partial, contradiction) in listOf(
            Triple("fractions", "Dos cuartos forman la mitad.", "Dos cuartos no forman la mitad en partes iguales."),
            Triple("ecosystem", "Sol, planta, oruga y ave.", "La planta usa el sol y la oruga come al ave.")
        )) {
            val task = requireNotNull(privateReflection(id))
            assertEquals(MathAnswer.CORRECT, task.evaluate(task.explanation))
            for (draft in listOf(partial, contradiction)) {
                assertEquals(MathAnswer.INCORRECT, task.evaluate(draft))
                assertNotEquals(task.explanation, requireNotNull(task.partialHint(draft)))
            }
        }
    }

    @Test fun explicitDenialsOverrideKeywordsButUnrelatedNegationsDoNot() {
        val cases = listOf(
            Triple("fractions", "En partes iguales, 2/4 no representan la mitad.",
                "Dos cuartos de partes iguales forman la mitad y no el todo."),
            Triple("ecosystem", "La planta usa luz solar, la oruga come hojas y el ave nunca come la oruga.",
                "La planta usa luz solar, la oruga come hojas y el ave no come hojas, come la oruga."),
            Triple("water_cycle", "El vapor no se condensa sobre la superficie fría con gotas.",
                "El vapor se enfría y forma gotas de agua, no hielo.")
        )
        for ((id, denial, valid) in cases) {
            val task = requireNotNull(privateReflection(id))
            assertEquals(id, MathAnswer.INCORRECT, task.evaluate(denial))
            assertNotNull(id, task.partialHint(denial))
            assertEquals(id, MathAnswer.CORRECT, task.evaluate(valid))
        }
    }
}
