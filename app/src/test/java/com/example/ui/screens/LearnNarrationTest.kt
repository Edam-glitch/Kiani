package com.example.ui.screens

import org.junit.Assert.*
import org.junit.Test

class LearnNarrationTest {
    @Test fun courseAndEntryStayWithTheirStudentAndGrade() {
        for (value in listOf("water", "REMINDER", "TOPIC_REVIEW")) {
            val saved = listOf("ana", "10", value)
            assertEquals(value, restoredLearnValue(saved, "ana", "10"))
            assertNull(restoredLearnValue(saved, "ana", "11"))
            assertNull(restoredLearnValue(saved, "luz", "10"))
            assertNull(restoredLearnValue(value, "ana", "10"))
        }
    }

    @Test fun libraryDoesNotReopenAcrossGradesOrStudents() {
        val saved = listOf("ana", "10", true)
        assertEquals(true, restoredLearnValue(saved, "ana", "10"))
        assertNull(restoredLearnValue(saved, "ana", "11"))
        assertNull(restoredLearnValue(saved, "luz", "10"))
        assertNull(restoredLearnValue(true, "ana", "10"))
    }

    @Test fun restoresOnlyForMatchingStudentAndGrade() {
        for (speed in listOf(.8f, .95f, 1.15f)) {
            val saved = listOf("ana", "10", speed)
            assertEquals(speed, restoredNarrationSpeed(saved, "ana", "10"))
            assertNull(restoredNarrationSpeed(saved, "luz", "10"))
            assertNull(restoredNarrationSpeed(saved, "ana", "11"))
        }
    }

    @Test fun ignoresIncompleteOrUnsupportedSettings() {
        assertNull(restoredNarrationSpeed(1.15f, "ana", "10"))
        assertNull(restoredNarrationSpeed(listOf("ana", "10"), "ana", "10"))
        for (invalid in listOf(null, "1", Float.NaN, 0f, 2f)) {
            assertNull(restoredNarrationSpeed(listOf("ana", "10", invalid), "ana", "10"))
        }
    }
}
