package com.example.data.security

import com.example.data.model.EducationLevels
import com.example.data.model.StudentProfile
import com.example.data.repository.GeminiAiRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class RegistrationPolicyTest {
    @Test fun rejectsContactIdentifiersAndSupportsSpanishAliases() {
        assertEquals("Luz Ágil", RegistrationPolicy.nickname("  Luz   Ágil  "))
        for (value in listOf(" ", "x", "a".repeat(37), "Luz@example.com", "Luz-300-123-4567", "3001234567")) {
            assertNull(value, RegistrationPolicy.nickname(value))
        }
    }

    @Test fun coversAllSupportedLevelsAndAgeBounds() {
        assertEquals(9, EducationLevels.labels.size)
        for (grade in EducationLevels.labels.keys) {
            assertEquals(grade, EducationLevels.requireValid(grade))
        }
        assertTrue((10..120).all(RegistrationPolicy::validAge))
        assertFalse(RegistrationPolicy.validAge(9))
        assertFalse(RegistrationPolicy.validAge(121))
        assertEquals(10, RegistrationPolicy.age("10"))
        for (value in listOf("+10", "1a0", "10.0", " 10", "٠١٠")) assertNull(RegistrationPolicy.age(value))
    }

    @Test fun requiresTheCurrentGoogleSessionAndExplicitAdultQaApproval() {
        assertTrue(RegistrationPolicy.allowsRemoteAi(18, "alice", "alice", "google.com", true))
        assertFalse(RegistrationPolicy.allowsRemoteAi(17, "alice", "alice", "google.com", true))
        assertFalse(RegistrationPolicy.allowsRemoteAi(121, "alice", "alice", "google.com", true))
        assertFalse(RegistrationPolicy.allowsRemoteAi(22, "alice", "bob", "google.com", true))
        assertFalse(RegistrationPolicy.allowsRemoteAi(22, "alice", "alice", "password", true))
        assertFalse(RegistrationPolicy.allowsRemoteAi(22, "alice", "alice", "google.com", false))
    }

    @Test fun minorIsRejectedBeforeInitializingFirebaseOrTheModel() = runBlocking {
        val repository = GeminiAiRepository("minor")
        val result = runCatching {
            repository.organizeTopicsIntoPaths("Álgebra", StudentProfile(userId = "minor", age = 17))
        }
        assertEquals("La IA en línea no está habilitada para este perfil.", result.exceptionOrNull()?.message)
    }
}
