package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class MochiArcadeTest {
    @Test fun milestonesUnlockWithoutTimeOrPurchases() {
        assertTrue(MochiArcade.unlocked(MochiArcade.Game.MEMORY, 0, 1))
        assertFalse(MochiArcade.unlocked(MochiArcade.Game.PATTERN, 2, 2))
        assertTrue(MochiArcade.unlocked(MochiArcade.Game.PATTERN, 3, 1))
        assertTrue(MochiArcade.unlocked(MochiArcade.Game.PATTERN, 0, 3))
        assertFalse(MochiArcade.unlocked(MochiArcade.Game.LOGIC, 7, 4))
        assertTrue(MochiArcade.unlocked(MochiArcade.Game.LOGIC, 8, 1))
        assertTrue(MochiArcade.unlocked(MochiArcade.Game.LOGIC, 0, 5))
    }
    @Test fun deckHasExactlySixPairs() {
        repeat(10) {
            val deck = MochiArcade.deck()
            assertEquals(12, deck.size)
            assertEquals((0..5).toSet(), deck.toSet())
            assertTrue(deck.groupingBy { it }.eachCount().values.all { it == 2 })
        }
    }
    @Test fun challengesHaveValidKeysAndFeedback() {
        for (game in listOf(MochiArcade.Game.PATTERN, MochiArcade.Game.LOGIC)) {
            val challenges = MochiArcade.challenges(game)
            assertEquals(3, challenges.size)
            assertTrue(challenges.all { it.answer in it.options.indices && it.options.distinct().size == it.options.size && it.explanation.isNotBlank() })
        }
    }
}
