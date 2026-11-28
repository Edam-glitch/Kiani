package com.example.domain.pedagogy

import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.repository.LocalDiagnosticQuestions
import org.junit.Assert.*
import org.junit.Test

class DiagnosticSelectionsTest {
    private fun question(step: Int, excluded: List<String> = emptyList()) =
        requireNotNull(LocalDiagnosticQuestions.select(22L, "universidad",
            DynamicDiagnosticController().evaluateNextStep(emptyList()).copy(nextStepIndex = step),
            emptyList(), excluded))

    @Test fun multiplePreferencesAreVerifiedAndCountAsOneQuestion() {
        val q = question(0)
        assertTrue(DiagnosticSelections.allowsMultiple(q))
        val selection = requireNotNull(DiagnosticSelections.combine(q, q.options.take(3).map { it.id }.toSet()))
        val record = DiagnosticAnswerRecord(
            stepIndex = q.stepIndex, categoryLabel = q.categoryLabel, questionText = q.questionText,
            selectedOptionText = selection.text, approachTag = selection.approachTag, solvedCorrectly = true)
        assertTrue(LocalDiagnosticQuestions.containsAnswer(record))
        assertEquals(3, DiagnosticSelections.tags(record.approachTag).size)
        assertEquals(3, LocalLearningRecommendation.analyze(listOf(record)).approachScores.size)
        assertEquals(1, DynamicDiagnosticController().evaluateNextStep(listOf(record)).nextStepIndex)
        assertNull(DiagnosticSelections.combine(q, q.options.map { it.id }.toSet()))
    }

    @Test fun objectiveAnswersCannotBeCombinedOrForged() {
        val q = question(1)
        assertFalse(DiagnosticSelections.allowsMultiple(q))
        assertEquals("65.000 pesos", q.options.single { it.correctForMiniTask }.text)
        val second = question(1, listOf(q.questionText))
        assertEquals("45.000 pesos", second.options.single { it.correctForMiniTask }.text)
        assertNull(DiagnosticSelections.combine(q, q.options.take(2).map { it.id }.toSet()))
        val wrong = q.options.first { !it.correctForMiniTask }
        assertFalse(requireNotNull(DiagnosticSelections.resolve(q, wrong.copy(correctForMiniTask = true))).correctForMiniTask)
        assertNull(DiagnosticSelections.resolve(q, wrong.copy(id = "fake")))
    }
}
