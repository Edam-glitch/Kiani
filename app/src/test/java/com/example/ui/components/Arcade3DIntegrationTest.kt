package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class Arcade3DIntegrationTest {
    @Test fun recoveredGamesHaveUniquePackIds() {
        assertEquals(setOf("obby", "city", "farm", "tycoon", "heist"),
            Arcade3DGame.entries.map { it.id }.toSet())
        assertEquals(5, Arcade3DGame.entries.size)
    }

    @Test fun saveNamespacesAreStableAndSeparate() {
        val first = Arcade3DLauncher.saveScope("test-uid-one")!!
        assertTrue(first.matches(Regex("[0-9a-f]{64}")))
        assertEquals(first, Arcade3DLauncher.saveScope("test-uid-one"))
        assertNotEquals(first, Arcade3DLauncher.saveScope("test-uid-two"))
        assertNull(Arcade3DLauncher.saveScope(""))
        assertNull(Arcade3DLauncher.saveScope("a".repeat(129)))
    }
}
