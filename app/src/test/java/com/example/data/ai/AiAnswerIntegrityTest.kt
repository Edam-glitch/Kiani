package com.example.data.ai

import com.example.data.model.*
import org.junit.Assert.*
import org.junit.Test

class AiAnswerIntegrityTest {
    private fun activity(kind: ActivityKind, key: String, options: List<String> = listOf("A", "B")) =
        LessonActivity(id = "a", kind = kind, prompt = "Pregunta de práctica", contextCard = "",
            options = options, correctAnswer = key, hint = "Pista", explanation = "Explicación",
            alternativeExample = "")
    private fun lesson(vararg activities: LessonActivity) =
        GeneratedLesson(topicId = "topic", topicTitle = "Tema", lessonIndex = 0, lessonTitle = "Clase",
            evaluationType = EvaluationType.QUIZ_LECCION, approachUsed = "activo", estimatedMinutes = 5,
            microIntroTitle = "Introducción", microIntroBody = "Contenido", colombianExample = "Ejemplo",
            petEncouragement = "Vamos", activities = activities.toList())

    @Test fun rejectsMissingOrInventedKeysEvenInMixedLessons() {
        val valid = activity(ActivityKind.MULTIPLE_CHOICE, "B")
        assertEquals("B", AiResponseValidator.validateLesson(lesson(valid)).activities.single().correctAnswer)
        listOf(
            activity(ActivityKind.MULTIPLE_CHOICE, "C"),
            activity(ActivityKind.CASE_SCENARIO, ""),
            activity(ActivityKind.TRUE_FALSE, "desconocido"),
            activity(ActivityKind.ORDER_STEPS, "A|C"),
            activity(ActivityKind.OPEN_ENDED, ""),
            activity(ActivityKind.MULTIPLE_CHOICE, "A", listOf("A", "a"))
        ).forEach { invalid ->
            assertTrue(runCatching { AiResponseValidator.validateLesson(lesson(valid, invalid)) }.isFailure)
        }
    }

    @Test fun validatesBooleanAndOrderWithoutInventingAnswers() {
        val a = activity(ActivityKind.TRUE_FALSE, "false")
        val b = activity(ActivityKind.ORDER_STEPS, "B|A")
        val validated = AiResponseValidator.validateLesson(lesson(a, b))
        assertEquals("Falso", validated.activities[0].correctAnswer)
        assertEquals("B|A", validated.activities[1].correctAnswer)
    }

    @Test fun rejectsInvalidDiagnosticAndGameKeys() {
        val question = DiagnosticQuestion(0, 5, "Reto práctico", "¿Cuál es la respuesta?", "", "",
            listOf(DiagnosticOption("a", "A", "activo"), DiagnosticOption("b", "B", "reflexivo")))
        assertTrue(runCatching { AiResponseValidator.validateDiagnosticQuestion(question) }.isFailure)
        val round = MinigameRound("Pregunta", "", listOf("A", "B", "C"), "D", "", "")
        val game = AdaptiveMinigame("Juego", "t", "Tema", "activo", "Modo", "", listOf(round))
        assertTrue(runCatching { AiResponseValidator.validateMinigame(game) }.isFailure)
        assertEquals("C", AiResponseValidator.validateMinigame(game.copy(rounds = listOf(round.copy(correctOption = "C")))).rounds.single().correctOption)
    }

    @Test fun rejectsOutOfRangeAndNonfiniteGrades() {
        val grade = OpenAnswerGrade(false, 4.27, "Comentario", "", "")
        assertEquals(4.3, AiResponseValidator.validateOpenAnswerGrade(grade, 3.0).scoreOutOfFive, 0.0)
        listOf(-0.1, 5.1, Double.NaN, Double.POSITIVE_INFINITY).forEach { invalid ->
            assertTrue(runCatching { AiResponseValidator.validateOpenAnswerGrade(grade.copy(scoreOutOfFive = invalid), 3.0) }.isFailure)
        }
    }
}
