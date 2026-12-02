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

    @Test fun spacedIntervalsAndIndependentVariants() {
        val id = "math-equation"
        val initial = KnowledgeProgress()
        val first = initial.challenge(id)!!
        val p = initial.record(id, first.exercise.correct, first.variant, 100)
        assertEquals(101L, p.concepts.getValue(id).dueDay)
        assertFalse(p.needsReview(id, 100))
        assertTrue(p.needsReview(id, 101))
        val second = p.challenge(id)!!
        assertEquals(1, second.variant)
        val early = p.record(id, second.exercise.correct, second.variant, 100)
        assertEquals(101L, early.concepts.getValue(id).dueDay)
        val spaced = p.record(id, second.exercise.correct, second.variant, 101)
        assertEquals(104L, spaced.concepts.getValue(id).dueDay)
        assertEquals(setOf(0, 1), spaced.concepts.getValue(id).successfulVariants)
        val third = spaced.challenge(id)!!
        assertEquals(2, third.variant)
        val aided = spaced.record(id, third.exercise.correct, third.variant, 104, assisted = true)
        assertEquals(setOf(0, 1), aided.concepts.getValue(id).successfulVariants)
        assertEquals(2, aided.concepts.getValue(id).stage)
        val wrong = spaced.record(id, (third.exercise.correct + 1) % third.exercise.options.size, third.variant, 104)
        assertTrue(wrong.needsReview(id, 104))
        assertEquals(0, wrong.concepts.getValue(id).stage)
        assertEquals(1, wrong.challenge(id)!!.variant)
    }

    @Test fun foundationalErrorsAndAssistedAnswersDoNotIncreaseDifficulty() {
        val id = "math-equation"
        val q = requireNotNull(KnowledgePractice.exercise(id))
        val wrong = KnowledgeProgress().record(id,(q.correct + 1) % q.options.size,day=100)
        assertEquals(0,wrong.challenge(id)!!.variant)
        val aided = wrong.record(id,q.correct,day=100,assisted=true)
        assertEquals(0,aided.challenge(id)!!.variant)
        val independent = aided.record(id,q.correct,day=101)
        assertEquals(1,independent.challenge(id)!!.variant)
    }

    @Test fun allExistingConceptsHaveAnAlternateExercise() {
        val ids = KnowledgePractice.exercises.map { it.conceptId }.toSet()
        assertEquals(ids, KnowledgeVariants.applied.keys)
        assertEquals(4, KnowledgeVariants.transfer.size)
        assertTrue(KnowledgeVariants.transfer.keys.all { it in ids })
        assertTrue(ids.all { id -> KnowledgeProgress.available(id).map { it.prompt }.distinct().size == KnowledgeProgress.available(id).size })
    }
}
