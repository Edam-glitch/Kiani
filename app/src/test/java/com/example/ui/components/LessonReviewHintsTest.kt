package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class LessonReviewHintsTest {
    @Test fun onlyPendingQuestionsReceiveAdvice() {
        for (card in OfflineLearningLibrary.cards) {
            val lesson = requireNotNull(OfflineLearningLibrary.open(card.id))
            assertNull(lesson.reviewAdvice(intArrayOf()))
            val all = lesson.reviewAdvice(intArrayOf(2, 0, 1, 2))
            val hints = lesson.questions.map { requireNotNull(it.reviewHint) }
            assertEquals(3, hints.distinct().size)
            assertEquals(hints.mapIndexed { i, hint -> "Reto ${i + 1}. $hint" }.joinToString(" "), all)
            assertEquals("Reto 2. ${hints[1]}", lesson.reviewAdvice(intArrayOf(-1, 1, 99)))
        }
    }
}
