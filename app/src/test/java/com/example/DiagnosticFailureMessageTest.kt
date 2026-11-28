package com.example

import com.example.domain.pedagogy.DiagnosticFailureMessage
import java.io.IOException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticFailureMessageTest {
    @Test fun networkIssuesMentionConnection() {
        val message = DiagnosticFailureMessage.forError(IOException("network unreachable"))
        assertTrue(message.contains("conexión"))
    }

    @Test fun authOrConfigurationErrorsDoNotBlameConnection() {
        val message = DiagnosticFailureMessage.forError(
            IllegalStateException("PERMISSION_DENIED: Firebase AI Logic App Check token rejected"))
        assertTrue(message.contains("autorización"))
        assertFalse(message.contains("Comprueba tu conexión"))
    }

    @Test fun missingModelIsIdentified() {
        val message = DiagnosticFailureMessage.forError(
            IllegalStateException("404 Model not found"))
        assertTrue(message.contains("modelo"))
    }

    @Test fun rateLimitIsDistinguishedFromNetwork() {
        val message = DiagnosticFailureMessage.forError(
            IllegalStateException("429 RESOURCE_EXHAUSTED quota"))
        assertTrue(message.contains("límite"))
    }

    @Test fun unknownErrorsRemainSafeAndDoNotLeakInternals() {
        val message = DiagnosticFailureMessage.forError(
            IllegalStateException("Internal secret=123456789"))
        assertTrue(message.contains("servicio de IA"))
        assertFalse(message.contains("123456789"))
    }
}
