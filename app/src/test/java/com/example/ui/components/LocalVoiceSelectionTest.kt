package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class LocalVoiceSelectionTest {
    @Test fun retriesEligibleVoicesInOrderUntilOneWorks() {
        val tried = mutableListOf<Int>()
        val success = selectLocalVoice(listOf(-1, 1, 2, 3, 4), { it }) {
            tried.add(it)
            if (it == 4) error("Engine rejected this voice")
            it == 2
        }
        assertTrue(success)
        assertEquals(listOf(4, 3, 2), tried)
    }

    @Test fun missingOrIneligibleVoicesNeverReachPlayback() {
        assertFalse(selectLocalVoice(listOf(-1, -2), { it }) { fail(); true })
        assertFalse(selectLocalVoice(emptyList<Int>(), { it }) { fail(); true })
        assertFalse(selectLocalVoice(listOf(1), { error("Invalid voice") }) { fail(); true })
        assertFalse(selectLocalVoice(listOf(1, 2), { it }) { false })
    }
}
