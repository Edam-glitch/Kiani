package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first

class KianiHttpsLearningGatewayTest {
    @Test fun missingEndpointFailsClosedUnlessPrivateModeExplicit() {
        assertSame(UnavailableLearningGateway, selectLearningGateway("", false))
        assertNull(selectLearningGateway("", true))
        assertSame(UnavailableLearningGateway, selectLearningGateway("   ", false))
    }

    @Test fun configuredEndpointTakesPrecedence() {
        val gateway = selectLearningGateway("https://learning.example.org/v1/learning/generate", true) {
            UnavailableLearningGateway
        }
        assertSame(UnavailableLearningGateway, gateway)
    }

    @Test fun unavailableTransportDoesNotReturnGeneratedContent() = runBlocking {
        assertTrue(runCatching { UnavailableLearningGateway.complete("adaptive_lesson", "test", true) }.isFailure)
        assertTrue(runCatching { UnavailableLearningGateway.tutor("test", emptyList(), "test").first() }.isFailure)
    }

    @Test fun acceptsExplicitHttpsEndpoint() {
        val uri = KianiHttpsLearningGateway.checkedEndpoint("https://learning.example.org/v1/learning/generate")
        assertEquals("learning.example.org", uri.host)
    }

    @Test fun rejectsInsecureOrUnexpectedEndpoints() {
        for (url in listOf(
            "http://learning.example.org/v1/learning/generate",
            "https://learning.example.org/other",
            "https://user:password@learning.example.org/v1/learning/generate",
            "https://learning.example.org/v1/learning/generate?token=x",
            "https://learning.example.org/v1/learning/generate#fragment"
        )) {
            assertTrue(url, runCatching { KianiHttpsLearningGateway.checkedEndpoint(url) }.isFailure)
        }
    }
}
