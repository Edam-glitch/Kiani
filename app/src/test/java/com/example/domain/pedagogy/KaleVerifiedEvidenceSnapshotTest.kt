package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KaleVerifiedEvidenceSnapshotTest {
    private val last = KaleVerifiedEvidenceSnapshot("ana", "verified_first_aid", 0, 3)
    private val older = last.copy(topicId = "verified_water", correct = 3)
    private fun latest(vararg attempts: KaleVerifiedEvidenceSnapshot, owner: String = "ana") =
        KaleVerifiedEvidenceSnapshot.latest(owner, attempts.asSequence(), setOf("first_aid", "water"))

    @Test fun newestValidAttemptWinsEvenWithZeroCorrect() {
        assertEquals(last, latest(last, older))
        assertEquals(older, latest(older, last))
    }

    @Test fun skipsInvalidOrForeignRecords() {
        assertEquals(older, latest(last.copy(userId = "otra"), last.copy(topicId = "water"),
            last.copy(topicId = "verified_unknown"), last.copy(correct = -1), last.copy(correct = 4),
            last.copy(total = 0), last.copy(total = 21), older))
    }

    @Test fun noResultForAbsentOrUnidentifiedProfile() {
        assertNull(latest())
        assertNull(latest(last.copy(userId = ""), owner = ""))
        assertNull(latest(last, owner = "otra"))
    }
}
