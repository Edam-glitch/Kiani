package com.example.data.identity

import org.junit.Assert.*
import org.junit.Test

class KianiIdentityTest {
    @Test fun recoverySecretsHave256BitsAndAreDistinct() {
        val secrets = (1..128).map { KianiIdentity.recoverySecret() }
        assertEquals(128, secrets.toSet().size)
        secrets.forEach {
            assertEquals(71, it.length)
            assertEquals(64, KianiIdentity.normalizeRecoverySecret(it)?.length)
        }
    }

    @Test fun recoveryInputAcceptsFormattingButRejectsInvalidSecrets() {
        val raw = "ab".repeat(32)
        assertEquals(raw.uppercase(), KianiIdentity.normalizeRecoverySecret(raw.chunked(8).joinToString(" - ")))
        assertNull(KianiIdentity.normalizeRecoverySecret("A".repeat(63)))
        assertNull(KianiIdentity.normalizeRecoverySecret("G".repeat(64)))
        assertNull(KianiIdentity.normalizeRecoverySecret("A".repeat(65)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidChallengeBeforeAccessingKeystore() {
        KianiIdentity.signChallenge(ByteArray(31))
    }
}
