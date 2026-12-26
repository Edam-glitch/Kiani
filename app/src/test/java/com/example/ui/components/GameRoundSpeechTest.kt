package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class GameRoundSpeechTest {
    private fun speech(picked: List<String>, ordered: Boolean = true, feedback: String = "") =
        gameRoundSpeech("Ciclo", 2, 3, "Observa.", ordered,
            linkedMapOf("x" to "Agua", "y" to "Vapor"), picked, feedback)

    @Test fun followsStudentOrderAndReadsVisibleFeedback() {
        val text = speech(listOf("y", "x"), feedback = "Revisa la temperatura.")
        assertTrue(text.contains("Ronda 2 de 3."))
        assertTrue(text.endsWith("Posición 1. Vapor. Posición 2. Agua. Revisa la temperatura."))
        assertFalse(speech(emptyList()).contains("Tu orden"))
        assertFalse(speech(emptyList()).contains("temperatura"))
    }

    @Test fun singleChoiceOmitsPositionsAndUnknownIds() {
        val text = speech(listOf("missing", "x"), false)
        assertTrue(text.endsWith("Tu elección. Agua."))
        assertFalse(text.contains("Posición"))
        assertFalse(text.contains("missing"))
    }
}
