package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test

class KnowledgeProgressTest {
    @Test fun adaptsToErrorsAndPreservesCorrectEvidence() {
        val route = KnowledgePractice.routes.first()
        val first = route.steps[0]
        val second = route.steps[1]
        val a = KnowledgePractice.exercise(first)!!
        val b = KnowledgePractice.exercise(second)!!
        val progress = KnowledgeProgress().record(first, a.correct).record(second, (b.correct + 1) % b.options.size)
        assertEquals(listOf(second) + route.steps.drop(2), progress.plan(route))
        assertEquals(route, progress.recommendedRoute())
        assertTrue(progress.needsReview(second))
        val corrected = progress.record(second, b.correct)
        assertEquals(route.steps.drop(2), corrected.plan(route))
        assertEquals(2, corrected.concepts.getValue(second).attempts)
        assertEquals(1, corrected.concepts.getValue(second).correct)
        assertFalse(corrected.needsReview(second))
    }

    @Test fun invalidOrUnansweredConceptsDoNotCreateFailures() {
        val initial = KnowledgeProgress()
        assertEquals(initial, initial.record("unknown", 0))
        assertEquals(initial, initial.record("math-place", -1))
        assertFalse(initial.needsReview("math-place"))
        val complete = KnowledgePractice.exercises.fold(initial) { p, e -> p.record(e.conceptId, e.correct) }
        assertNull(complete.recommendedRoute())
        assertEquals(KnowledgePractice.routes.first().steps, complete.plan(KnowledgePractice.routes.first()))
    }
}
