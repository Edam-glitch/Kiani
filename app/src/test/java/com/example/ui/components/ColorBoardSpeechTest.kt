package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class ColorBoardSpeechTest {
    @Test fun topColorIsReadFirstAndFollowsPourAndUndo() {
        val run = ColorRun()
        val initial = run.boardSpeech(0, "")
        assertTrue(initial.contains("Tubo 1, de arriba abajo, Naranja, Violeta, Naranja, Violeta."))
        assertTrue(initial.contains("Tubo 1 seleccionado"))
        val next = requireNotNull(run.pour(0, 2))
        assertTrue(next.boardSpeech(-1, "").contains("Tubo 3, Naranja."))
        assertEquals(initial, next.undo().boardSpeech(0, ""))
    }

    @Test fun distinguishesBlockedMovesAndCompletion() {
        assertTrue(ColorRun().boardSpeech(-1, "Sin espacio.").contains("Sin espacio."))
        val end = ColorRun(level = 2, board = List(4) { color -> List(4) { color } })
        assertTrue(end.boardSpeech(-1, "").endsWith("¡Taller completado!"))
    }
}
