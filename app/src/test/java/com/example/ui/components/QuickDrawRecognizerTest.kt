package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class QuickDrawRecognizerTest {
    @Test fun normalizationRejectsBlankDenseAndInvalidMasks() {
        assertNull(QuickDrawRecognizer.input(BooleanArray(96*96),96,96))
        assertNull(QuickDrawRecognizer.input(BooleanArray(96*96){true},96,96))
        assertNull(QuickDrawRecognizer.input(BooleanArray(12),96,96))
    }

    @Test fun normalizationIsTranslationInvariant() {
        fun mask(x0: Int, y0: Int) = BooleanArray(96*96) { i ->
            val x = i%96-x0; val y = i/96-y0
            x in 0..15 && y in 0..15 && (x == 0 || x == 15 || y == 0 || y == 15)
        }
        val a = requireNotNull(QuickDrawRecognizer.input(mask(3,5),96,96))
        val b = requireNotNull(QuickDrawRecognizer.input(mask(50,60),96,96))
        assertEquals(784,a.size)
        assertArrayEquals(a,b,0f)
        assertTrue(a.any { it == 1f })
    }

    @Test fun rankingRejectsAmbiguousOrNonfiniteScores() {
        assertEquals(2, QuickDrawRecognizer.confidentIndex(floatArrayOf(.12f,.05f,.83f)))
        assertNull(QuickDrawRecognizer.confidentIndex(floatArrayOf(.71f,.70f)))
        assertNull(QuickDrawRecognizer.confidentIndex(floatArrayOf(.64f,.1f)))
        assertNull(QuickDrawRecognizer.confidentIndex(floatArrayOf(.90f,Float.NaN)))
        assertNull(QuickDrawRecognizer.confidentIndex(floatArrayOf(.90f)))
    }
}
