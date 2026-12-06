package com.example

import com.example.data.model.StudentProfile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BasicClassicEntryTest {
    @Test fun newAccountDoesNotForceRegistration() {
        assertFalse(shouldShowRegistration(null, false))
    }

    @Test fun newAccountCanRequestRegistration() {
        assertTrue(shouldShowRegistration(null, true))
    }

    @Test fun returningFromRegistrationRestoresClassicEntry() {
        assertTrue(shouldShowRegistration(null, true))
        assertFalse(shouldShowRegistration(null, false))
    }
}
