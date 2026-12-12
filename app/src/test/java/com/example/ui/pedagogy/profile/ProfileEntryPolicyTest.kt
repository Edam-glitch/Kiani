package com.example.ui.pedagogy.profile

import com.example.ui.pedagogy.profile.ProfileDestination.*
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileEntryPolicyTest {
    private val fresh = ProfileEntry(false, false, false, false)
    @Test fun optInAffectsNewAttemptsOnly() {
        assertEquals(CLASSIC, fresh.destination())
        val enabled = fresh.copy(newP1Enabled = true)
        assertEquals(P1_E1, enabled.destination())
        assertEquals(CLASSIC, enabled.copy(legacyInProgress = true).destination())
        assertEquals(P1_E1, fresh.copy(p1InProgress = true, legacyCompleted = true).destination())
        assertEquals(HOME, enabled.copy(legacyCompleted = true).destination())
        assertEquals(HOME, fresh.copy(p1Completed = true).destination())
        assertEquals(P1_E1, enabled.copy(legacyCompleted = true, retakeRequested = true).destination())
    }

    @Test fun unknownConflictingOrUnavailableDraftDoesNotOpenAnotherFormat() {
        val draft = fresh.copy(p1InProgress = true)
        assertEquals(HOLD, draft.copy(legacyInProgress = true).destination())
        assertEquals(HOLD, draft.copy(p1ReaderAvailable = false).destination())
        assertEquals(HOLD, fresh.copy(compatibleRead = false, legacyCompleted = true).destination())
    }
}
