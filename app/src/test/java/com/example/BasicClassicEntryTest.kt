package com.example

import com.example.data.model.StudentProfile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BasicClassicEntryTest {
    @Test fun onlyValidatedInternetAllowsAccess() {
        assertFalse(internetIsValidated(false, false))
        assertFalse(internetIsValidated(true, false))
        assertFalse(internetIsValidated(false, true))
        assertTrue(internetIsValidated(true, true))
    }

    @Test fun newAccountMustFinishRegistration() {
        assertTrue(shouldShowRegistration(null))
        assertTrue(shouldShowRegistration(StudentProfile(onboardingCompleted = false)))
        assertFalse(shouldShowRegistration(StudentProfile(onboardingCompleted = true)))
    }
}
