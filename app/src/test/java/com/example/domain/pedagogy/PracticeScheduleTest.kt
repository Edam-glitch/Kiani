package com.example.domain.pedagogy

import org.junit.Assert.*
import org.junit.Test

class PracticeScheduleTest {
    @Test fun restoredCalendarOrdersOverdueAndFutureCoursesWithoutRepeatingHistory() {
        val owner = "ana:grade:primaria"
        val stored = mapOf(
            PracticeSchedule.dueKey(PracticeCourse.WATER, owner) to 10L,
            PracticeSchedule.dueKey(PracticeCourse.EQUATIONS, owner) to 10L,
            PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, owner) to 15L,
            PracticeSchedule.dueKey(PracticeCourse.SAVINGS, owner) to 8L,
            PracticeSchedule.dueKey(PracticeCourse.BUDGET, owner) to 5L,
            PracticeSchedule.dueKey(PracticeCourse.FIRST_AID, owner) to "1",
            PracticeSchedule.dueKey(PracticeCourse.READING, "ana:grade:secundaria") to 1L
        )
        val shown = setOf(PracticeCourse.BUDGET.id)
        val calendar = PracticeSchedule.calendar(owner, stored, shown)
        assertEquals(listOf(8L, 10L, 10L, 15L), calendar.map { it.date })
        val due = listOf(PracticeCourse.SAVINGS, PracticeCourse.EQUATIONS, PracticeCourse.WATER)
        assertEquals(due + PracticeCourse.PERCENTAGE, calendar.map { it.course })
        assertEquals(due, PracticeSchedule.dueCourses(owner, stored, 10L, shown))
        assertEquals(due.drop(1), PracticeSchedule.nextReview(owner, stored, 9L)?.courses)
    }

    @Test fun regularPracticeCannotConsumeAReviewThatBecameDueWhileOpen() {
        for (level in 0..2) for (mastered in listOf(false, true)) {
            val previous = MathReview(20001L, level)
            val sessionLevel = PracticeSchedule.startingLevel(previous.dueDay, level, 20000L)
            assertNull(sessionLevel)
            assertEquals(level, PracticeSchedule.startingLevel(previous.dueDay, level, 20001L))
            for (finish in listOf(20001L, 20003L)) {
                val kept = PracticeSchedule.afterPractice(previous, sessionLevel, finish, mastered)
                assertEquals(previous, kept)
                val dates = mapOf(PracticeSchedule.dueKey(PracticeCourse.BUDGET, "ana") to kept?.dueDay)
                assertEquals(listOf(PracticeCourse.BUDGET),
                    PracticeSchedule.homeReviews("ana", dates, finish, emptySet()).pending)
            }
        }
    }

    @Test fun scheduledPracticeUsesCompletionDayAndRecognizesLevelZero() {
        val due = MathReview(20000L, 0)
        assertEquals(MathReview(20004L, 1), PracticeSchedule.afterPractice(due, 0, 20001L, true))
        assertEquals(MathReview(20002L, 0), PracticeSchedule.afterPractice(due, 0, 20001L, false))
        assertEquals(MathReview(20002L, 0), PracticeSchedule.afterPractice(null, null, 20001L, true))
        assertNull(PracticeSchedule.afterPractice(null, null, 20001L, false))
    }

    @Test fun midnightMovesFutureReviewsToHomeWithoutDuplicatingCards() {
        val midnight = 20001L * 86_400_000L
        assertEquals(1L, PracticeSchedule.millisUntilNextDay(midnight - 1))
        assertEquals(86_400_000L, PracticeSchedule.millisUntilNextDay(midnight))
        assertEquals(86_399_999L, PracticeSchedule.millisUntilNextDay(midnight + 1))
        val courses = listOf(PracticeCourse.BUDGET, PracticeCourse.SAVINGS)
        val dates = courses.associate { PracticeSchedule.dueKey(it, "ana") to 20001L }
        val cards = setOf(PracticeCourse.BUDGET.id)
        assertEquals(PracticeSchedule.HomeReviews(emptySet(), emptyList()),
            PracticeSchedule.homeReviews("ana", dates, 20000L, cards))
        assertEquals(PracticeSchedule.HomeReviews(setOf(PracticeCourse.BUDGET), listOf(PracticeCourse.SAVINGS)),
            PracticeSchedule.homeReviews("ana", dates, 20001L, cards))
    }

    @Test fun financeCoursesShareTheNextDateThenMoveToPendingTogether() {
        val finance = listOf(PracticeCourse.BUDGET, PracticeCourse.SAVINGS)
        val stored = mapOf(
            PracticeSchedule.dueKey(PracticeCourse.BUDGET, "ana") to 12L,
            PracticeSchedule.dueKey(PracticeCourse.SAVINGS, "ana") to 12L,
            PracticeSchedule.dueKey(PracticeCourse.WATER, "ana") to 15L,
            PracticeSchedule.dueKey(PracticeCourse.FIRST_AID, "ana") to Long.MAX_VALUE,
            PracticeSchedule.dueKey(PracticeCourse.BUDGET, "luz") to 11L
        )
        assertNull(PracticeSchedule.laterNotice("ana", PracticeCourse.BUDGET, stored, 10L, 12L))
        assertNull(PracticeSchedule.laterNotice("ana", PracticeCourse.FIRST_AID, stored, 10L, 12L))
        assertEquals(PracticeSchedule.notice(15L, 10L),
            PracticeSchedule.laterNotice("ana", PracticeCourse.WATER, stored, 10L, 12L))
        assertNull(PracticeSchedule.laterNotice("ana", PracticeCourse.WATER, stored, 12L, 15L))
        assertEquals(PracticeSchedule.UpcomingReview(12L, finance), PracticeSchedule.nextReview("ana", stored, 10L))
        assertEquals(finance, PracticeSchedule.dueCourses("ana", stored, 12L, emptySet()))
        assertEquals(PracticeSchedule.UpcomingReview(15L, listOf(PracticeCourse.WATER)),
            PracticeSchedule.nextReview("ana", stored, 12L))
        assertNull(PracticeSchedule.nextReview("ana", stored, 15L))
        assertNull(PracticeSchedule.nextReview("", stored, 10L))
    }

    @Test fun explicitTopicReviewCanOpenEarlyButStaleRemindersCannot() {
        for (due in listOf(0L, 9L, 10L, 11L)) {
            assertTrue(PracticeEntry.TOPIC_REVIEW.opensReader(due, 10L))
            assertFalse(PracticeEntry.PRACTICE.opensReader(due, 10L))
            assertEquals(due in 1L..10L, PracticeEntry.REMINDER.opensReader(due, 10L))
            assertEquals(due in 1L..10L, PracticeEntry.WATER_CYCLE_REMINDER.opensReader(due, 10L))
        }
    }

    @Test fun recallStartsOnTheDueDayAndIgnoresInvalidDates() {
        for (due in listOf(-1L, 0L, 101L, Long.MAX_VALUE)) assertFalse(PracticeSchedule.isDue(due, 100L))
        assertTrue(PracticeSchedule.isDue(100L, 100L))
        assertTrue(PracticeSchedule.isDue(99L, 100L))
    }

    @Test fun perfectReviewKeepsTheExistingDateUntilDue() {
        val first = requireNotNull(VerifiedMathTutor.nextReview(null, 20000, true))
        assertEquals(20001L, first.dueDay)
        assertEquals(first, VerifiedMathTutor.nextReview(first, 20000, true))
        assertTrue(PracticeSchedule.notice(first.dueDay, 20000)!!.startsWith("Próximo repaso sugerido: "))
        assertEquals("Tu repaso está disponible.", PracticeSchedule.notice(first.dueDay, 20001))
        assertEquals("Tu repaso está disponible.", PracticeSchedule.notice(first.dueDay, 20002))
    }

    @Test fun missingOrMalformedDatesDoNotCreateReminders() {
        for (value in listOf(null, "20001", -1L, 0L, Long.MAX_VALUE, true)) {
            assertNull(PracticeSchedule.notice(PracticeSchedule.day(value), 20000))
        }
    }

    @Test fun completingOverdueReviewReplacesOnlyThatReminder() {
        val key = PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, "ana")
        val stored = mutableMapOf(key to 9L, PracticeSchedule.dueKey(PracticeCourse.WATER, "ana") to 10L)
        for (bad in listOf(null, -1, 3, Int.MAX_VALUE, "2", 2L)) {
            assertEquals(0, PracticeSchedule.level(bad))
        }
        for (level in 0..2) {
            val previous = MathReview(9L, PracticeSchedule.level(level))
            val next = requireNotNull(VerifiedMathTutor.nextReview(previous, 10L, true))
            assertEquals(if (level == 0) 13L else 17L, next.dueDay)
            stored[key] = next.dueDay
            assertEquals(listOf(PracticeCourse.WATER), PracticeSchedule.dueCourses("ana", stored, 10L, emptySet()))
            assertEquals(listOf(PracticeCourse.WATER, PracticeCourse.PERCENTAGE),
                PracticeSchedule.dueCourses("ana", stored, next.dueDay, emptySet()))
        }
    }

    @Test fun missedReviewRestartsSpacingWithoutDelayingImmediateRetry() {
        val next = VerifiedMathTutor.nextReview(MathReview(9L, 2), 10L, false)
        assertEquals(MathReview(11L, 0), next)
        assertEquals(next, VerifiedMathTutor.nextReview(next, 10L, true))
        assertEquals(MathReview(14L, 1), VerifiedMathTutor.nextReview(next, 11L, true))
    }

    @Test fun existingKeysStaySeparateByCourseAndStudent() {
        assertEquals("ana:due", PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, "ana"))
        val keys = listOf("ana", "luz").flatMap { owner ->
            PracticeCourse.entries.map { PracticeSchedule.dueKey(it, owner) }
        }
        assertEquals(keys.size, keys.distinct().size)
    }

    @Test fun pendingReviewsAreOldestFirstAndExcludeVisibleCoursesAndOtherStudents() {
        val stored = mapOf(
            PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, "ana") to 10L,
            PracticeSchedule.dueKey(PracticeCourse.WATER, "ana") to 7L,
            PracticeSchedule.dueKey(PracticeCourse.EQUATIONS, "ana") to 11L,
            PracticeSchedule.dueKey(PracticeCourse.FIRST_AID, "luz") to 1L,
            PracticeSchedule.dueKey(PracticeCourse.FIRST_AID, "ana") to "1"
        )
        assertEquals(listOf(PracticeCourse.WATER, PracticeCourse.PERCENTAGE),
            PracticeSchedule.dueCourses("ana", stored, 10, emptySet()))
        assertTrue(PracticeSchedule.dueCourses("ana", stored, 10, setOf("percent", "water")).isEmpty())
        assertTrue(PracticeSchedule.dueCourses("", stored, 10, emptySet()).isEmpty())
    }

    @Test fun homeShowsEachDueCourseOnceAndMovesItWhenCardsChange() {
        val courses = listOf(PracticeCourse.WATER, PracticeCourse.EQUATIONS, PracticeCourse.FIRST_AID)
        val dates = courses.mapIndexed { i, course ->
            PracticeSchedule.dueKey(course, "ana") to (i + 1L)
        }.toMap()
        val cards = courses.take(2).map { it.id }.toSet()
        val home = PracticeSchedule.homeReviews("ana", dates, 3L, cards)
        assertEquals(courses.take(2).toSet(), home.onCards)
        assertEquals(courses.drop(2), home.pending)
        assertEquals(courses, PracticeSchedule.homeReviews("ana", dates, 3L, emptySet()).pending)
        assertEquals(setOf(courses.first()), PracticeSchedule.homeReviews("ana", dates, 1L, cards).onCards)
        assertTrue(PracticeSchedule.homeReviews("luz", dates, 3L, cards).onCards.isEmpty())
    }
}
