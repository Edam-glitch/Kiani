package com.example

import com.example.data.ai.AiResponseValidator
import com.example.data.model.ActivityKind
import com.example.data.model.DiagnosticOption
import com.example.data.model.DiagnosticQuestion
import com.example.data.model.EvaluationType
import com.example.data.model.GeneratedLesson
import com.example.data.model.LessonActivity
import com.example.data.resilience.RequestDeduplicator
import com.example.data.security.PrivacySanitizer
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResilienceAndValidationTest {

    @Test
    fun `privacy sanitizer redacts emails phones and ids before AI prompts`() {
        val raw = "Mi correo es estudiante@colegio.edu.co, mi cel es +57 310 555 1234 y mi TI 1029384756."
        val clean = PrivacySanitizer.redactPersonalData(raw)
        assertFalse(clean.contains("estudiante@colegio.edu.co"))
        assertFalse(clean.contains("310 555 1234"))
        assertFalse(clean.contains("1029384756"))
        assertTrue(clean.contains("[correo protegido]"))
    }

    @Test
    fun `ai validator repairs malformed multiple-choice answer alignment and rejects empty lessons`() {
        val rawLesson = GeneratedLesson(
            topicId = "t1",
            topicTitle = "Derecho Constitucional",
            lessonIndex = 0,
            lessonTitle = "Tutela",
            evaluationType = EvaluationType.QUIZ_LECCION,
            approachUsed = "experiencial",
            estimatedMinutes = 99,
            microIntroTitle = "Artículo 86",
            microIntroBody = "Protege derechos fundamentales.",
            colombianExample = "Acceso oportuno a salud.",
            petEncouragement = "¡Tú puedes!",
            activities = listOf(
                LessonActivity(
                    id = "a1",
                    kind = ActivityKind.MULTIPLE_CHOICE,
                    prompt = "¿Qué protege la tutela?",
                    contextCard = "Caso constitucional",
                    options = listOf("Derechos fundamentales", "Contratos comerciales"),
                    correctAnswer = "Texto no coincidente",
                    hint = "",
                    explanation = "",
                    alternativeExample = ""
                )
            )
        )

        val validated = AiResponseValidator.validateLesson(rawLesson)
        assertEquals(7, validated.estimatedMinutes)
        assertEquals("Derechos fundamentales", validated.activities.first().correctAnswer)
        assertTrue(validated.activities.first().hint.isNotBlank())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `ai validator rejects diagnostic question with fewer than 2 options`() {
        val invalid = DiagnosticQuestion(
            stepIndex = 0,
            totalSteps = 7,
            categoryLabel = "Reto",
            questionText = "¿Pregunta?",
            scenarioContext = "",
            liveInsightBanner = "",
            options = listOf(DiagnosticOption("1", "Única", "experiencial", true))
        )
        AiResponseValidator.validateDiagnosticQuestion(invalid)
    }

    @Test
    fun `request deduplicator blocks concurrent duplicate calls on same key`() = runBlocking {
        val deduplicator = RequestDeduplicator()
        val first = async {
            deduplicator.runExclusive("submit_q1") {
                delay(120)
                "first_done"
            }
        }
        delay(25)
        val duplicate = async {
            deduplicator.runExclusive("submit_q1") {
                "duplicate_should_not_run"
            }
        }
        assertEquals("first_done", first.await())
        assertEquals(null, duplicate.await())

        // After completion, same key is allowed again
        val subsequent = deduplicator.runExclusive("submit_q1") { "second_done" }
        assertEquals("second_done", subsequent)
    }
}
