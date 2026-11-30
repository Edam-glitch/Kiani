package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class MochiGoalRulesTest {
    @Test fun championRequiresEveryGameAndUnknownIdsCannotReplaceGoals() {
        val ids = MochiArcade.goalIds.toList()
        assertEquals(setOf("memory","pattern","logic","color_sort","expedition"),ids.toSet())
        for (mask in 0 until (1 shl ids.size)) {
            val earned = ids.filterIndexed { i,_ -> mask and (1 shl i) != 0 }.toSet()
            val expected = mask == (1 shl ids.size)-1
            assertEquals(expected,MochiArcade.championUnlocked(earned))
            assertEquals(expected,MochiArcade.championUnlocked(earned+"unknown"))
        }
    }

    @Test fun everyMemoryDeckContainsExactlySixPairs() {
        repeat(1000) {
            assertEquals((0..5).flatMap { listOf(it,it) },MochiArcade.deck().sorted())
        }
    }
}
