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
}
