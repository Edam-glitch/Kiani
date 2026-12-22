package com.example.domain.pedagogy

import org.junit.Assert.*
import org.junit.Test
import com.example.ui.components.OfflineLearningLibrary
import com.example.ui.components.optionalReview

class LessonRecallTest {
    private fun PracticeCourse.lessonRecall(): LessonRecall {
        val id = requireNotNull(optionalReview()).lessonId
        val card = OfflineLearningLibrary.cards.single { it.id == id }
        val lesson = requireNotNull(OfflineLearningLibrary.open(id))
        assertEquals(card, lesson.card)
        assertNotEquals(lesson.example, card.recall.hint)
        assertNotEquals(lesson.intro, card.recall.hint)
        return card.recall
    }

    @Test fun eachCourseHasItsOwnQuestionAndOptionalSpokenHint() {
        val prompts = PracticeCourse.entries.map { it.lessonRecall() }
        assertEquals(prompts.size, prompts.map { it.question }.distinct().size)
        assertEquals(prompts.size, prompts.map { it.hint }.distinct().size)
        for (prompt in prompts) {
            assertTrue(prompt.question.endsWith("?"))
            assertTrue(prompt.hint.isNotBlank())
            assertEquals(prompt.question, prompt.speech(false))
            assertFalse(prompt.speech(false).contains(prompt.hint))
            assertTrue(prompt.speech(true).endsWith(prompt.hint))
        }
    }

    @Test fun linkedReviewsAskAboutTheLessonTopic() {
        assertTrue(PracticeCourse.WATER.lessonRecall().question.contains("energía"))
        assertTrue(PracticeCourse.PERCENTAGE.lessonRecall().question.contains("fracciones"))
    }
}
