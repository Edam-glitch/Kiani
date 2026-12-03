package com.example.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.model.StudentProfile
import com.example.ui.screens.TutorScreen
import com.example.ui.viewmodel.DashboardData
import com.example.ui.viewmodel.TutorUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TutorComposerUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun sendsOnlyNonemptyTextAndDisablesSubmissionDuringRequest() {
        val state = mutableStateOf(TutorUiState())
        val sent = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                TutorScreen(
                    DashboardData(profile = StudentProfile(nickname = "Estudiante")),
                    state.value,
                    onSelectTopicContext = {},
                    onSendMessage = { sent.add(it) }
                )
            }
        }
        val button = compose.onNodeWithTag("tutor_send_button")
        button.assertIsNotEnabled()
        val composer = compose.onNodeWithTag("tutor_message_input")
        composer.performTextInput("Explica la división")
        button.assertIsEnabled().performClick()
        assertEquals(listOf("Explica la división"), sent)

        compose.runOnIdle { state.value = TutorUiState(streaming = true) }
        composer.performTextInput("Otro ejemplo")
        button.assertIsNotEnabled()
        compose.runOnIdle { state.value = TutorUiState(error = "El tutor no está disponible.") }
        compose.onNodeWithText("El tutor no está disponible.").assertExists()
        button.assertIsEnabled()
    }
}
