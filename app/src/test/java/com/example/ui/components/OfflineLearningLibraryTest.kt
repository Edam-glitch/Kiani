package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class OfflineLearningLibraryTest {
    @Test fun allPublishedCardsOpenWithValidObjectiveQuestions() {
        val cards = OfflineLearningLibrary.cards
        assertEquals(14, cards.size)
        assertEquals(cards.map { it.id }.toSet(), com.example.data.preferences.GuestProgress.ALLOWED_LESSONS)
        assertEquals(cards.size, cards.map { it.id }.distinct().size)
        for (card in cards) {
            val lesson = requireNotNull(OfflineLearningLibrary.open(card.id))
            assertEquals(card, lesson.card)
            assertEquals(3, lesson.questions.size)
            assertTrue(lesson.questions.all {
                it.correctIndex in it.choices.indices && it.choices.distinct().size == it.choices.size
            })
        }
        assertNull(OfflineLearningLibrary.open("unknown"))
    }

    @Test fun correctAnswersMatchAuthoredConcepts() {
        fun answers(id: String) = requireNotNull(OfflineLearningLibrary.open(id)).questions
            .map { it.choices[it.correctIndex] }
        assertEquals(listOf("2/4", "6/9", "Ambas representan la mitad del todo"), answers("fractions"))
        assertEquals(listOf("La comunidad colaboró para cuidar el entorno", "Explica una acción concreta que apoya la idea principal", "No, si conserva el mensaje central"), answers("main-idea"))
        assertEquals(listOf("Planta", "Al comer hojas", "Se disipa como calor"), answers("ecosystem"))
        assertEquals(listOf("$20.000", "Prepararte para objetivos o imprevistos", "Revisar gastos e ingresos"), answers("budget"))
        assertEquals(listOf("$6.000", "$16.000", "Por el precio final y las condiciones"), answers("percent"))
        assertEquals(listOf("Conocer la necesidad del cliente", "$6.000", "Aprender con menos recursos"), answers("business"))
        assertEquals(listOf("Cerrar el grifo mientras te cepillas", "Avisar para que sea reparada", "Porque pueden contaminar el agua"), answers("water"))
        assertEquals(listOf("100 g", "200 ml", "No necesariamente cambia igual que los ingredientes"), answers("recipe"))
        assertEquals(listOf("Evidencia verificable de fuentes confiables", "No compartirla y verificar el canal", "Porque una noticia antigua puede presentarse como nueva"), answers("sources"))
        assertEquals(listOf("5", "6", "Sustituyendo x y verificando 11 = 11"), answers("linear-equations"))
        assertEquals(listOf("Música", "Es grave y termina en l", "Canción"), answers("word-stress"))
        assertEquals(listOf("Derretir hielo", "Se forman sustancias diferentes", "No, también pueden surgir en cambios físicos"), answers("matter-changes"))
        assertEquals(listOf("What is your name?", "Me llamo Ana", "Nice to meet you"), answers("english-introductions"))
        assertEquals(listOf("Registros de asistencia", "Explicar por qué se sostiene una afirmación", "Revisar la conclusión"), answers("arguments-evidence"))
    }
}
