package com.example.data.preferences

import org.junit.Assert.*
import org.junit.Test

class LocalAccountSnapshotEncodingTest {
    private val owner = "a".repeat(64)

    @Test fun unicodePayloadRoundTripsWithoutLoss() {
        val payload = """{"name":"Mochi 🌟","lesson":"Fracción","note":"日本語"}"""
        val snapshot = LocalAccountSnapshot.create(owner,payload,1024)
        assertEquals(payload,snapshot.verifiedBytes(owner,1024).toString(Charsets.UTF_8))
        assertFalse(snapshot.toString().contains(payload))
    }

    @Test fun rejectsMalformedSurrogatesOnCreationAndVerification() {
        val valid = LocalAccountSnapshot.create(owner,"?",32)
        for (malformed in listOf("\uD800","\uDC00")) {
            assertTrue(runCatching { LocalAccountSnapshot.create(owner,malformed,32) }.isFailure)
            assertTrue(runCatching { valid.copy(payload = malformed).verifiedBytes(owner,32) }.isFailure)
        }
    }

    @Test fun byteLimitAndOwnerAreCheckedOnBothPaths() {
        val payload = "🌟"
        assertTrue(runCatching { LocalAccountSnapshot.create(owner,payload,3) }.isFailure)
        val snapshot = LocalAccountSnapshot.create(owner,payload,4)
        assertEquals(4,snapshot.verifiedBytes(owner,4).size)
        assertTrue(runCatching { snapshot.verifiedBytes(owner,3) }.isFailure)
        assertTrue(runCatching { snapshot.verifiedBytes("b".repeat(64),4) }.isFailure)
        assertTrue(runCatching { snapshot.copy(checksum = "0".repeat(64)).verifiedBytes(owner,4) }.isFailure)
    }
}
