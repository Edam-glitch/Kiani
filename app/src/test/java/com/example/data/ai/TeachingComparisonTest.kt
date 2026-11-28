package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test

class TeachingComparisonTest {
    private val theory = TeachingComparison.Method.THEORY_FIRST
    private val example = TeachingComparison.Method.EXAMPLE_FIRST

    @Test fun countsOnlyDifferentUnassistedDelayedVariant() {
        val pending = TeachingComparison.update(emptyMap(), example, true, true, 0, 100)
        assertNull(pending.getValue(example).delayedCorrect)
        assertTrue(TeachingComparison.update(pending, null, false, true, 1, 100).isEmpty())
        assertTrue(TeachingComparison.update(pending, null, false, true, 0, 102).isEmpty())
        assertTrue(TeachingComparison.update(pending, null, false, true, 1, 131).isEmpty())
        val newHelp = TeachingComparison.update(pending, theory, true, true, 1, 102)
        assertFalse(example in newHelp)
        assertNull(newHelp.getValue(theory).delayedCorrect)
        assertEquals(true, TeachingComparison.update(pending, null, false, true, 1, 102).getValue(example).delayedCorrect)
        assertEquals(false, TeachingComparison.update(pending, null, false, false, 1, 102).getValue(example).delayedCorrect)
    }

    @Test fun waitsForEvidenceAndComparesWithinSubject() {
        fun evidence() = KnowledgeProgress.Evidence(4, 3, true, teachingTrials = mapOf(
            theory to TeachingComparison.Trial(theory, 100, 0, true, false),
            example to TeachingComparison.Trial(example, 102, 0, true, true)
        ))
        val one = mapOf("math-place" to evidence())
        assertNull(TeachingComparison.preferred("Matemáticas", one))
        val three = one + mapOf("math-area" to evidence(), "math-derivative" to evidence())
        assertEquals(example, TeachingComparison.preferred("Matemáticas", three))
        assertNull(TeachingComparison.preferred("Derecho", three))
        assertEquals(example, TeachingComparison.choose("uni-integral", "Matemáticas", three, theory))
    }

    @Test fun priorPreferenceIsInitialNotPermanent() {
        assertEquals(theory, TeachingComparison.choose("math-place", "Matemáticas", emptyMap(), theory))
        val p = KnowledgeProgress().record("math-place", 2, 0, 100, assisted = true, method = theory)
        val next = p.record("math-place", 2, 1, 102)
        assertEquals(true, next.concepts.getValue("math-place").teachingTrials.getValue(theory).delayedCorrect)
        assertEquals(example, TeachingComparison.choose("math-place", "Matemáticas", next.concepts, theory))
    }
}
