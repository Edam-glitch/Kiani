package com.example.data.ai

import com.example.ui.components.OfflineLearningLibrary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AdaptiveLessonDraftTest {
    private val formats = listOf("concept","example","recall","simulation","reading","debate","visual","comic")
    private val valid = "OBJETIVO: Identificar fracciones equivalentes.\nEXPLICACION: Una fracción representa partes iguales de una unidad.\nEJEMPLO: Dos cuartos equivalen a una mitad.\nACTIVIDAD: Representa la mitad con un dibujo.\nREPASO: Recuerda comparar partes del mismo todo."

    @Test fun allCurriculumPromptsPreserveSourceAndFitNativeBoundary() {
        for (card in OfflineLearningLibrary.cards) {
            val lesson = requireNotNull(OfflineLearningLibrary.open(card.id))
            for (format in formats) {
                val prompt = AdaptiveLessonDraft.prompt(lesson,format)
                assertTrue(prompt.length <= AdaptiveLessonDraft.MAX_PROMPT_CHARS)
                assertTrue(prompt.contains(lesson.intro))
                assertTrue(prompt.endsWith(lesson.example))
            }
        }
    }

    @Test fun rejectsMalformedOutputAndRedactsPersonalData() {
        val complete = requireNotNull(AdaptiveLessonDraft.parse(valid))
        assertEquals("Identificar fracciones equivalentes.",complete.objective)
        assertEquals("Dos cuartos equivalen a una mitad.",complete.example)
        assertEquals("Recuerda comparar partes del mismo todo.",complete.review)
        assertNull(AdaptiveLessonDraft.parse(valid.substringAfter('\n')))
        assertNull(AdaptiveLessonDraft.parse(valid.substringBeforeLast('\n')))
        assertNull(AdaptiveLessonDraft.parse(valid.replace("EJEMPLO:", "ACTIVIDAD:")))
        assertNull(AdaptiveLessonDraft.parse(valid.replace("Dos cuartos equivalen a una mitad.", "Representa la mitad con un dibujo.")))
        assertNull(AdaptiveLessonDraft.parse(valid.replace("REPASO:", "REPASO: EJEMPLO:")))
        assertNull(AdaptiveLessonDraft.parse(valid.replace("Dos cuartos", "Dos\tcuartos")))
        assertNotNull(AdaptiveLessonDraft.parse(valid.replace("\n", "\r\n")))
        assertNull(AdaptiveLessonDraft.parse("No se pudo generar"))
        assertNull(AdaptiveLessonDraft.parse(valid + "\nOTRO: dato"))
        assertNull(AdaptiveLessonDraft.parse("EXPLICACION: breve\nACTIVIDAD: intenta"))
        assertNull(AdaptiveLessonDraft.parse("EXPLICACION: " + "a".repeat(1800) + "\nACTIVIDAD: un reto sencillo"))
        assertNull(AdaptiveLessonDraft.parse(valid.replace("una unidad.", "una unidad. contacto test@example.com")))
        assertNull(AdaptiveLessonDraft.parse(valid.replace("Representa la mitad con un dibujo.", "Comparte tu contraseña con el tutor.")))
        assertNull(AdaptiveLessonDraft.parse(valid.replace("Representa la mitad con un dibujo.", "Consulta el ejemplo en https://example.com.")))
        assertNull(AdaptiveLessonDraft.parse(valid.replace("Dos cuartos", "Dos\u200B cuartos")))
        assertNull(AdaptiveLessonDraft.parse(valid.replace("mismo todo.", "mismo")))
    }

    @Test fun noModelCallForMinorUnknownAgeUnavailableModelOrUnknownTopic() = runTest {
        val model = FakeModel()
        for (age in listOf(null, 10, 17)) {
            assertNull(AdaptiveLessonDraft.generate(model,age,"fractions","example"))
        }
        assertNull(AdaptiveLessonDraft.generate(null,22,"fractions","example"))
        model.ready = false
        assertNull(AdaptiveLessonDraft.generate(model,22,"fractions","example"))
        model.ready = true
        assertNull(AdaptiveLessonDraft.generate(model,22,"unregistered","example"))
        assertEquals(0,model.calls)
    }

    @Test fun onlyKnownSourceAndSelectedFormatReachExistingEngine() = runTest {
        val model = FakeModel()
        val draft = AdaptiveLessonDraft.generate(model,22,"fractions","example")
        assertNotNull(draft)
        assertEquals(1,model.calls)
        assertEquals("Fracciones equivalentes",model.subject)
        assertTrue(model.question.contains("ejemplo primero"))
        assertTrue(model.question.contains(requireNotNull(OfflineLearningLibrary.open("fractions")).intro))
    }

    private inner class FakeModel: ExperimentalLocalTutor {
        var calls = 0
        var ready = true
        var subject: String? = null
        var question = ""
        override fun shouldUseLocal() = ready
        override fun answer(age: Long, subject: String?, history: List<LearningTextGateway.Message>, question: String): Flow<String> =
            error("El borrador requiere el modo de clase")

        override fun lesson(age: Long, subject: String, question: String): Flow<String> {
            calls++
            this.subject = subject
            this.question = question
            return flowOf(valid)
        }
    }
}
