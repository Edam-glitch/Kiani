package com.example.data.ai

import com.example.ui.components.OfflineLearningLibrary
import org.junit.Assert.*
import org.junit.Test

class LocalGuidedLessonTest {
    @Test fun allPackagedLessonsHaveAnOriginalUngradedActivity() {
        val plans = OfflineLearningLibrary.cards.map { card ->
            val lesson = requireNotNull(OfflineLearningLibrary.open(card.id))
            val plan = requireNotNull(LocalGuidedLesson.open(card.id))
            assertEquals(card.summary, plan.objective)
            assertEquals(lesson.intro, plan.explanation)
            assertEquals(lesson.example, plan.example)
            assertTrue(plan.activity.isNotBlank())
            assertTrue(plan.review.isNotBlank())
            assertFalse(lesson.questions.any { it.prompt == plan.activity })
            plan
        }
        assertEquals(plans.size, plans.map { it.activity }.distinct().size)
        assertEquals(plans.size, plans.map { it.review }.distinct().size)
    }

    @Test fun rejectsUnknownLessons() {
        assertNull(LocalGuidedLesson.open("unknown"))
        assertNull(LocalGuidedLesson.open(""))
    }
}
