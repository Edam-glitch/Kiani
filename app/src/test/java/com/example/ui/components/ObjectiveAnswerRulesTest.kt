package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class ObjectiveAnswerRulesTest {
    @Test fun incompleteAnswerIsNotCorrect() {
        assertFalse(ObjectiveAnswerRules.matchesText("foto", "fotosíntesis"))
        assertFalse(ObjectiveAnswerRules.matchesText("2", "12"))
        assertFalse(ObjectiveAnswerRules.matchesText("", ""))
        assertTrue(ObjectiveAnswerRules.matchesText("  Fotosíntesis ", "FOTOSÍNTESIS"))
    }

    @Test fun pairCanBeReassignedWithoutDuplicate() {
        val original = mapOf("A" to "1", "B" to "2")
        val next = ObjectiveAnswerRules.link(original, "A", "2")
        assertEquals(mapOf("A" to "2"), next)
        assertFalse(ObjectiveAnswerRules.completeMatches(next, listOf("A" to "1", "B" to "2")))
        assertTrue(ObjectiveAnswerRules.completeMatches(ObjectiveAnswerRules.link(next, "B", "1"), listOf("A" to "1", "B" to "2")))
    }

    @Test fun duplicateSourceOptionsCannotBeCompleted() {
        assertFalse(ObjectiveAnswerRules.completeMatches(mapOf("A" to "1", "B" to "1"), listOf("A" to "1", "B" to "1")))
    }
}
