package com.example.data.ai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExperimentalTutorRoutingTest {
    private class Remote : LearningTextGateway {
        var calls = 0
        override suspend fun complete(task: String, prompt: String, json: Boolean): String = "remote"
        override fun tutor(system: String, history: List<LearningTextGateway.Message>, question: String): Flow<String> {
            calls++
            return flowOf("remote")
        }
    }
    private class Local(var ready: Boolean = true, val response: Flow<String> = flowOf("local")) : ExperimentalLocalTutor {
        var calls = 0
        override fun shouldUseLocal() = ready
        override fun answer(age: Long, subject: String?, history: List<LearningTextGateway.Message>, question: String): Flow<String> {
            calls++
            return response
        }
    }
    private val unknown = "Explica la arquitectura de un sistema inventado zeta 729."

    @Test fun exactArithmeticStaysLocalWithoutNativeEngine() = runTest {
        val remote = Remote()
        val local = Local()
        val gateway = HybridLearningGateway(remote, experimentalTutor = local)
        val answer = gateway.tutorForStudent("", emptyList(), "2 + 3", 12L, "Matemáticas").toList()
        assertTrue(answer.single().contains("**5**"))
        assertEquals(0, local.calls)
        assertEquals(0, remote.calls)
    }

    @Test fun selectsExperimentalTutorOnlyWhenEligible() = runTest {
        val remote = Remote()
        val local = Local()
        val gateway = HybridLearningGateway(remote, experimentalTutor = local)
        assertEquals(listOf("local"), gateway.tutorForStudent("", emptyList(), unknown, 20L, null).toList())
        assertEquals(0, remote.calls)
        local.ready = false
        assertEquals(listOf("remote"), gateway.tutorForStudent("", emptyList(), unknown, 20L, null).toList())
        assertEquals(1, remote.calls)
    }

    @Test fun minorNeverInvokesExperimentalGeneration() = runTest {
        val local = Local()
        val remote = Remote()
        val expected = "Todavía no tengo una respuesta local para esta consulta. Prueba un concepto concreto o consulta la biblioteca. No se enviará a internet."

        // An unsupported question must produce a safe local notice, even when
        // both experimental inference and a remote transport are available.
        for (transport in listOf<LearningTextGateway>(UnavailableLearningGateway, remote)) {
            val gateway = HybridLearningGateway(transport, experimentalTutor = local)
            for (age in listOf(null, 0L, 12L, 17L)) {
                assertEquals(listOf(expected), gateway.tutorForStudent("", emptyList(), unknown, age, null).toList())
                assertEquals(0, local.calls)
                assertEquals(0, remote.calls)
            }
        }
    }

    @Test fun localFailureNeverRetriesOnRemote() = runTest {
        val remote = Remote()
        val local = Local(response = flow { error("local failure") })
        val gateway = HybridLearningGateway(remote, experimentalTutor = local)
        try {
            gateway.tutorForStudent("", emptyList(), unknown, 20L, null).toList()
            throw AssertionError("Expected local error")
        } catch (e: IllegalStateException) {
            assertEquals("local failure", e.message)
        }
        assertEquals(0, remote.calls)
    }
}
