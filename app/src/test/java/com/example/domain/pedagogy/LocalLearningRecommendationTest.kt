package com.example.domain.pedagogy

import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.repository.LocalDiagnosticQuestions
import org.junit.Assert.*
import org.junit.Test

class LocalLearningRecommendationTest {
    private fun answer(index: Int, tag: String, preference: Boolean = true, correct: Boolean = true) =
        DiagnosticAnswerRecord(
            stepIndex = index, categoryLabel = if (preference) "Preferencia cotidiana" else "Reto práctico",
            questionText = "Pregunta $index", selectedOptionText = "Opción", approachTag = tag, solvedCorrectly = correct
        )

    @Test fun hybridPreferenceAndPracticalEvidence() {
        val result = LocalLearningRecommendation.analyze(listOf(
            answer(0, "observacional"), answer(1, "activo"), answer(2, "observacional"),
            answer(3, "problemas", false), answer(4, "reflexivo", false, false)
        ))
        assertEquals("observacional", result.primaryApproach)
        assertEquals(listOf("activo", "problemas"), result.secondaryApproaches)
        assertFalse(result.approachScores.containsKey("reflexivo"))
        assertTrue(result.strengths.any { it.contains("1 de 2") })
    }

    @Test fun incorrectTaskDoesNotBecomePreference() {
        val result = LocalLearningRecommendation.analyze(listOf(
            answer(0, "activo"), answer(1, "problemas", false, false), answer(2, "problemas", false, false)
        ))
        assertEquals("activo", result.primaryApproach)
        assertTrue(result.secondaryApproaches.isEmpty())
    }

    @Test fun fullLocalSessionReachesPreferenceAndPracticalCoverage() {
        val controller = DynamicDiagnosticController()
        var records = emptyList<DiagnosticAnswerRecord>()
        repeat(12) {
            val decision = controller.evaluateNextStep(records)
            if (decision.shouldFinalize) return@repeat
            val q = requireNotNull(LocalDiagnosticQuestions.select(17, "undecimo", decision, records, emptyList()))
            val option = q.options.first { it.correctForMiniTask }
            val record = DiagnosticAnswerRecord(
                stepIndex = q.stepIndex, categoryLabel = q.categoryLabel, questionText = q.questionText,
                selectedOptionText = option.text, approachTag = option.approachTag, solvedCorrectly = option.correctForMiniTask
            )
            assertTrue(LocalDiagnosticQuestions.containsAnswer(record))
            assertFalse(LocalDiagnosticQuestions.containsAnswer(record.copy(solvedCorrectly = !record.solvedCorrectly)))
            records = records + record
        }
        assertTrue(controller.evaluateNextStep(records).shouldFinalize)
        assertEquals(11, records.size)
        assertEquals(3, records.count { it.categoryLabel == "Preferencia cotidiana" })
        assertEquals(8, records.count { it.categoryLabel == "Reto práctico" })
    }
}
