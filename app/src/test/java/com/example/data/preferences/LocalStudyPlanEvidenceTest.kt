package com.example.data.preferences

import com.example.ui.components.OfflineLearningLibrary
import org.junit.Assert.*
import org.junit.Test

class LocalStudyPlanEvidenceTest {
    @Test fun distinguishesNewGuidedIndependentAndSpacedPractice() {
        val card = OfflineLearningLibrary.cards.first { it.id == "fractions" }
        val initial = GuestProgress()
        val day = 20000
        assertEquals(LocalStudyPlan.ReviewKind.NEW, LocalStudyPlan.status(initial, card, day))
        assertNull(LocalStudyPlan.suggestedFormat(initial, card.id, day))
        val legacy = initial.complete(card.id)
        assertEquals(LocalStudyPlan.ReviewKind.NO_EVIDENCE, LocalStudyPlan.status(legacy, card, day))
        val partial = initial.finishPractice(card.id, 2, 3, false, false, day)
        assertEquals(LocalStudyPlan.ReviewKind.INCOMPLETE, LocalStudyPlan.status(partial, card, day))
        assertEquals("example", LocalStudyPlan.suggestedFormat(partial, card.id, day))
        val guided = partial.finishPractice(card.id, 3, 3, true, false, day)
        assertEquals(LocalStudyPlan.ReviewKind.GUIDED, LocalStudyPlan.status(guided, card, day))
        val independent = guided.finishPractice(card.id, 3, 3, false, false, day)
        assertEquals(LocalStudyPlan.ReviewKind.CURRENT, LocalStudyPlan.status(independent, card, day + 2))
        assertEquals(LocalStudyPlan.ReviewKind.SPACED, LocalStudyPlan.status(independent, card, day + 3))
        assertEquals("recall", LocalStudyPlan.suggestedFormat(independent, card.id, day + 3))
        assertFalse(card in LocalStudyPlan.due(independent, day + 2))
        assertTrue(card in LocalStudyPlan.due(independent, day + 3))
        assertEquals(card, LocalStudyPlan.next(independent, day + 3))
        assertNotEquals(card, LocalStudyPlan.next(partial, day))
    }
}
