package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class MochiExpeditionRulesTest {
    @Test fun checkpointKeepsMapStarsAndReviewButRejectsInvalidState() {
        for ((stage, map) in MochiExpeditionRules.maps.withIndex()) {
            val saved = MochiExpeditionRules.Checkpoint(stage,
                MochiExpeditionRules.Run(map.stars.first(), map.stars, 0), true, 1)
            assertEquals(saved, MochiExpeditionRules.decode(saved.encode()))
            assertNull(MochiExpeditionRules.decode(saved.encode().apply { this[1] = map.hazards.first() }))
            assertNull(MochiExpeditionRules.decode(saved.encode().apply { this[2] = 3 }))
            assertNull(MochiExpeditionRules.decode(saved.encode().apply { this[5] = 99 }))
        }
        assertNull(MochiExpeditionRules.decode(intArrayOf()))
    }

    @Test fun resumeRecognizesMovementLostLivesCollectedStarsAndLaterMaps() {
        val start = MochiExpeditionRules.Run()
        assertFalse(MochiExpeditionRules.hasProgress(0, start))
        assertTrue(MochiExpeditionRules.hasProgress(1, start))
        assertTrue(MochiExpeditionRules.hasProgress(0, start.copy(position = 1)))
        assertTrue(MochiExpeditionRules.hasProgress(0, start.copy(lives = 2)))
        assertTrue(MochiExpeditionRules.hasProgress(0, start.copy(collected = setOf(2))))
    }

    @Test fun heartsLostOnlyOnHazardAndRecoverWithoutCurrency() {
        val map = MochiExpeditionRules.maps.first()
        val start = MochiExpeditionRules.Run()
        val one = MochiExpeditionRules.step(map, start, 1)
        assertEquals(3, one.lives)
        assertEquals(one, MochiExpeditionRules.step(map, one, 24))
        var run = one
        repeat(3) { run = MochiExpeditionRules.step(map, run, 6) }
        assertEquals(0, run.lives)
        assertEquals(run, MochiExpeditionRules.step(map, run, 2))
        val restored = MochiExpeditionRules.restore(run)
        assertEquals(3, restored.lives)
        assertEquals(run.position, restored.position)
    }
    @Test fun recoveryPreservesStarsAndAllowsFinishingWithoutRecollecting() {
        val map = MochiExpeditionRules.maps.first()
        var run = MochiExpeditionRules.Run()
        for (tile in listOf(1, 2, 1, 6, 6, 6)) run = MochiExpeditionRules.step(map, run, tile)
        assertEquals(0, run.lives)
        run = MochiExpeditionRules.restore(run)
        assertEquals(setOf(2), run.collected)
        assertEquals(1, run.position)
        for (tile in listOf(0, 5, 10, 11, 12, 17, 22, 23, 24))
            run = MochiExpeditionRules.step(map, run, tile)
        assertTrue(MochiExpeditionRules.won(map, run))
        assertEquals(3, run.lives)
    }

    @Test fun everyMapHasWalkableRouteToAllStarsAndExit() {
        for (map in MochiExpeditionRules.maps) {
            val seen = mutableSetOf(0)
            val queue = java.util.ArrayDeque<Int>()
            queue.add(0)
            while (queue.isNotEmpty()) {
                val from = queue.removeFirst()
                for (to in 0 until 25) {
                    if (to !in map.hazards && MochiExpeditionRules.adjacent(from, to) && seen.add(to)) queue.add(to)
                }
            }
            assertTrue(seen.containsAll(map.stars))
            assertTrue(MochiExpeditionRules.EXIT in seen)
        }
    }
}
