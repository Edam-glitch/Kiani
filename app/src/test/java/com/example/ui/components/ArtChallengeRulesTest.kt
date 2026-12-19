package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class ArtChallengeRulesTest {
    @Test fun stageAndDeadline() {
        assertEquals(listOf(120000L,105000L,90000L,75000L,75000L), (0..4).map(ArtChallengeRules::limitMs))
        assertFalse(ArtChallengeRules.passed(true,3,75000,75000))
        assertFalse(ArtChallengeRules.passed(false,3,1000,75000))
        assertFalse(ArtChallengeRules.passed(true,2,1000,75000))
        assertTrue(ArtChallengeRules.passed(true,3,74999,75000))
    }
    @Test fun pauseDoesNotConsumeTimeAndDelayedFramesAreCounted() {
        assertEquals(3000L,ArtChallengeRules.elapsedMs(3000,null,50000,75000))
        assertEquals(5500L,ArtChallengeRules.elapsedMs(3000,50000,52500,75000))
        assertEquals(75000L,ArtChallengeRules.elapsedMs(3000,50000,200000,75000))
        assertEquals(1,ArtChallengeRules.remainingSeconds(74999,75000))
        assertEquals(0,ArtChallengeRules.remainingSeconds(75000,75000))
        assertEquals(2500L,ArtChallengeRules.best(3000,2500))
    }
}
