package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.model.LearningTopic
import com.example.data.model.StudentProfile
import com.example.data.model.TutorMessage
import com.example.ui.screens.TutorScreen
import com.example.ui.theme.MentiTheme
import com.example.ui.viewmodel.DashboardData
import com.example.ui.viewmodel.TutorUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric + Compose coverage for the recovered Tutor screen.
 * It checks the real callbacks (topic chips, composer, quick prompts) and the
 * non-blocking streaming/error states without touching Firebase or Gemini.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KianiTutorUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val profile = StudentProfile(
        userId = "student_tutor",
        nickname = "Sofi",
        age = 22L,
        grade = "universitario",
        primaryApproach = "socratico"
    )

    private val topic = LearningTopic(
        id = "topic_tutela",
        userId = "student_tutor",
        title = "Acción de tutela",
        subject = "Derecho"
    )

    private fun data(messages: List<TutorMessage> = emptyList()) = DashboardData(
        profile = profile,
        topics = listOf(topic),
        tutorMessages = messages
    )

    @Test
    fun `welcome card shows nickname and topic context can be selected`() {
        var selectedContext: String? = null
        composeRule.setContent {
            MentiTheme {
                TutorScreen(
                    data = data(),
                    tutorState = TutorUiState(),
                    onSelectTopicContext = { selectedContext = it },
                    onSendMessage = {}
                )
            }
        }

        composeRule.onNodeWithTag("tutor_welcome_card").assertIsDisplayed()
        composeRule.onNodeWithText("¡Hola, Sofi!").assertIsDisplayed()
        composeRule.onNodeWithText("Todos los temas").performClick()
        composeRule.runOnIdle { assertEquals("", selectedContext) }

        composeRule.onNodeWithText("Acción de tutela").performClick()
        composeRule.runOnIdle { assertEquals("Acción de tutela", selectedContext) }
    }

    @Test
    fun `composer sends trimmed message and quick prompt forwards once`() {
        val sent = mutableListOf<String>()
        composeRule.setContent {
            MentiTheme {
                TutorScreen(
                    data = data(),
                    tutorState = TutorUiState(),
                    onSelectTopicContext = {},
                    onSendMessage = { sent += it }
                )
            }
        }

        composeRule.onNodeWithTag("tutor_message_input").performTextInput("  Explícame con un ejemplo  ")
        composeRule.onNodeWithTag("tutor_send_button").performClick()
        composeRule.runOnIdle { assertEquals(listOf("Explícame con un ejemplo"), sent) }

        composeRule.onNodeWithText("Dame un reto paso a paso para practicar yo mismo").performClick()
        composeRule.runOnIdle {
            assertEquals(2, sent.size)
            assertEquals("Dame un reto paso a paso para practicar yo mismo", sent.last())
        }
    }

    @Test
    fun `streaming disables composer while keeping the partial reply visible`() {
        composeRule.setContent {
            MentiTheme {
                TutorScreen(
                    data = data(),
                    tutorState = TutorUiState(streaming = true, streamingReply = "Vamos paso a paso"),
                    onSelectTopicContext = {},
                    onSendMessage = {}
                )
            }
        }

        composeRule.onNodeWithText("Vamos paso a paso").assertIsDisplayed()
        composeRule.onNodeWithTag("tutor_message_input").assertIsNotEnabled()
        composeRule.onNodeWithTag("tutor_send_button").assertIsNotEnabled()
    }

    @Test
    fun `error banner is visible and previous messages are preserved`() {
        val messages = listOf(
            TutorMessage(id = "msg_1", sender = "user", text = "No entendí la diferencia"),
            TutorMessage(id = "msg_2", sender = "assistant", text = "Comparemos dos ejemplos.")
        )
        composeRule.setContent {
            MentiTheme {
                TutorScreen(
                    data = data(messages),
                    tutorState = TutorUiState(error = "No pudimos conectar con el tutor."),
                    onSelectTopicContext = {},
                    onSendMessage = {}
                )
            }
        }

        composeRule.onNodeWithText("No entendí la diferencia").assertIsDisplayed()
        composeRule.onNodeWithText("Comparemos dos ejemplos.").assertIsDisplayed()
        composeRule.onNodeWithTag("tutor_error_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos conectar con el tutor.").performScrollTo().assertIsDisplayed()
    }
}
