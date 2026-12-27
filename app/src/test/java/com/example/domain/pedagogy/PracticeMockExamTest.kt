package com.example.domain.pedagogy

import org.junit.Assert.*
import org.junit.Test

class PracticeMockExamTest {
    @Test fun numericDraftKeepsPartialInputWithinGradingLimits() {
        for (value in listOf("-", "-3,", "0.", "-1234567,89", "1234567.89")) {
            assertEquals(value, safeNumericDraft(value))
        }
        for (value in listOf("12345678", "-0.123", "1,2.3", "+5", "Ana")) {
            assertEquals("", safeNumericDraft(value))
        }
    }

    @Test fun guidanceReflectsOnlyCompletedAttempts() {
        val exam = PracticeMockExam(PracticeCourse.PERCENTAGE)
        for (state in listOf("", "01", "10x", exam.retry("110"))) assertNull(exam.guidance(state))
        for ((state, method) in listOf(
            "000" to KaleMethod.DOMINIO, "010" to KaleMethod.DOMINIO,
            "110" to KaleMethod.RECUPERACION, "111" to KaleMethod.ESPACIADA
        )) {
            assertEquals(method, exam.recommendedMethod(state))
            assertTrue(requireNotNull(exam.guidance(state)).contains(method.label))
        }
    }

    @Test fun filteredReviewKeepsQuestionNumbersAndReadsThePromptOnlyAfterCompletion() {
        for (course in PracticeCourse.entries) {
            val exam = PracticeMockExam(course)
            for (partial in listOf("", "01", "1?1", "10x")) {
                assertTrue(exam.reviewIndices(partial, false).isEmpty())
                assertTrue(exam.reviewIndices(partial, true).isEmpty())
            }
            assertEquals(listOf(0, 2), exam.reviewIndices("010", true))
            assertEquals(listOf(0, 1, 2), exam.reviewIndices("010", false))
            assertTrue(exam.reviewIndices("111", true).isEmpty())
            exam.exercises.forEachIndexed { i, item ->
                val spoken = requireNotNull(exam.feedback("010", i)).text
                assertTrue(spoken.startsWith(item.prompt.forPracticeSpeech()))
                assertTrue(spoken.endsWith(item.explanation.forPracticeSpeech()))
            }
        }
    }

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

    @Test fun retryRestoresOnlySequentialMissesAndKeepsTheInitialScore() {
        val exam = PracticeMockExam(PracticeCourse.EQUATIONS)
        assertNull(MockProgress.restore(exam, listOf("?10", "010", "")))
        for (state in listOf("?1?", "01?", "11?", "110", "111")) {
            val progress = MockProgress(state, "010")
            val restored = requireNotNull(MockProgress.restore(exam, progress.save(exam)))
            assertEquals(progress, restored)
            assertEquals(exam.reviewIndices(state, true), exam.reviewIndices(restored.results, true))
        }
    }

    @Test fun restoresNumericDraftAndRetryWithoutSavingArbitraryInput() {
        val exam = PracticeMockExam(PracticeCourse.EQUATIONS)
        val draft = MockProgress("11?", "010", "-3,")
        assertEquals(draft, MockProgress.restore(exam, draft.save(exam)))
        for (text in listOf("nombre", "123456789", "a@b.org")) {
            assertEquals("", draft.copy(answer = text).save(exam).last())
        }
        assertNull(MockProgress.restore(exam, listOf("?0?", "010", "")))
        assertNull(MockProgress.restore(exam, listOf("1?", "", "4")))
        assertNull(MockProgress.restore(exam, listOf("111", "", "5")))
    }

    @Test fun onlyExistingChoicesCanBeRestored() {
        val exam = PracticeMockExam(PracticeCourse.WATER)
        val draft = MockProgress("0", "", "2")
        assertEquals(draft, MockProgress.restore(exam, draft.save(exam)))
        assertNull(MockProgress.restore(exam, listOf("0", "", "99")))
    }
}
