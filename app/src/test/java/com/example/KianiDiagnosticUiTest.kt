package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.model.DiagnosticOption
import com.example.data.model.DiagnosticQuestion
import com.example.ui.screens.LearningTestScreen
import com.example.ui.theme.MentiTheme
import com.example.ui.viewmodel.DiagnosticUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KianiDiagnosticUiTest {
    @get:Rule val composeRule = createComposeRule()

    private fun question(step: Int = 0) = DiagnosticQuestion(
        stepIndex = step, totalSteps = 9, categoryLabel = "Comprensión",
        questionText = "¿Cuál es la idea principal?", scenarioContext = "Lee el ejemplo.",
        liveInsightBanner = "", options = listOf(
            DiagnosticOption("a", "Primera opción", "reflexivo", true),
            DiagnosticOption("b", "Segunda opción", "activo", false)
        )
    )

    @Test fun dynamicTotalAndSingleSubmission() {
        var count = 0
        val state = mutableStateOf(DiagnosticUiState(currentQuestion = question()))
        composeRule.setContent {
            MentiTheme {
                LearningTestScreen(state.value, false, {}, { count++ }, {})
            }
        }
        composeRule.onNodeWithText("RETO 1").assertIsDisplayed()
        composeRule.onNodeWithText("0 retos").assertIsDisplayed()
        composeRule.onNodeWithTag("diagnostic_option_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("diagnostic_confirm_answer").performScrollTo().performClick()
        composeRule.onNodeWithTag("diagnostic_option_1").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(1, count); state.value = state.value.copy(currentQuestion = question(1)) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("diagnostic_option_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("diagnostic_confirm_answer").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(2, count) }
    }

    @Test fun errorAllowsRetryWithoutPretendingToFinish() {
        var retried = false
        composeRule.setContent {
            MentiTheme {
                LearningTestScreen(DiagnosticUiState(error = "network"), false, {}, {}, { retried = true })
            }
        }
        composeRule.onNodeWithText("Hagamos otro intento").assertIsDisplayed()
        composeRule.onNodeWithText("network").assertIsDisplayed()
        composeRule.onNodeWithTag("diagnostic_retry_button").performClick()
        composeRule.runOnIdle { assertEquals(true, retried) }
    }
}
