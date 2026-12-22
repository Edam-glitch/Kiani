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

    @Test fun retrySkipsCorrectAnswersAndWithholdsFeedbackUntilFinished() {
        val exam = PracticeMockExam(PracticeCourse.EQUATIONS)
        assertEquals("10", exam.retry("10"))
        val retry = exam.retry("010")
        assertEquals("?1?", retry)
        assertNull(exam.feedback(retry, 1))
        assertEquals(retry, exam.submit(retry, "abc"))
        val last = exam.submit(retry, "4")
        assertEquals(2, exam.nextIndex(last))
        assertNull(exam.feedback(last, 0))
        val done = exam.submit(last, "-3")
        assertEquals("111", done)
        assertEquals(done, exam.retry(done))
        assertNotNull(exam.feedback(done, 2))
    }

    @Test fun spokenQuestionsDoNotIncludeFeedback() {
        for (course in PracticeCourse.entries) {
            val exam = PracticeMockExam(course)
            exam.exercises.forEachIndexed { i, item ->
                val spoken = item.narration(null).text
                assertFalse(spoken.contains(item.explanation.forPracticeSpeech()))
                assertNull(exam.feedback("00", i))
                assertTrue(requireNotNull(exam.feedback("000", i)).text.contains(item.explanation.forPracticeSpeech()))
            }
        }
    }
}
