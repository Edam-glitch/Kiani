package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class VerifiedPracticeCatalogTest {
    @Test fun solvesSignedEquationsFromTheCoefficients() {
        val exercise = LinearEquationExercise(coefficient = 3, offset = 5, target = -7)
        assertEquals(MathAnswer.CORRECT, exercise.evaluate("-4"))
        assertEquals(MathAnswer.INCORRECT, exercise.evaluate("4"))
        assertEquals(MathAnswer.INVALID, exercise.evaluate("-4; 4"))
    }

    @Test fun evaluatesEveryReviewedChoiceAndRejectsUnknownAnswers() {
        for (course in listOf(PracticeCourse.WATER, PracticeCourse.READING)) {
            val exercises = (listOf(null, 0, 1, 2).map(course::first) +
                listOf(false, true).map(course::next)).map { it as ChoicePracticeExercise }
            exercises.forEach { exercise ->
                assertEquals(1, exercise.options.count { exercise.evaluate(it.id) == MathAnswer.CORRECT })
                assertEquals(MathAnswer.INVALID, exercise.evaluate("unexpected"))
            }
            assertEquals(4, exercises.take(4).map { it.prompt }.distinct().size)
            assertNotEquals(course.next(false).prompt, course.next(true).prompt)
        }
    }

    @Test fun keepsTheExistingPercentageReviewKeysAndIsolatesNewCourses() {
        assertEquals("learner", PracticeCourse.PERCENTAGE.progressScope("learner"))
        assertNotEquals(PracticeCourse.READING.progressScope("learner"), PracticeCourse.WATER.progressScope("learner"))
        assertNotEquals(PracticeCourse.WATER.progressScope("a"), PracticeCourse.WATER.progressScope("b"))
    }
}
