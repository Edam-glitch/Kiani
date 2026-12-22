package com.example.ui.screens

import org.junit.Assert.*
import org.junit.Test

class ShopGoalTest {
    private val saved = mutableMapOf<String, String>()
    private fun open(owner: String) = ShopGoal(owner, saved::get) { key, value ->
        if (value == null) saved.remove(key) else saved[key] = value
    }

    @Test fun reopeningReplacingAndClearingAreScopedToTheStudent() {
        open("ana").select("fruta_lulo")
        assertNull(open("ana2").current())
        open("ana2").select("juguete_basico")
        assertEquals("fruta_lulo", open("ana").current())
        open("ana").select("comida_completa")
        assertEquals("comida_completa", open("ana").current())
        open("ana").select(null)
        assertNull(open("ana").current())
        assertEquals("juguete_basico", open("ana2").current())
    }

    @Test fun unknownItemsAndEmptyOwnersCannotReplaceAValidGoal() {
        open("ana").select("fruta_lulo")
        assertTrue(runCatching { open("ana").select("retired") }.isFailure)
        assertTrue(runCatching { open(" ") }.isFailure)
        assertEquals("fruta_lulo", open("ana").current())
        saved[saved.keys.single()] = "retired"
        assertNull(open("ana").current())
    }
}
