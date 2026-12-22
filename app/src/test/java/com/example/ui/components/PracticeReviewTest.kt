package com.example.ui.components

import com.example.domain.pedagogy.PracticeCourse
import org.junit.Assert.*
import org.junit.Test

class PracticeReviewTest {
    @Test fun reviewsUseExistingLessonsOnlyForMatchingCourses() {
        val expected = mapOf(
            PracticeCourse.READING to "main-idea",
            PracticeCourse.PERCENTAGE to "fractions",
            PracticeCourse.EQUATIONS to "equations",
            PracticeCourse.SAVINGS to "savings",
            PracticeCourse.DIGITAL_SAFETY to "digital_safety",
            PracticeCourse.BUDGET to "budget",
            PracticeCourse.CITIZENSHIP to "citizenship",
            PracticeCourse.FIRST_AID to "first_aid",
            PracticeCourse.PROBLEM_SOLVING to "problem_solving",
            PracticeCourse.WATER to "ecosystem"
        )
        assertEquals(PracticeCourse.entries.toSet(), expected.keys)
        assertEquals(OfflineLearningLibrary.cards.map { it.id }.toSet(), expected.values.toSet())
        assertNull(practiceForLesson("unknown"))
        assertNull(practiceForLesson("percent"))
        for ((course, lessonId) in expected) assertEquals(course, practiceForLesson(lessonId))
        for (course in PracticeCourse.entries) {
            val review = course.optionalReview()
            assertEquals(expected[course], review?.lessonId)
            if (review != null) {
                val lesson = requireNotNull(OfflineLearningLibrary.open(review.lessonId))
                assertEquals(3, lesson.questions.size)
                assertTrue(review.button.contains("sin calificación"))
            }
        }
    }
}
