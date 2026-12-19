package com.example

import com.example.data.model.EducationLevels
import com.example.data.model.StudentProfile
import org.junit.Assert.*
import org.junit.Test

class EducationLevelsTest {
    @Test fun allEducationLevelsRoundTripWithoutDefaultingToGradeTen() {
        assertEquals(9, EducationLevels.labels.size)
        EducationLevels.labels.forEach { (key, label) ->
            assertEquals(key, EducationLevels.requireValid(key))
            assertEquals(label, StudentProfile(grade = key).gradeLabel)
        }
    }

    @Test fun unknownLevelsAreRejectedInsteadOfSilentlyRewritten() {
        assertThrows(IllegalArgumentException::class.java) { EducationLevels.requireValid("invalid") }
        assertEquals("Nivel no especificado", EducationLevels.label("invalid"))
    }

    @Test fun ageContractIncludesAdultsAndPreservesMinimumAge() {
        assertTrue(42 in EducationLevels.MIN_AGE..EducationLevels.MAX_AGE)
        assertEquals(10, EducationLevels.MIN_AGE)
        assertEquals(120, EducationLevels.MAX_AGE)
    }
}
