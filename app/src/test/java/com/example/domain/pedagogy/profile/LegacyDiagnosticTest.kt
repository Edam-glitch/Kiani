package com.example.domain.pedagogy.profile

import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.DiagnosticQuestion
import com.example.data.model.EducationLevels
import com.example.data.repository.LocalDiagnosticQuestions
import com.example.domain.pedagogy.DiagnosticStepDecision
import com.example.domain.pedagogy.LocalLearningRecommendation
import org.junit.Assert.*
import org.junit.Test

class LegacyDiagnosticTest {
    private fun record(q: DiagnosticQuestion, index: Int): DiagnosticAnswerRecord {
        val option = q.options[index]
        return DiagnosticAnswerRecord(q.stepIndex, q.categoryLabel, q.questionText, option.text,
            option.approachTag, option.correctForMiniTask)
    }

    @Test fun checkBothVariantsAtAllTwelvePositionsAgainstOriginalKeys() {
        val keys = listOf(null, listOf("5", "4.000 pesos"), listOf("El cuaderno", "Martes"),
            listOf("La lista de resultados", "Comparar pruebas de ambas"), listOf("Verde", "16"),
            listOf("Ocho", "900 metros"), null,
            listOf("Repartir la tarea que falta", "Ordenarlas por fecha de entrega"),
            listOf("La lluvia terminó", "Está cerrado"),
            listOf("Que abra el domingo", "Trae agua, cuaderno y lápiz"), null,
            listOf("Luz", "Ajustar la tapa"))
        val seen = mutableSetOf<String>()
        for ((step, answers) in keys.withIndex()) {
            val decision = DiagnosticStepDecision(false, step, 12, 0, "", emptyList(), "")
            repeat(2) { form ->
                val q = requireNotNull(LocalDiagnosticQuestions.select(0, "primaria", decision, emptyList(), seen.toList()))
                assertTrue(seen.add(q.questionText))
                if (answers == null) assertEquals("Preferencia cotidiana", q.categoryLabel)
                else assertEquals(answers[form], q.options.single { it.correctForMiniTask }.text)
                for (i in q.options.indices) assertTrue(LocalDiagnosticQuestions.containsAnswer(record(q, i)))
            }
        }
        assertEquals(24, seen.size)
    }

    @Test fun legacyRecoveryUsesOriginalDecisionAndRecommendationForEveryLevel() {
        for (grade in EducationLevels.labels.keys) {
            val answers = mutableListOf<DiagnosticAnswerRecord>()
            repeat(11) { step ->
                val state = LegacyDiagnostic.resume(grade, answers) as LegacyDiagnostic.State.Continue
                assertEquals(step, state.question.stepIndex)
                val alternative = LegacyDiagnostic.resume(grade, answers, listOf(state.question.questionText))
                    as LegacyDiagnostic.State.Continue
                assertNotEquals(state.question.questionText, alternative.question.questionText)
                assertEquals(state, LegacyDiagnostic.resume(grade, answers,
                    listOf(state.question.questionText, alternative.question.questionText)))
                answers += record(alternative.question, step % 4)
            }
            val done = LegacyDiagnostic.resume(grade, answers) as LegacyDiagnostic.State.Finished
            assertEquals(LocalLearningRecommendation.analyze(answers), done.original)
            assertThrows(IllegalArgumentException::class.java) { LegacyDiagnostic.resume(grade, answers.reversed()) }
            val edited = answers.toMutableList()
            edited[0] = edited[0].copy(solvedCorrectly = false)
            assertThrows(IllegalArgumentException::class.java) { LegacyDiagnostic.resume(grade, edited) }
            assertEquals(11, answers.size)
        }
    }
}
