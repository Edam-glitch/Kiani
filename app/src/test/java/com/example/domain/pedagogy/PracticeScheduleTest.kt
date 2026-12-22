package com.example.domain.pedagogy

import org.junit.Assert.*
import org.junit.Test

class PracticeScheduleTest {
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
}
