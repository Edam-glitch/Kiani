package com.example.data.ai

import com.example.data.preferences.GuestTutorTurn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class GuestTutorRouterTest {
    private class Model(var ready: Boolean = true, var reply: Flow<String> = flowOf("Respuesta local")) : ExperimentalLocalTutor {
        var calls = 0
        var lastQuestion = ""
        var lastHistory = emptyList<LearningTextGateway.Message>()
        override fun shouldUseLocal() = ready
        override fun answer(age: Long, subject: String?, history: List<LearningTextGateway.Message>, question: String): Flow<String> {
            calls++
            lastQuestion = question
            lastHistory = history
            return reply
        }
    }

    private val unknown = "Explica un sistema inventado zeta 729."

    @Test fun exactAnswersDoNotStartModel() = runTest {
        val model = Model()
        assertTrue(GuestTutorRouter(model).answer(20, emptyList(), "2 + 3").contains("**5**"))
        assertEquals(0, model.calls)
    }

    @Test fun modelUnavailableOrAgeUnknownOrMinorNeverGenerates() = runTest {
        val model = Model()
        val router = GuestTutorRouter(model)
        for (age in listOf(null, 12, 17)) {
            assertTrue(router.answer(age, emptyList(), unknown).contains("No se enviará a internet"))
        }
        model.ready = false
        assertTrue(router.answer(20, emptyList(), unknown).contains("No se enviará a internet"))
        assertEquals(0, model.calls)
    }

    @Test fun adultPrivateTestUsesOnlySanitizedRecentContext() = runTest {
        val model = Model(reply = flowOf("Respuesta contacto test@example.com"))
        val history = List(6) { GuestTutorTurn("Pregunta $it test@example.com", "Respuesta $it") }
        val reply = GuestTutorRouter(model).answer(20, history, "$unknown test@example.com")
        assertEquals(1, model.calls)
        assertEquals(8, model.lastHistory.size)
        assertFalse(model.lastQuestion.contains("test@example.com"))
        assertTrue(model.lastHistory.none { it.text.contains("test@example.com") })
        assertFalse(reply.contains("test@example.com"))
        assertTrue(reply.contains("experimental"))
    }

    @Test fun generationFailurePropagatesWithoutRetry() = runTest {
        val model = Model(reply = flow { error("local failure") })
        val result = runCatching { GuestTutorRouter(model).answer(20, emptyList(), unknown) }
        assertTrue(result.isFailure)
        assertEquals(1, model.calls)
    }
}
