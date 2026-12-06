package com.example.data.security
import org.junit.Test
import org.junit.Assert.*
class PreAuthConsentTest {
    @Test fun requiresBothDeclarations() {
        assertFalse(RegistrationPolicy.allowsAdultCredentialRequest(false,false))
        assertFalse(RegistrationPolicy.allowsAdultCredentialRequest(false,true))
        assertFalse(RegistrationPolicy.allowsAdultCredentialRequest(true,false))
        assertTrue(RegistrationPolicy.allowsAdultCredentialRequest(true,true))
    }
}
