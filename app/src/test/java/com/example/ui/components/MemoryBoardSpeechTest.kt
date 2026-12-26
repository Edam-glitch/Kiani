package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class MemoryBoardSpeechTest {
    private fun read(first: Int = -1, second: Int = -1, matched: Set<Int> = emptySet()) =
        memoryBoardSpeech(listOf(0, 1, 1, 0), listOf("Luna", "Globo"), first, second, matched)

    @Test fun hidesUnrevealedSymbolsAndClearsMismatches() {
        assertFalse(read().contains("Luna"))
        assertTrue(read(3).contains("Ficha 4, Luna."))
        assertFalse(read(3).contains("Globo"))
        assertTrue(read(3, 1).contains("No coinciden"))
        assertFalse(read().contains("Globo"))
    }

    @Test fun describesOnlyCompletedPairsUntilNextReveal() {
        val partial = read(matched = setOf(1, 2))
        assertTrue(partial.contains("1 de 2 parejas. Ficha 2, Globo, pareja encontrada."))
        assertFalse(partial.contains("Luna"))
        assertTrue(read(matched = setOf(0, 1, 2, 3)).endsWith("¡Encontraste todas las parejas!"))
    }
}
