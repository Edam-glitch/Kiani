package com.example.data.ai

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class GuestTutorParityTest {
    @Test fun knownQuestionsHaveIdenticalLocalAnswersWithoutRemoteTransport() = runBlocking {
        val signedIn = HybridLearningGateway(UnavailableLearningGateway)
        val questions = listOf("4+5", "Resuelve 3x + 2 = 14",
            "Explica porcentajes", "Explica fotosíntesis")
        questions.forEach { question ->
            val local = LocalTutorAnswers.answer(question)
            assertNotNull(question, local)
            assertEquals(question, local, signedIn.tutor("", emptyList(), question).first())
        }
    }

    @Test fun unsupportedQueriesDoNotInventAnswers() {
        assertNull(LocalTutorAnswers.answer("Consulta completamente desconocida zzq"))
        assertNull(LocalTutorAnswers.answer("x".repeat(221)))
    }
}
