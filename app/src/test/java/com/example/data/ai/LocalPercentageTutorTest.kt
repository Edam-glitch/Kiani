package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test

class LocalPercentageTutorTest {
    @Test fun calculatesCommonPercentageOperations() {
        val cases = mapOf(
            "descuento del 20% de 100000" to "**80000**",
            "descuento de 100% sobre 200" to "**0**",
            "descuento 0% de 10" to "**10**",
            "aumento del 15% de 200" to "**230**",
            "aumento 200% de 100" to "**300**",
            "¿Qué porcentaje es 15 de 60?" to "**25 %**",
            "qué porcentaje representa 1 de 3" to "≈",
            "cambio porcentual de 100 a 80" to "**-20 %**",
            "variación porcentual de 80 a 100" to "**25 %**",
            "descuento 12,5% de 80" to "**70**",
            "cambio porcentual de 50 a 50" to "**0 %**"
        )
        cases.forEach { (query, expected) ->
            assertTrue(query, LocalPercentageTutor.answer(query)?.contains(expected) == true)
        }
    }

    @Test fun handlesInvalidAndAmbiguousInputs() {
        assertTrue(LocalPercentageTutor.answer("descuento 101% de 80")!!.contains("entre 0 y 100"))
        assertTrue(LocalPercentageTutor.answer("qué porcentaje es 1 de 0")!!.contains("total de cero"))
        assertTrue(LocalPercentageTutor.answer("cambio porcentual de 0 a 20")!!.contains("inicial de cero"))
        listOf("descuento 5% de 1.000", "aumento 10% de 20 y explica", "descuento -5% de 50",
            "aumento 1% de 1000000000", "x".repeat(121), "").forEach {
            assertNull(it, LocalPercentageTutor.answer(it))
        }
    }

    @Test fun sharedTutorRoutesPercentagesLocally() {
        assertTrue(LocalTutorAnswers.answer("descuento del 20% de 100000")!!.contains("**80000**"))
        assertTrue(LocalTutorAnswers.answer("qué porcentaje representa 15 de 60")!!.contains("**25 %**"))
    }
}
