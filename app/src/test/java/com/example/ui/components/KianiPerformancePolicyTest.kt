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
}
