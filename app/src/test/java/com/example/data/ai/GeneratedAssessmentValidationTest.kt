package com.example.data.ai

import com.example.data.model.ActivityKind
import com.example.data.model.EvaluationType
import com.example.data.model.GeneratedLesson
import com.example.data.model.LessonActivity
import com.example.data.model.OpenAnswerGrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GeneratedAssessmentValidationTest {
    private val activity = LessonActivity(
        id = "reparto", kind = ActivityKind.MULTIPLE_CHOICE,
        prompt = "¿Cuánto es 12 dividido entre 3?", contextCard = "",
        options = listOf("3", "4", "6"), correctAnswer = "4",
        hint = "Forma tres grupos iguales.", explanation = "Tres grupos de cuatro suman doce.",
        alternativeExample = ""
    )

    @Test fun ambiguousOrMissingKeysAreNeverInvented() {
        listOf(
            activity.copy(correctAnswer = ""),
            activity.copy(kind = ActivityKind.TRUE_FALSE, correctAnswer = "Tal vez"),
            activity.copy(kind = ActivityKind.ORDER_STEPS, correctAnswer = "3|99|6"),
            activity.copy(kind = ActivityKind.OPEN_ENDED, correctAnswer = "")
        ).forEach { incomplete ->
            assertThrows(IllegalArgumentException::class.java) {
                AiResponseValidator.validateLesson(lesson(incomplete))
            }
        }
        assertEquals("4", AiResponseValidator.validateLesson(lesson(activity)).activities.single().correctAnswer)
    }

    @Test fun rejectsMissingAndOutOfRangeGrades() {
        val grade = OpenAnswerGrade(false, 3.0, "La justificación reúne los elementos necesarios.", "", "")
        listOf(Double.NaN, Double.POSITIVE_INFINITY, -0.1, 5.1).forEach { score ->
            assertThrows(IllegalArgumentException::class.java) {
                AiResponseValidator.validateOpenAnswerGrade(grade.copy(scoreOutOfFive = score), 3.0)
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            AiResponseValidator.validateOpenAnswerGrade(grade.copy(feedback = " "), 3.0)
        }
        assertEquals(true, AiResponseValidator.validateOpenAnswerGrade(grade, 3.0).understood)
    }

    private fun lesson(activity: LessonActivity) = GeneratedLesson(
        topicId = "reparto", topicTitle = "Reparto", lessonIndex = 0, lessonTitle = "Grupos iguales",
        evaluationType = EvaluationType.QUIZ_LECCION, approachUsed = "problemas",
        estimatedMinutes = 4, microIntroTitle = "Dividir", microIntroBody = "Distribuye en grupos iguales.",
        colombianExample = "Doce naranjas para tres canastas.", petEncouragement = "Reparte conmigo.",
        activities = listOf(activity)
    )
}
