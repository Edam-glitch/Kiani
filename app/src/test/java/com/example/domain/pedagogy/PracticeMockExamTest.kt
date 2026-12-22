package com.example.domain.pedagogy

import org.junit.Assert.*
import org.junit.Test

class PracticeMockExamTest {
    @Test fun everyCourseHasThreeDifferentReviewedItems() {
        for (course in PracticeCourse.entries) {
            val exam = PracticeMockExam(course)
            assertEquals(course.id, 3, exam.exercises.map { it.prompt }.distinct().size)
            var results = ""
            for (item in exam.exercises) {
                assertEquals(results, exam.submit(results, ""))
                assertTrue(item.explanation.isNotBlank())
                val answer = if (item is ChoicePracticeExercise)
                    item.options.single { item.evaluate(it.id) == MathAnswer.CORRECT }.id else "0"
                results = exam.submit(results, answer)
            }
            assertEquals(3, results.length)
            assertEquals(results, exam.submit(results, "1"))
        }
    }

    @Test fun rejectsInvalidInputWithoutConsumingAQuestion() {
        val exam = PracticeMockExam(PracticeCourse.EQUATIONS)
        assertEquals("1", exam.submit("", "4"))
        assertEquals("1", exam.submit("1", "abc"))
        assertEquals("10", exam.submit("1", "5"))
        assertEquals("101", exam.submit("10", "-3"))
    }
}
