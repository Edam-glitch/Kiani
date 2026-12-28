package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VerifiedMathTutorTest {
    @Test fun evaluatesNumericAnswersUsingExactArithmetic() {
        val exercise = PercentageExercise(base = 35, percent = 17)
        assertEquals("5,95", exercise.expectedText)
        assertEquals(MathAnswer.CORRECT, exercise.evaluate("5,95"))
        assertEquals(MathAnswer.CORRECT, exercise.evaluate("5.95"))
        assertEquals(MathAnswer.INCORRECT, exercise.evaluate("5,94"))
        listOf("", "5.950", "5,95 COP", "NaN", "5e0", "5,95 6").forEach {
            assertEquals(MathAnswer.INVALID, exercise.evaluate(it))
        }
        val remaining = PercentageExercise(base = 80, percent = 25, remaining = true)
        assertEquals("60", remaining.expectedText)
        assertEquals(MathAnswer.CORRECT, remaining.evaluate("60.00"))
        assertEquals(MathAnswer.INCORRECT, remaining.evaluate("20"))
    }

    @Test fun discountHintDistinguishesTheFinalPriceAndTheHalfPriceCase() {
        val item = VerifiedMathTutor.nextExercise(true)
        assertEquals(true, item.answeredWithDiscount("18,00"))
        assertEquals(false, item.answeredWithDiscount("102"))
        assertEquals(false, item.answeredWithDiscount("12"))
        assertEquals(false, PercentageExercise(120, 50, true).answeredWithDiscount("60"))
        assertEquals(false, VerifiedMathTutor.nextExercise(false).answeredWithDiscount("10"))
    }

    @Test fun adaptsTheNextExerciseToDemonstratedUnderstanding() {
        assertNotEquals(VerifiedMathTutor.nextExercise(false), VerifiedMathTutor.nextExercise(true))
        assertEquals(false, VerifiedMathTutor.nextExercise(false).remaining)
        assertEquals(true, VerifiedMathTutor.nextExercise(true).remaining)
    }

    @Test fun everyExistingStrategyHasADistinctWorkedOpening() {
        val openings = PedagogicalStrategy.entries.map(VerifiedMathTutor::opening)
        assertEquals(15, openings.toSet().size)
        assertEquals(15, openings.count { it.instruction.isNotBlank() })
    }

    @Test fun spacedReviewUsesNewNumbersAtEachScheduledInterval() {
        val prompts = listOf(null, 0, 1, 2).map(VerifiedMathTutor::firstExercise).map { it.prompt }
        assertEquals(4, prompts.toSet().size)
    }

    @Test fun reviewIntervalsAdvanceOnlyWhenDueAndResetAfterAMiss() {
        val initial = VerifiedMathTutor.nextReview(null, today = 20, mastered = true)
        assertEquals(MathReview(dueDay = 21, level = 0), initial)
        assertEquals(initial, VerifiedMathTutor.nextReview(initial, today = 20, mastered = true))
        val repeated = VerifiedMathTutor.nextReview(initial, today = 21, mastered = true)
        assertEquals(MathReview(dueDay = 24, level = 1), repeated)
        assertEquals(MathReview(dueDay = 22, level = 0), VerifiedMathTutor.nextReview(repeated, today = 21, mastered = false))
        assertNull(VerifiedMathTutor.nextReview(null, today = 20, mastered = false))
    }
}
