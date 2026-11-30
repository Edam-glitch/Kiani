package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class OfflineSimulationRulesTest {
    @Test fun simulationsMatchAuthoredLessons() {
        for (id in OfflineSimulationRules.supported) {
            assertNotNull(OfflineLearningLibrary.open(id))
        }
        for (factor in 1..6) {
            val (n, d) = OfflineSimulationRules.fractions(factor)
            assertEquals(d, n * 2)
        }
        assertEquals(30000, OfflineSimulationRules.discounted(40000, 25))
        assertEquals(40000, OfflineSimulationRules.discounted(40000, 0))
        assertEquals(20000, OfflineSimulationRules.discounted(40000, 50))
        assertEquals(0, OfflineSimulationRules.discounted(40000, 100))
        for (portions in 2..12) {
            val (flour, water) = OfflineSimulationRules.recipe(portions)
            assertEquals(flour, water * 2)
            assertEquals(portions * 50, flour)
        }
        assertEquals(200 to 100, OfflineSimulationRules.recipe(4))
        assertEquals(400 to 200, OfflineSimulationRules.recipe(8))
    }

    @Test fun invalidInputsAreRejected() {
        assertTrue(runCatching { OfflineSimulationRules.fractions(0) }.isFailure)
        assertTrue(runCatching { OfflineSimulationRules.discounted(40000, 101) }.isFailure)
        assertTrue(runCatching { OfflineSimulationRules.recipe(13) }.isFailure)
    }
}
