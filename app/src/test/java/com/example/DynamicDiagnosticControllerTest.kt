package com.example

import com.example.data.model.DiagnosticAnswerRecord
import com.example.domain.pedagogy.DynamicDiagnosticController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicDiagnosticControllerTest {

    private val controller = DynamicDiagnosticController()

    private fun answer(step: Int, approach: String, correct: Boolean = true) = DiagnosticAnswerRecord(
        stepIndex = step,
        categoryLabel = "Reto $step",
        questionText = "Pregunta $step",
        selectedOptionText = "Opción $approach",
        approachTag = approach,
        solvedCorrectly = correct
    )

    @Test
    fun `never finalizes before minimum 4 questions`() {
        val three = listOf(
            answer(0, "experiencial"),
            answer(1, "experiencial"),
            answer(2, "activo")
        )
        val decision = controller.evaluateNextStep(three)
        assertFalse(decision.shouldFinalize)
        assertEquals(3, decision.nextStepIndex)
        assertTrue(decision.targetStrategiesToProbe.isNotEmpty())
    }

    @Test
    fun `eliminates rigid 6-question cap by continuing when answers are still ambiguous`() {
        // 6 completely spread answers -> low margin -> must continue past 6!
        val sixSpread = listOf(
            answer(0, "experiencial", false),
            answer(1, "activo", false),
            answer(2, "reflexivo", false),
            answer(3, "problemas", false),
            answer(4, "significativo", false),
            answer(5, "observacional", false)
        )
        val decision = controller.evaluateNextStep(sixSpread)
        assertFalse("Should continue past 6 when signal is ambiguous", decision.shouldFinalize)
        assertTrue(decision.adaptiveEstimatedTotal > 6)
    }

    @Test
    fun `stops early around 5 to 7 questions when real evidence converges strongly`() {
        val strongSignal = listOf(
            answer(0, "experiencial", true),
            answer(1, "experiencial", true),
            answer(2, "problemas", true),
            answer(3, "experiencial", true),
            answer(4, "activo", true),
            answer(5, "experiencial", true)
        )
        val decision = controller.evaluateNextStep(strongSignal)
        assertTrue("Strong convergent evidence should finalize cleanly", decision.shouldFinalize)
        assertTrue(decision.confidencePercent >= 80)
    }

    @Test
    fun `respects maximum cognitive load ceiling of 12 questions`() {
        val twelve = (0 until 12).map { i -> answer(i, if (i % 2 == 0) "reflexivo" else "activo", false) }
        val decision = controller.evaluateNextStep(twelve)
        assertTrue(decision.shouldFinalize)
    }

    @Test
    fun `appendAnswerSafely rejects duplicate stepIndex submissions`() {
        val existing = listOf(answer(0, "experiencial"), answer(1, "problemas"))
        assertNull(controller.appendAnswerSafely(existing, answer(1, "activo")))
        val accepted = controller.appendAnswerSafely(existing, answer(2, "reflexivo"))
        assertNotNull(accepted)
        assertEquals(3, accepted?.size)
    }
}
