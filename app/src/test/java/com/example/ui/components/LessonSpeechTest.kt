package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class LessonSpeechTest {
    @Test fun fractionsKeepTheirOriginalTermsAndOptionOrder() {
        val questions = OpenMaicVerifiedFractions.lesson().questions
        assertEquals("¿Cuál representa la misma cantidad que un medio? Opción 1. un cuarto. " +
            "Opción 2. dos cuartos. Opción 3. tres cuartos. Opción 4. dos tercios.",
            questions.first().speech(false))
        assertTrue(questions[1].speech(true).contains("seis novenos. 2 por 3 igual a 6"))
        assertTrue(questions.last().speech(false).contains("tres sextos y un medio"))
        for (q in questions) for (checked in listOf(false, true))
            assertFalse(q.speech(checked).contains('/'))
    }

    @Test fun answerKeyIsOnlySpokenAfterChecking() {
        for (card in OfflineLearningLibrary.cards) {
            for (q in requireNotNull(OfflineLearningLibrary.open(card.id)).questions) {
                val key = "La respuesta correcta es la opción " + (q.correctIndex + 1)
                assertFalse(q.speech(false).contains(key))
                assertTrue(q.speech(true).startsWith(key))
                assertEquals(q.speech(false), q.copy(correctIndex = (q.correctIndex + 1) % q.choices.size,
                    explanation = "Oculta").speech(false))
            }
        }
    }
}
