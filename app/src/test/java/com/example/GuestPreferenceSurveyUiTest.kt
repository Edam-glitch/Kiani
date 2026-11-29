package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.preferences.GuestProgress
import com.example.data.preferences.GuestStudentProfile
import com.example.domain.pedagogy.GuestDiagnostic
import com.example.ui.screens.GuestDiagnosticPanel
import com.example.ui.theme.MentiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class GuestPreferenceSurveyUiTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun selectionRequiresConfirmationAndPreviousDoesNotLoseOtherProgress() {
        val initial = GuestProgress(student = GuestStudentProfile.fromInput("Alumno", 17, "decimo")).complete("fractions")
        val progress = mutableStateOf(initial)
        val question = requireNotNull(GuestDiagnostic.next(initial.student, initial.diagnosticAnswers, initial.diagnosticRound))
        composeRule.setContent {
            MentiTheme {
                GuestDiagnosticPanel(progress.value, { change -> progress.value = change(progress.value) },
                    null, startImmediately = true, hapticsEnabled = false, entryFlow = true, onExit = {})
            }
        }
        composeRule.onNodeWithText(question.questionText).assertIsDisplayed()
        composeRule.onNodeWithTag("guest_diagnostic_next").assertIsNotEnabled()
        composeRule.onNodeWithTag("guest_diagnostic_${question.options.first().id}").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(0, progress.value.diagnosticAnswers.size) }
        composeRule.onNodeWithTag("guest_diagnostic_next").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(1, progress.value.diagnosticAnswers.size) }
        composeRule.onNodeWithText("Anterior").performClick()
        composeRule.runOnIdle {
            assertEquals(0, progress.value.diagnosticAnswers.size)
            assertEquals(initial.completed, progress.value.completed)
            assertEquals(initial.koins, progress.value.koins)
        }
    }
}
