package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test

class KianiHttpsLearningGatewayTest {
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
