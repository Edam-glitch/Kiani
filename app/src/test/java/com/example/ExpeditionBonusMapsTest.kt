package com.example

import com.example.ui.components.MochiExpeditionRules
import org.junit.Assert.*
import org.junit.Test

class ExpeditionBonusMapsTest {
    @Test fun allMapsCanReachEveryStarAndExitWithoutLosingLives() {
        val rules = MochiExpeditionRules
        assertEquals(6, rules.maps.size)
        assertEquals(setOf(2, 12, 22), rules.maps[0].stars)
        assertEquals(setOf(4, 11, 20), rules.maps[1].stars)
        assertEquals(setOf(3, 10, 19), rules.maps[2].stars)
        for (map in rules.maps) {
            assertEquals(3, map.stars.size)
            val queue = java.util.ArrayDeque<MochiExpeditionRules.Run>()
            val seen = mutableSetOf<MochiExpeditionRules.Run>()
            queue.add(MochiExpeditionRules.Run())
            var victory = false
            while (queue.isNotEmpty()) {
                val run = queue.removeFirst()
                if (!seen.add(run)) continue
                assertEquals(run, rules.decode(map, rules.encode(run)))
                if (rules.won(map, run)) {
                    victory = true
                    break
                }
                for (next in 0 until rules.SIZE * rules.SIZE) {
                    if (next !in map.hazards && rules.adjacent(run.position, next)) {
                        queue.add(rules.step(map, run, next))
                    }
                }
            }
            assertTrue("Every stage must be solvable", victory)
        }
    }
}
