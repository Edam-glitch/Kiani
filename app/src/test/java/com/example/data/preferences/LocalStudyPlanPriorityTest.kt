package com.example.data.preferences

import com.example.ui.components.OfflineLearningLibrary
import org.junit.Assert.*
import org.junit.Test

class LocalStudyPlanPriorityTest {
    private fun evidence(id: String, day: Int, assisted: Boolean = false, incomplete: Boolean = false): LocalLessonEvidence {
        val count = requireNotNull(OfflineLearningLibrary.open(id)).questions.size
        val correct = if (incomplete) count - 1 else count
        return LocalLessonEvidence.record(null, count, correct, count, assisted, day)
    }

    @Test fun demonstratedGapsPrecedeGuidedAndSpacedReview() {
        val progress = GuestProgress(completed = setOf("fractions", "main-idea", "ecosystem", "budget"),
            lessonEvidence = mapOf(
                "fractions" to evidence("fractions", 9, incomplete = true),
                "main-idea" to evidence("main-idea", 8, assisted = true),
                "ecosystem" to evidence("ecosystem", 1)))
        assertEquals(listOf("fractions", "main-idea", "budget", "ecosystem"),
            LocalStudyPlan.due(progress, 10).map { it.id })
    }

    @Test fun reviewOnlyDoesNotSuggestAnUnseenLesson() {
        val progress = GuestProgress()
        assertNull(LocalStudyPlan.nextReview(progress, 10))
        assertTrue(LocalStudyPlan.tutorAnswer(progress, "¿Qué debo repasar?", 10)!!.contains("no tienes repasos pendientes"))
        assertNotNull(LocalStudyPlan.next(progress, 10))
        assertTrue(LocalStudyPlan.tutorAnswer(progress, "¿Qué estudio hoy?", 10)!!.contains("Siguiente clase"))
    }

    @Test fun alternatesStudyButPreservesExplicitReview() {
        val progress = GuestProgress(completed = setOf("fractions"),
            lessonEvidence = mapOf("fractions" to evidence("fractions", 10, incomplete = true)))
        assertEquals("fractions", LocalStudyPlan.nextReview(progress, 10)?.id)
        assertNotEquals("fractions", LocalStudyPlan.next(progress, 10)?.id)
        assertTrue(LocalStudyPlan.tutorAnswer(progress, "¿Qué debo repasar?", 10)!!.contains("Repaso recomendado"))
    }
}
