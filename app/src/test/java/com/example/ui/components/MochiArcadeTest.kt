package com.example.ui.components

import org.junit.Assert.*
import com.example.domain.pedagogy.PracticeCourse
import org.junit.Test

class MochiArcadeTest {
    @Test fun gameReasonsIdentifyTheActivityAndPrioritizeTheThirdChallenge() {
        for (game in MochiArcade.Game.entries) {
            val reason = MochiArcade.gameReason(game, listOf(1, 3))
            assertTrue(reason.contains("reto 3"))
            assertTrue(reason.contains(game.description))
            assertTrue(MochiArcade.gameReason(game, listOf(2)).contains("reto 2"))
            assertTrue(MochiArcade.gameReason(game, emptyList()).contains("con acierto"))
        }
    }

    @Test fun lifeSkillsUseCurrentMistakesAndRespectUnlocks() {
        for (course in listOf(PracticeCourse.FIRST_AID, PracticeCourse.CITIZENSHIP,
            PracticeCourse.DIGITAL_SAFETY, PracticeCourse.BUDGET, PracticeCourse.SAVINGS)) {
            assertNull(MochiArcade.practiceGame(course, 8, 5, emptyList()))
            assertEquals(MochiArcade.Game.MEMORY, MochiArcade.practiceGame(course, 0, 1, listOf(3)))
            assertEquals(MochiArcade.Game.LOGIC, MochiArcade.practiceGame(course, 8, 1, listOf(1, 3)))
        }
        assertEquals(MochiArcade.Game.PATTERN, MochiArcade.practiceGame(PracticeCourse.BUDGET, 3, 1, listOf(2)))
        assertEquals(MochiArcade.Game.MEMORY, MochiArcade.practiceGame(PracticeCourse.FIRST_AID, 8, 5, listOf(1)))
    }

    @Test fun resultsRespectArcadeMilestonesAndTopic() {
        for (course in PracticeCourse.entries) assertNull(MochiArcade.practiceGame(course, 0, 1))
        assertNull(MochiArcade.practiceGame(PracticeCourse.WATER, 1, 1))
        assertEquals(MochiArcade.Game.COLOR_SORT, MochiArcade.practiceGame(PracticeCourse.WATER, 2, 1))
        assertEquals(MochiArcade.Game.COLOR_SORT, MochiArcade.practiceGame(PracticeCourse.WATER, 0, 2))
        assertEquals(MochiArcade.Game.EXPEDITION, MochiArcade.practiceGame(PracticeCourse.WATER, 0, 4))
        assertEquals(MochiArcade.Game.EXPEDITION, MochiArcade.practiceGame(PracticeCourse.WATER, 5, 1))
        assertEquals(MochiArcade.Game.PATTERN, MochiArcade.practiceGame(PracticeCourse.EQUATIONS, 0, 3))
        assertEquals(MochiArcade.Game.PATTERN, MochiArcade.practiceGame(PracticeCourse.PERCENTAGE, 3, 1))
        assertEquals(MochiArcade.Game.LOGIC, MochiArcade.practiceGame(PracticeCourse.PROBLEM_SOLVING, 8, 1))
        assertNull(MochiArcade.practiceGame(PracticeCourse.FIRST_AID, 20, 10))
    }

    @Test fun milestonesUnlockWithoutTimeOrPurchases() {
        assertTrue(MochiArcade.unlocked(MochiArcade.Game.MEMORY, 0, 1))
        assertFalse(MochiArcade.unlocked(MochiArcade.Game.PATTERN, 2, 2))
        assertTrue(MochiArcade.unlocked(MochiArcade.Game.PATTERN, 3, 1))
        assertTrue(MochiArcade.unlocked(MochiArcade.Game.PATTERN, 0, 3))
        assertFalse(MochiArcade.unlocked(MochiArcade.Game.LOGIC, 7, 4))
        assertTrue(MochiArcade.unlocked(MochiArcade.Game.LOGIC, 8, 1))
        assertTrue(MochiArcade.unlocked(MochiArcade.Game.LOGIC, 0, 5))
    }
    @Test fun deckHasExactlySixPairs() {
        repeat(10) {
            val deck = MochiArcade.deck()
            assertEquals(12, deck.size)
            assertEquals((0..5).toSet(), deck.toSet())
            assertTrue(deck.groupingBy { it }.eachCount().values.all { it == 2 })
        }
    }
    @Test fun challengesHaveValidKeysAndFeedback() {
        for (game in listOf(MochiArcade.Game.PATTERN, MochiArcade.Game.LOGIC)) {
            val challenges = MochiArcade.challenges(game)
            assertEquals(3, challenges.size)
            assertTrue(challenges.all { it.answer in it.options.indices && it.options.distinct().size == it.options.size && it.explanation.isNotBlank() })
        }
    }

    @Test fun memoryRestoresPendingMismatchAndCompletedPairs() {
        val run = MemoryRun((0..5).toList() + (0..5).toList())
        val pending = run.reveal(0).reveal(6).reveal(1).reveal(2)
        val restored = requireNotNull(MemoryRun.restore(pending.save()))
        assertEquals(pending, restored.reveal(3))
        assertEquals(setOf(0, 6, 1, 7), restored.hide().reveal(1).reveal(7).matched)
        assertEquals(run.reveal(3), MemoryRun.restore(run.reveal(3).save()))
    }

    @Test fun memoryRejectsPartialPairsAndInvalidSelections() {
        val run = MemoryRun((0..5).toList() + (0..5).toList())
        assertNull(MemoryRun.restore(run.save() + 1))
        assertNull(MemoryRun.restore(run.copy(first = 0, second = 6).save()))
        assertNull(MemoryRun.restore(run.copy(first = 12).save()))
        assertNull(MemoryRun.restore(run.reveal(1).reveal(7).copy(first = 1).save()))
        assertNull(MemoryRun.restore(IntArray(14)))
    }

    @Test fun pausedFeedbackCountsEachAnswerOnce() {
        for (game in listOf(MochiArcade.Game.PATTERN, MochiArcade.Game.LOGIC)) {
            val questions = MochiArcade.challenges(game)
            var run = ReasoningRun()
            for (question in questions) {
                val feedback = run.copy(selected = question.answer).advance()
                val restored = requireNotNull(ReasoningRun.restore(game, feedback.save()))
                assertEquals(feedback, restored)
                run = restored.advance()
                assertEquals(run, run.advance())
            }
            assertEquals(questions.size, run.score(questions))
            assertEquals(run, ReasoningRun.restore(game, run.save()))
            assertNull(ReasoningRun.restore(game, run.copy(selected = 0).save()))
            assertNull(ReasoningRun.restore(game, intArrayOf(-1, 1)))
            assertNull(ReasoningRun.restore(game, intArrayOf(-1, 0, 99)))
        }
    }

    @Test fun resumeLabelDistinguishesSelectionFeedbackAndFinalScore() {
        val game = MochiArcade.Game.PATTERN
        val selected = ReasoningRun(listOf(2), 0)
        assertNull(ReasoningRun().resumeLabel(game))
        assertEquals("Reanudar Laboratorio de patrones · reto 2 de 3", selected.resumeLabel(game))
        assertEquals("Reanudar Laboratorio de patrones · explicación del reto 2 de 3",
            selected.advance().resumeLabel(game))
        assertEquals("Ver resultado de Laboratorio de patrones",
            ReasoningRun(listOf(2, 0, 1)).resumeLabel(game))
    }
}
