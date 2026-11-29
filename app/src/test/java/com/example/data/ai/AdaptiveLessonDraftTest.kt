package com.example.data.ai

import com.example.ui.components.OfflineLearningLibrary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AdaptiveLessonDraftTest {
    private val formats = listOf("concept","example","recall","simulation","reading","debate","visual","comic")
    private val valid = "EXPLICACION: Una fracción representa partes iguales de una unidad.\nACTIVIDAD: Representa la mitad con un dibujo."

    @Test fun allCurriculumPromptsPreserveSourceAndFitNativeBoundary() {
        for (card in OfflineLearningLibrary.cards) {
            val lesson = requireNotNull(OfflineLearningLibrary.open(card.id))
            for (format in formats) {
                val prompt = AdaptiveLessonDraft.prompt(lesson,format)
                assertTrue(prompt.length <= 512)
                assertTrue(prompt.endsWith(lesson.intro))
                assertTrue(prompt.contains("ACTIVIDAD: reto sin respuesta"))
            }
        }
    }

    @Test fun rejectsMalformedOutputAndRedactsPersonalData() {
        assertNotNull(AdaptiveLessonDraft.parse(valid))
        assertNull(AdaptiveLessonDraft.parse("No se pudo generar"))
        assertNull(AdaptiveLessonDraft.parse(valid + "\nOTRO: dato"))
        assertNull(AdaptiveLessonDraft.parse("EXPLICACION: breve\nACTIVIDAD: intenta"))
        assertNull(AdaptiveLessonDraft.parse("EXPLICACION: " + "a".repeat(1800) + "\nACTIVIDAD: un reto sencillo"))
        val draft = requireNotNull(AdaptiveLessonDraft.parse(valid.replace("una unidad.", "una unidad. contacto test@example.com")))
        assertFalse(draft.explanation.contains("test@example.com"))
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
        assertTrue(model.question.endsWith(requireNotNull(OfflineLearningLibrary.open("fractions")).intro))
        assertTrue(model.history.isEmpty())
    }

    private inner class FakeModel: ExperimentalLocalTutor {
        var calls = 0
        var ready = true
        var subject: String? = null
        var question = ""
        var history = emptyList<LearningTextGateway.Message>()
        override fun shouldUseLocal() = ready
        override fun answer(age: Long, subject: String?, history: List<LearningTextGateway.Message>, question: String): Flow<String> {
            calls++
            this.subject = subject
            this.question = question
            this.history = history
            return flowOf(valid)
        }
    }
}
