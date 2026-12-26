package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class ExpeditionSpeechTest {
    private val map = MochiExpeditionRules.maps.first()

    @Test fun reportsLegalDirectionsWithoutWrappingRows() {
        val text = expeditionSpeech(0, MochiExpeditionRules.Run(position = 4))
        assertFalse(text.contains("Derecha"))
        assertFalse(text.contains("Arriba"))
        assertTrue(text.contains("Izquierda: camino"))
    }

    @Test fun updatesHazardsAndCollectedStars() {
        val run = MochiExpeditionRules.Run(position = 1)
        assertTrue(expeditionSpeech(0, run).contains("Abajo: obstáculo"))
        assertTrue(expeditionSpeech(0, run).contains("Derecha: estrella"))
        val next = MochiExpeditionRules.step(map, run, 2)
        assertFalse(expeditionSpeech(0, next).contains("Estrella en fila 1, columna 3"))
    }

    @Test fun stopsGivingDirectionsWhenMovementIsDisabled() {
        val end = MochiExpeditionRules.Run(24, map.stars)
        assertTrue(expeditionSpeech(0, end).contains("siguiente mapa"))
        assertFalse(expeditionSpeech(0, end).contains("Arriba"))
        val paused = expeditionSpeech(0, end.copy(lives = 0))
        assertTrue(paused.contains("recuperar"))
        assertFalse(paused.contains("siguiente mapa"))
    }
}
