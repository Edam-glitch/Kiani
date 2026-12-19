package com.example.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ElectronicConsentReceiptTest {
    @Test fun onlyCurrentUnrevokedReceiptsAreAccepted() {
        val policy = RegistrationPolicy
        for (role in listOf(policy.ADULT_CONSENT_ROLE, policy.GUARDIAN_CONSENT_ROLE)) {
            assertTrue(policy.activeConsentReceipt(true, false, policy.CONSENT_VERSION, role))
            assertFalse(policy.activeConsentReceipt(false, false, policy.CONSENT_VERSION, role))
            assertFalse(policy.activeConsentReceipt(true, true, policy.CONSENT_VERSION, role))
            assertFalse(policy.activeConsentReceipt(true, null, policy.CONSENT_VERSION, role))
            assertFalse(policy.activeConsentReceipt(true, false, "consent-old", role))
            assertFalse(policy.activeConsentReceipt(true, false, null, role))
        }
        assertFalse(policy.activeConsentReceipt(true, false, policy.CONSENT_VERSION, "unknown"))
        assertFalse(policy.activeConsentReceipt(true, false, policy.CONSENT_VERSION, null))
    }
}
