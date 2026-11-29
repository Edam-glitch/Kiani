package com.example.data.ai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HybridLearningGatewayTest {
    @Test fun exactArithmeticAndAmbiguousNumbers() {
        assertTrue(LocalArithmeticTutor.answer("¿Cuánto es 15% de 200?")!!.contains("**30**"))
        assertTrue(LocalArithmeticTutor.answer("0,1 + 0,2")!!.contains("**0,3**"))
        assertTrue(LocalArithmeticTutor.answer("9 / 0")!!.contains("cero"))
        assertTrue(LocalArithmeticTutor.answer("1 / 3")!!.contains("≈"))
        assertNull(LocalArithmeticTutor.answer("1.000 + 2"))
        assertNull(LocalArithmeticTutor.answer("¿Cuánto es 15% de 200? Explica otra cosa"))
    }

    @Test fun groundedKnowledgeAndNoUnrelatedMatch() {
        assertTrue(LocalCurriculumTutor.answer("¿Qué son fracciones equivalentes?")!!.contains("Biblioteca local de Kiani"))
        assertTrue(LocalCurriculumTutor.answer("Explícame energía en un ecosistema")!!.contains("calor"))
        assertNull(LocalCurriculumTutor.answer("¿Cuáles son las leyes colombianas sobre presupuesto?"))
        assertNull(LocalCurriculumTutor.answer("No me expliques porcentajes"))
    }

    @Test fun localAnswersDoNotCallNetworkAndOtherRequestsDelegate() = runBlocking {
        var calls = 0
        val delegate = object : LearningTextGateway {
            override suspend fun complete(task: String, prompt: String, json: Boolean): String {
                calls++
                return "delegate"
            }
            override fun tutor(system: String, history: List<LearningTextGateway.Message>, question: String): Flow<String> =
                flow { calls++; emit("delegate") }
        }
        val gateway = HybridLearningGateway(delegate)
        assertTrue(gateway.tutor("", emptyList(), "4+5").first().contains("**9**"))
        assertTrue(gateway.tutor("", emptyList(), "Explica porcentajes").first().contains("Biblioteca"))
        assertTrue(gateway.tutor("", emptyList(), "Explica fotosíntesis").first().contains("science-photosynthesis"))
        assertEquals(0, calls)
        assertTrue(gateway.tutor("", emptyList(), "Explica un tema desconocido").first().contains("No se enviará a internet"))
        for (age in listOf(null, 0L, 12L, 17L)) {
            assertTrue(gateway.tutorForStudent("", emptyList(), "Explica un tema desconocido", age, null).first().contains("No se enviará a internet"))
            assertTrue(gateway.tutorForStudent("", emptyList(), "4+5", age, null).first().contains("**9**"))
        }
        assertEquals(0, calls)
        assertEquals("delegate", gateway.tutorForStudent("", emptyList(), "Explica un tema desconocido", 18L, null).first())
        assertEquals("delegate", gateway.complete("adaptive_lesson", "synthetic", true))
        assertEquals(2, calls)
    }

    @Test fun routesOnlyCertifiedOperationsAndDoesNotRetryLocallyFailedRequests() = runBlocking {
        var remoteCalls = 0
        var ready = true
        val remote = object : LearningTextGateway {
            override suspend fun complete(task: String, prompt: String, json: Boolean): String {
                remoteCalls++
                return "remote"
            }
            override fun tutor(system: String, history: List<LearningTextGateway.Message>, question: String): Flow<String> =
                flow { remoteCalls++; emit("remote") }
        }
        val local = object : LearningTextGateway {
            override suspend fun complete(task: String, prompt: String, json: Boolean): String =
                error("local generation failed")
            override fun tutor(system: String, history: List<LearningTextGateway.Message>, question: String): Flow<String> =
                flow { emit("local") }
        }
        val gateway = HybridLearningGateway(remote, local, setOf("pet_dialogue", "tutor_chat")) { ready }
        assertTrue(gateway.tutorForStudent("", emptyList(), "Consulta no cubierta", 17L, null).first().contains("No se enviará a internet"))
        assertEquals("local", gateway.tutorForStudent("", emptyList(), "Consulta no cubierta", 18L, null).first())
        assertTrue(runCatching { gateway.complete("pet_dialogue", "synthetic", false) }.isFailure)
        assertEquals(0, remoteCalls)
        assertEquals("remote", gateway.complete("adaptive_lesson", "synthetic", true))
        ready = false
        assertEquals("remote", gateway.tutorForStudent("", emptyList(), "Consulta no cubierta", 18L, null).first())
        assertEquals(2, remoteCalls)
    }
}
