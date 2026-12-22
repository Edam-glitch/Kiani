package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class DiscoveryAndColorSortTest {
    @Test fun suggestionsRespectAgeAndExcludePreviousAndExistingTopics() {
        val existing = listOf("Cómo ahorrar agua en casa")
        repeat(100) { seed ->
            val topic = requireNotNull(TopicDiscovery.suggest(10, emptySet(), existing, "budget", Random(seed)))
            assertTrue(topic.minimumAge <= 10)
            assertNotEquals("water", topic.id)
            assertNotEquals("budget", topic.id)
        }
        assertNull(TopicDiscovery.suggest(7, emptySet(), emptyList()))
    }

    @Test fun optionalHistoryMapsOnlyKnownInterests() {
        val preferences = TopicDiscovery.interestsFromTitles(listOf("Introducción a la panadería", "Mi negocio"))
        assertTrue(TopicDiscovery.Interest.COCINA in preferences)
        assertTrue(TopicDiscovery.Interest.NEGOCIOS in preferences)
    }

    @Test fun sortMovesAreLegalAndConservePigments() {
        val board = ColorSortRules.board(0)
        assertNull(ColorSortRules.move(board, 0, 1))
        assertNull(ColorSortRules.move(board, 0, 0))
        val moved = requireNotNull(ColorSortRules.move(board, 0, 2))
        assertEquals(board.flatten().sorted(), moved.flatten().sorted())
        assertEquals(listOf(1), moved[2])
        assertEquals(3, moved[0].size)
        assertFalse(ColorSortRules.solved(moved))
        assertTrue(ColorSortRules.solved(listOf(List(4) { 0 }, List(4) { 1 }, emptyList())))
    }

    @Test fun restoresEveryLevelAndUndoAfterPause() {
        for (level in 0..2) {
            val initial = ColorRun(level)
            val moved = requireNotNull(initial.pour(0, level + 2))
            val restored = requireNotNull(ColorRun.restore(moved.save()))
            assertEquals(moved, restored)
            assertEquals(initial, restored.undo())
        }
    }

    @Test fun refusesBrokenTubesAndImpossibleHistory() {
        for (bad in listOf("3:0:", "0:-1:0101/1010//", "0:1:01011/010//",
            "0:1:0101/1012//", "0:1:0101/1010//;1010/0101//")) {
            assertNull(ColorRun.restore(bad))
        }
    }
}
