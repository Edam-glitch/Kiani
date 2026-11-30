package com.example

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
@Config(sdk = [36], qualifiers = "w320dp-h640dp")
class DiagnosticConfirmationTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun diagnosticSubmitsOnlyTheConfirmedOptionAndLocksTheAction() {
        val first = DiagnosticOption("first", "Leer un ejemplo", "reading")
        val second = DiagnosticOption("second", "Resolver un ejemplo", "practice")
        val submissions = mutableListOf<DiagnosticOption>()
        val question = DiagnosticQuestion(
            stepIndex = 0,
            totalSteps = 4,
            categoryLabel = "Práctica",
            questionText = "¿Cómo practicarías una idea nueva?",
            scenarioContext = "",
            liveInsightBanner = "",
            options = listOf(first, second)
        )

        composeRule.setContent {
            MentiTheme {
                LearningTestScreen(
                    state = DiagnosticUiState(active = true, currentQuestion = question),
                    hapticsEnabled = false,
                    onStart = {},
                    onSelectOption = { submissions += it },
                    onRetry = {}
                )
            }
        }

        val confirm = composeRule.onNodeWithTag("diagnostic_confirm_answer")
        confirm.assertIsNotEnabled()
        composeRule.onNodeWithTag("diagnostic_option_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("diagnostic_option_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("diagnostic_option_1").assertIsSelected()
        composeRule.runOnIdle { assertEquals(emptyList<DiagnosticOption>(), submissions) }

        confirm.performScrollTo().performClick()
        confirm.assertIsNotEnabled()
        composeRule.onNodeWithTag("diagnostic_replace_question").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(listOf(second), submissions) }
    }
}
