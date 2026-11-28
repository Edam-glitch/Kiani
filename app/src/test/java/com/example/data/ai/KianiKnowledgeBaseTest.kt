package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test

class KianiKnowledgeBaseTest {
    @Test fun stableIdsAndAllLearningLevels() {
        val concepts = KianiKnowledgeBase.concepts
        assertEquals(150, concepts.size)
        assertEquals(concepts.size, concepts.map { it.id }.distinct().size)
        assertEquals(KianiKnowledgeBase.Level.entries.toSet(), concepts.map { it.level }.toSet())
        assertTrue(concepts.all { it.explanation.isNotBlank() && it.example.isNotBlank() && it.source.contains(it.id) })
        assertTrue(concepts.all { KianiKnowledgeBase.exact(it.title)?.id == it.id })
    }
    @Test fun levelAndSubjectFiltersAndSpanishNormalization() {
        val algebra = KianiKnowledgeBase.search("ecuacion", "Álgebra", KianiKnowledgeBase.Level.GRADES_8_9)
        assertEquals(listOf("math-equation"), algebra.map { it.id })
        assertEquals("science-photosynthesis", KianiKnowledgeBase.exact("¿Qué es la fotosíntesis?")?.id)
        assertTrue(KianiKnowledgeBase.search("ecuacion", "Inglés").isEmpty())
        assertTrue(KianiKnowledgeBase.search("x".repeat(201)).isEmpty())
    }
    @Test fun groundedTutorAbstainsForUncoveredRequests() {
        val response = KianiKnowledgeBase.answer("Explícame derivadas")!!
        assertTrue(response.contains("2x"))
        assertTrue(response.contains("revisión docente pendiente"))
        assertNull(KianiKnowledgeBase.answer("No me expliques derivadas"))
        assertNull(KianiKnowledgeBase.answer("¿Qué norma jurídica aplica a mi caso?"))
        assertNull(KianiKnowledgeBase.answer("Fotosíntesis en bacterias específicas"))
    }

    @Test fun contextualRetrievalIsBoundedAndDoesNotClaimAnExactAnswer() {
        val question = "¿Cómo se relacionan fotosíntesis, la célula y estados de la materia?"
        assertNull(KianiKnowledgeBase.exact(question))
        assertEquals(2, KianiKnowledgeBase.supportingConcepts(question).size)
        assertTrue(KianiKnowledgeBase.retrievalContext(question).contains("Fuente:"))
        assertTrue(KianiKnowledgeBase.retrievalContext("Tema desconocido").isBlank())
        assertTrue(KianiKnowledgeBase.supportingConcepts("x".repeat(601)).isEmpty())
    }

    @Test fun universityAndDailyLifeAreSeparateDiscoverableLevels() {
        val university = KianiKnowledgeBase.search(level = KianiKnowledgeBase.Level.UNIVERSITY)
        val life = KianiKnowledgeBase.search(level = KianiKnowledgeBase.Level.LIFE)
        assertEquals(29, university.size)
        assertEquals(41, life.size)
        assertTrue(university.all { it.level == KianiKnowledgeBase.Level.UNIVERSITY })
        assertEquals("uni-integral", KianiKnowledgeBase.exact("¿Qué es una integral definida?")?.id)
        assertEquals("life-interest", KianiKnowledgeBase.exact("¿Qué es el interés compuesto?")?.id)
        assertTrue(KianiKnowledgeBase.answer("Explica punto de equilibrio")!!.contains("20 ventas"))
        assertTrue(KianiKnowledgeBase.search("contraseñas", level = KianiKnowledgeBase.Level.LIFE).any { it.id == "life-password" })
        assertNull(KianiKnowledgeBase.answer("¿Debo firmar este contrato?"))
    }

    @Test fun civicAndCareerContentAvailable() {
        assertEquals("career-nursing", KianiKnowledgeBase.exact("Explica seguridad del paciente")?.id)
        assertEquals(6, KianiKnowledgeBase.search(subject = "Política y ciudadanía").size)
        assertEquals("civic-equality", KianiKnowledgeBase.exact("¿Qué es igualdad material?")?.id)
    }

    @Test fun newSchoolCardsAreDiscoverableWithNormalizedSpanish() {
        assertEquals("school-pythagoras", KianiKnowledgeBase.exact("¿Qué es el teorema de Pitágoras?")?.id)
        assertEquals("school-water-cycle", KianiKnowledgeBase.exact("Explica ciclo hidrológico")?.id)
        assertTrue(KianiKnowledgeBase.answer("Mediana estadística")!!.contains("5,5"))
        assertNull(KianiKnowledgeBase.answer("Calcula la hipotenusa de un triángulo con catetos de 7 y 9"))
    }

    @Test fun allConceptAliasesResolveUniquely() {
        KianiKnowledgeBase.concepts.forEach { concept ->
            concept.aliases.forEach { alias ->
                assertEquals("Alias: $alias", concept.id, KianiKnowledgeBase.exact(alias)?.id)
            }
        }
    }

    @Test fun professionalConceptsUseOriginalExamplesAndAbstainOnCaseSpecificAdvice() {
        assertEquals("pro-law-precedent", KianiKnowledgeBase.exact("¿Qué es un precedente judicial?")?.id)
        assertEquals("pro-cs-hash", KianiKnowledgeBase.exact("Explica función hash criptográfica")?.id)
        assertTrue(KianiKnowledgeBase.answer("Teorema de Bayes")!!.contains("0,25"))
        assertTrue(KianiKnowledgeBase.answer("Depreciación contable")!!.contains("300"))
        assertNull(KianiKnowledgeBase.answer("¿Qué precedente judicial aplica a mi demanda?"))
        assertNull(KianiKnowledgeBase.answer("¿Qué diagnóstico tengo según mi prueba?"))
    }

    @Test fun professionalCardsSpanInitialAndAdvancedLevels() {
        val cards = ProfessionalKnowledge.concepts
        assertEquals(24, cards.size)
        assertEquals(12, cards.count { it.level == KianiKnowledgeBase.Level.HIGHER })
        assertEquals(12, cards.count { it.level == KianiKnowledgeBase.Level.UNIVERSITY })
        assertTrue(cards.map { it.subject }.distinct().size >= 10)
    }

    @Test fun practicalKnowledgeCoversTradesBusinessAndDailyLife() {
        assertEquals(24, PracticalKnowledge.concepts.size)
        assertTrue(PracticalKnowledge.concepts.all { it.level == KianiKnowledgeBase.Level.LIFE })
        assertEquals("practical-inventory", KianiKnowledgeBase.exact("¿Qué es el control de inventario?")?.id)
        assertEquals("practical-sewing", KianiKnowledgeBase.exact("Explica margen de costura")?.id)
        assertTrue(KianiKnowledgeBase.answer("Margen bruto")!!.contains("40 %"))
        assertTrue(KianiKnowledgeBase.answer("Año bisiesto")!!.contains("1900"))
        assertNull(KianiKnowledgeBase.answer("¿Cuánto dinero debo invertir en mi negocio?"))
    }
}
