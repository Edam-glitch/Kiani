package com.example.data.repository

import com.example.data.model.StudentProfile
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.PracticeCourse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerifiedPracticeEvidenceTest {
    private val profile = StudentProfile(userId = "google-owner", passingGrade = 3.0)

    @Test fun retryKeepsTheSameDocumentAndNeverCreatesRewardFields() {
        val attempt = "12345678-1234-1234-1234-123456789abc"
        val first = VerifiedPracticeEvidence(PracticeCourse.PERCENTAGE, KaleMethod.RECUPERACION, 1, 2, attempt)
        val retry = first.copy()
        assertEquals(first.documentId, retry.documentId)
        assertEquals(first.fields(profile.userId, profile, null), retry.fields(profile.userId, profile, null))
        val fields = first.fields(profile.userId, profile, null)
        assertEquals("verified_percentage", fields["topicId"])
        assertEquals(2.5, fields["grade"])
        assertEquals(false, fields["passed"])
        assertFalse(fields.keys.any { it.contains("coin", ignoreCase = true) || it.contains("reward", ignoreCase = true) })
    }

    @Test fun matchingOrdinaryTopicStillUsesSeparateVerifiedScope() {
        val evidence = VerifiedPracticeEvidence(PracticeCourse.READING, KaleMethod.RECUPERACION, 1, 2,
            "12345678-1234-4234-8234-123456789abc")
        val topic = com.example.data.model.LearningTopic(
            id = "ordinary-reading-topic",
            userId = profile.userId,
            title = "Comprensión lectora",
            subject = "Lengua castellana"
        )
        val fields = evidence.fields(profile.userId, profile, topic)
        assertEquals("verified_reading", fields["topicId"])
        assertEquals("Comprensión lectora", fields["topicTitle"])
    }

    @Test fun perfectVerifiedPracticePassesWithoutInventingWeakConcepts() {
        val evidence = VerifiedPracticeEvidence(PracticeCourse.WATER, KaleMethod.NARRATIVO_MANGA, 2, 2,
            "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee")
        val fields = evidence.fields(profile.userId, profile, null)
        assertEquals(5.0, fields["grade"])
        assertEquals(true, fields["passed"])
        assertTrue((fields["weakConcepts"] as List<*>).isEmpty())
        assertEquals("verified_water_aaaaaaaabbbb4ccc8dddeeeeeeeeeeee", evidence.documentId)
    }

    @Test fun rejectsForeignOwnerInvalidCountsAndInvalidAttempt() {
        val valid = { VerifiedPracticeEvidence(PracticeCourse.READING, KaleMethod.DOMINIO, 0, 2,
            "12345678-1234-4234-8234-123456789abc") }
        assertTrue(runCatching { valid().fields("other", profile, null) }.isFailure)
        assertTrue(runCatching { valid().copy(correct = 3) }.isFailure)
        assertTrue(runCatching { valid().copy(attemptId = "not-a-uuid") }.isFailure)
    }
}
