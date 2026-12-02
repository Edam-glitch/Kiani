package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test

class KnowledgePracticeTest {
    @Test fun allExercisesHaveUniqueConceptsAndRoutesHaveValidSteps() {
        val ids = KianiKnowledgeBase.concepts.map { it.id }.toSet()
        assertEquals(25, KnowledgePractice.exercises.size)
        assertEquals(25, KnowledgePractice.exercises.map { it.conceptId }.distinct().size)
        assertTrue(KnowledgePractice.exercises.all { it.conceptId in ids && it.feedback.isNotBlank() })
        assertEquals(7, KnowledgePractice.routes.size)
        assertEquals(7, KnowledgePractice.routes.map { it.id }.distinct().size)
        assertTrue(KnowledgePractice.routes.all { r -> r.steps.isNotEmpty() &&
            r.steps.distinct().size == r.steps.size && r.steps.all { KnowledgePractice.exercise(it) != null } })
        assertEquals(KnowledgePractice.exercises.map { it.conceptId }.toSet(),
            KnowledgePractice.routes.flatMap { it.steps }.toSet())
    }
    @Test fun resultsRequireCompleteValidAnswersAndIdentifyReview() {
        val route = KnowledgePractice.routes.first()
        val correct = route.steps.associateWith { KnowledgePractice.exercise(it)!!.correct }
        assertNull(KnowledgePractice.evaluate(route, emptyMap()))
        assertNull(KnowledgePractice.evaluate(route, correct + (route.steps.first() to -1)))
        val result = KnowledgePractice.evaluate(route, correct)!!
        assertEquals(route.steps.size, result.correct)
        assertTrue(result.reviewIds.isEmpty())
        val first = route.steps.first()
        val wrong = (correct.getValue(first) + 1) % KnowledgePractice.exercise(first)!!.options.size
        val missed = KnowledgePractice.evaluate(route, correct + (first to wrong))!!
        assertEquals(result.total - 1, missed.correct)
        assertEquals(listOf(first), missed.reviewIds)
    }
}
