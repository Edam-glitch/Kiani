package com.example.data.ai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class LocalMathTutorTest {
    @Test fun exactFractionOperations() {
        assertTrue(LocalMathTutor.answer("1/2 + 1/3")!!.contains("**5/6**"))
        assertTrue(LocalMathTutor.answer("1/2 - 3/4")!!.contains("**-1/4**"))
        assertTrue(LocalMathTutor.answer("2/3 × 9/4")!!.contains("**3/2**"))
        assertTrue(LocalMathTutor.answer("2/3 ÷ -4/5")!!.contains("**-5/6**"))
        assertTrue(LocalMathTutor.answer("Simplifica 18/24")!!.contains("**3/4**"))
    }

    @Test fun fractionErrorsAreExplicit() {
        assertTrue(LocalMathTutor.answer("1/0 + 2/3")!!.contains("denominador cero"))
        assertTrue(LocalMathTutor.answer("1/2 ÷ 0/3")!!.contains("dividir entre cero"))
        assertTrue(LocalMathTutor.answer("Simplifica 0/10")!!.contains("**0**"))
    }

    @Test fun equationsWithIntegerCoefficients() {
        assertTrue(LocalMathTutor.answer("Resuelve 3x + 2 = 14")!!.contains("**x = 4**"))
        assertTrue(LocalMathTutor.answer("-2x - 1 = 4")!!.contains("**x = -5/2**"))
        assertTrue(LocalMathTutor.answer("x = -2")!!.contains("**x = -2**"))
        assertTrue(LocalMathTutor.answer("0x + 2 = 2")!!.contains("infinitas soluciones"))
        assertTrue(LocalMathTutor.answer("0x + 2 = 3")!!.contains("no tiene solución"))
    }

    @Test fun unitConversionsRespectDimensionsAndRounding() {
        assertTrue(LocalMathTutor.answer("Convierte 2,5 km a m")!!.contains("**2500 m**"))
        assertTrue(LocalMathTutor.answer("500 ml a l")!!.contains("**0,5 l**"))
        assertTrue(LocalMathTutor.answer("1 s a min")!!.contains("≈"))
        assertTrue(LocalMathTutor.answer("2 h a min")!!.contains("**120 min**"))
        assertNull(LocalMathTutor.answer("2 kg a m"))
        assertNull(LocalMathTutor.answer("1.000 m a km"))
    }

    @Test fun unsupportedExpressionsAreNotPartiallyAnswered() {
        assertNull(LocalMathTutor.answer("1/2 + 1/3 + 1/4"))
        assertNull(LocalMathTutor.answer("x^2 = 4"))
        assertNull(LocalMathTutor.answer("No resuelve 2x = 6"))
        assertNull(LocalMathTutor.answer("2x = 6 y explica otra cosa"))
        assertNull(LocalMathTutor.answer("x".repeat(121)))
    }

    @Test fun mathIsRoutedWithoutRemoteGeneration() = runTest {
        val remote = object : LearningTextGateway {
            override suspend fun complete(task: String, prompt: String, json: Boolean): String = error("remote")
            override fun tutor(system: String, history: List<LearningTextGateway.Message>, question: String): Flow<String> =
                flow { error("remote") }
        }
        assertTrue(HybridLearningGateway(remote).tutor("", emptyList(), "2x + 4 = 10").first().contains("**x = 3**"))
    }
}
