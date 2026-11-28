package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class LocalConceptTutorTest {
    @Test fun comparisonIncludesBothConceptsAndSources() {
        val result = LocalConceptTutor.answer("¿Cuál es la diferencia entre la derivada y la integral definida?")!!
        assertTrue(result.contains("Derivada de una función"))
        assertTrue(result.contains("Integral definida"))
        assertTrue(result.contains("Diferencia:"))
        assertTrue(result.contains("Para practicar:"))
        assertTrue(result.contains("math-derivative"))
        assertTrue(result.contains("uni-integral"))
    }

    @Test fun relationshipIsRecognizedWithReversedOrderAndAccents() {
        val result = LocalConceptTutor.answer("¿Cómo se relacionan la mitosis y la célula?")!!
        assertTrue(result.contains("cromosomas"))
        assertTrue(result.contains("Relación:"))
    }

    @Test fun twoDefinitionsAllowConjunctionInsideAConceptName() {
        val result = LocalConceptTutor.answer("Explica genotipo y fenotipo y densidad")!!
        assertTrue(result.contains("Genotipo y fenotipo"))
        assertTrue(result.contains("Densidad"))
        assertTrue(result.contains("Ejemplos:"))
        assertFalse(result.contains("Relación:"))
    }

    @Test fun uncuratedRelationsAndIncompleteRequestsAreNotInvented() {
        assertNull(LocalConceptTutor.answer("¿Cómo se relacionan la mitosis y el margen bruto?"))
        assertNull(LocalConceptTutor.answer("Explica la mitosis y un concepto inexistente"))
        assertNull(LocalConceptTutor.answer("Explica mitosis y mitosis"))
        assertNull(LocalConceptTutor.answer("No me expliques mitosis y célula"))
        assertNull(LocalConceptTutor.answer("Explica mitosis y célula y átomo"))
        assertNull(LocalConceptTutor.answer("x".repeat(221)))
    }

    @Test fun curatedComparisonDoesNotContactRemote() = runTest {
        val remote = object : LearningTextGateway {
            override suspend fun complete(task: String, prompt: String, json: Boolean): String =
                error("Unexpected remote generation")
            override fun tutor(system: String, history: List<LearningTextGateway.Message>, question: String): Flow<String> =
                flow { error("Unexpected remote tutor") }
        }
        val answer = HybridLearningGateway(remote)
            .tutor("", emptyList(), "Compara norma jurídica con precedente judicial").toList()
        assertEquals(1, answer.size)
        assertTrue(answer.single().contains("Diferencia:"))
    }
}
