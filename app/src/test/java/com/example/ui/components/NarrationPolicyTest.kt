package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class NarrationPolicyTest {
    @Test fun longTextIsNotLost() {
        val source = (1..200).joinToString(" ") { "Frase número $it." }
        val chunks = NarrationPolicy.chunks(source, 180)
        assertTrue(chunks.all { it.length <= 180 && it.isNotBlank() })
        assertEquals(source, chunks.joinToString(" "))
    }

    @Test fun emptyAndShortContent() {
        assertTrue(NarrationPolicy.chunks("  ", 64).isEmpty())
        assertEquals(listOf("Hola, Mochi."), NarrationPolicy.chunks("Hola, Mochi.", 64))
    }

    @Test fun longWordCanBeSplitWithoutLosingCharacters() {
        val source = "a".repeat(180)
        assertEquals(source, NarrationPolicy.chunks(source, 64).joinToString(""))
    }
}
