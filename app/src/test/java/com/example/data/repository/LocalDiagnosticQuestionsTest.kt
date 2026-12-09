package com.example.data.repository

import com.example.data.model.LearningApproach
import com.example.domain.pedagogy.DiagnosticStepDecision
import org.junit.Assert.*
import org.junit.Test

class LocalDiagnosticQuestionsTest {
    private fun step(index: Int) = DiagnosticStepDecision(
        shouldFinalize = false, nextStepIndex = index, adaptiveEstimatedTotal = 12,
        confidencePercent = 0, nextCognitiveDimension = "", targetStrategiesToProbe = emptyList(), reason = ""
    )

    @Test fun allStepsHaveTwoDistinctShortLocalAlternatives() {
        val seen = mutableSetOf<String>()
        for (index in 0..11) {
            val first = requireNotNull(LocalDiagnosticQuestions.select(12, "septimo", step(index), emptyList(), emptyList()))
            val second = requireNotNull(LocalDiagnosticQuestions.select(12, "septimo", step(index), emptyList(), listOf(first.questionText)))
            for (q in listOf(first, second)) {
                assertTrue(seen.add(q.questionText))
                assertEquals(index, q.stepIndex)
                assertEquals(4, q.options.size)
                assertEquals(4, q.options.map { it.id }.distinct().size)
                assertEquals(4, q.options.map { it.text }.distinct().size)
                assertTrue(q.questionText.split(Regex("\\s+")).size <= 35)
                assertTrue(q.options.all { it.text.split(Regex("\\s+")).size <= 12 })
                assertTrue(q.options.all { o -> LearningApproach.entries.any { it.key == o.approachTag } })
                if (q.categoryLabel == "Preferencia cotidiana") {
                    assertEquals(4, q.options.count { it.correctForMiniTask })
                    assertEquals(4, q.options.map { it.approachTag }.distinct().size)
                } else {
                    assertEquals(1, q.options.count { it.correctForMiniTask })
                    assertEquals(1, q.options.map { it.approachTag }.distinct().size)
                }
            }
            assertNull(LocalDiagnosticQuestions.select(12, "septimo", step(index), emptyList(), listOf(first.questionText, second.questionText)))
        }
        assertEquals(24, seen.size)
    }

    @Test fun differentAgeStartsWithDifferentContext() {
        val young = LocalDiagnosticQuestions.select(12, "septimo", step(0), emptyList(), emptyList())
        val adult = LocalDiagnosticQuestions.select(22, "universitario", step(0), emptyList(), emptyList())
        assertNotNull(young)
        assertNotNull(adult)
        assertNotEquals(young?.questionText, adult?.questionText)
    }

    @Test fun checkpointRequiresConsecutiveAuthenticAnswers() {
        val answers = (0..2).map { index ->
            val q = requireNotNull(LocalDiagnosticQuestions.select(0, "primaria", step(index), emptyList(), emptyList()))
            val option = q.options.first()
            com.example.data.model.DiagnosticAnswerRecord(q.stepIndex, q.categoryLabel, q.questionText,
                option.text, option.approachTag, option.correctForMiniTask)
        }
        assertTrue(LocalDiagnosticQuestions.validCheckpoint(emptyList()))
        assertTrue(LocalDiagnosticQuestions.validCheckpoint(answers))
        assertFalse(LocalDiagnosticQuestions.validCheckpoint(answers.drop(1)))
        assertFalse(LocalDiagnosticQuestions.validCheckpoint(listOf(answers[0], answers[0])))
        assertFalse(LocalDiagnosticQuestions.validCheckpoint(answers.reversed()))
        assertFalse(LocalDiagnosticQuestions.validCheckpoint(answers.toMutableList().apply {
            this[1] = this[1].copy(solvedCorrectly = !this[1].solvedCorrectly)
        }))
        assertFalse(LocalDiagnosticQuestions.validCheckpoint(answers.toMutableList().apply {
            this[1] = this[1].copy(questionText = "Pregunta no perteneciente al banco")
        }))
    }

    @Test fun noQuestionWhenFinished() {
        assertNull(LocalDiagnosticQuestions.select(22, "universitario", step(11).copy(shouldFinalize = true), emptyList(), emptyList()))
    }
}
