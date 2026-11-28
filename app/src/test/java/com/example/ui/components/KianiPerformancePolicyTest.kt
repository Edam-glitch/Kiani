package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class KianiPerformancePolicyTest {
    @Test fun lightweightWhenMemoryOrPowerRequiresIt() {
        assertTrue(KianiPerformancePolicy.lightweight(true, 8L*1024*1024*1024, false))
        assertTrue(KianiPerformancePolicy.lightweight(false, 2L*1024*1024*1024, false))
        assertTrue(KianiPerformancePolicy.lightweight(false, KianiPerformancePolicy.THREE_GIB, false))
        assertTrue(KianiPerformancePolicy.lightweight(false, 6L*1024*1024*1024, true))
        assertFalse(KianiPerformancePolicy.lightweight(false, 4L*1024*1024*1024, false))
        assertFalse(KianiPerformancePolicy.lightweight(false, 0L, false))
    }

    @Test fun limitsConcurrentWardrobePreviews() {
        assertEquals(6, KianiPerformancePolicy.wardrobePageSize(true))
        assertEquals(12, KianiPerformancePolicy.wardrobePageSize(false))
    }

    @Test fun nativeArcadeRequiresKnownRamAndAdequateHeadroom() {
        val gib = 1024L * 1024L * 1024L
        val minimumAvailable = 768L * 1024L * 1024L
        assertFalse(KianiPerformancePolicy.allowNativeArcade(false, 0L, gib, false, false))
        assertFalse(KianiPerformancePolicy.allowNativeArcade(false, 2 * gib, gib, false, false))
        assertFalse(KianiPerformancePolicy.allowNativeArcade(false, 3 * gib, gib, false, false))
        assertFalse(KianiPerformancePolicy.allowNativeArcade(true, 8 * gib, gib, false, false))
        assertFalse(KianiPerformancePolicy.allowNativeArcade(false, 8 * gib, minimumAvailable - 1, false, false))
        assertFalse(KianiPerformancePolicy.allowNativeArcade(false, 8 * gib, gib, true, false))
        assertFalse(KianiPerformancePolicy.allowNativeArcade(false, 8 * gib, gib, false, true))
        assertTrue(KianiPerformancePolicy.allowNativeArcade(false, 4 * gib, minimumAvailable, false, false))
    }
}
