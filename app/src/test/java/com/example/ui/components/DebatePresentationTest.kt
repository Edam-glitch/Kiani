package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class DebatePresentationTest {
    private fun debate(count: Int, open: Boolean) = DebatePresentation(
        listOf("Consejo escolar", "", "¿Qué ruta elegimos?"),
        listOf(DebateArgument("Ana", "La corta."), DebateArgument("Leo", "La segura")),
        count, listOf(DebateEvidence("Mapa", "Hay un cruce", "Plano municipal")),
        open, listOf("¿Qué falta comprobar?")
    )

    @Test fun readsOnlyRevealedTurns() {
        val first = debate(1, false)
        assertEquals(1, first.turns.size)
        assertTrue(first.sources.isEmpty())
        assertEquals("Consejo escolar. ¿Qué ruta elegimos? Ana. La corta. ¿Qué falta comprobar?", first.speech)
    }

    @Test fun closingEvidenceRemovesSourceWithoutHidingTurns() {
        val open = debate(2, true)
        assertTrue(open.speech.contains("Leo. La segura. Evidencias. Mapa. Hay un cruce. Plano municipal."))
        val closed = debate(2, false)
        assertEquals(open.turns, closed.turns)
        assertFalse(closed.speech.contains("Plano municipal"))
        assertFalse(closed.speech.contains("cruce"))
    }
}
