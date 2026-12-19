package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class MochiExpeditionRulesTest {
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
