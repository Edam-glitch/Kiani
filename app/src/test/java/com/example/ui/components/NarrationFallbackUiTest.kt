package com.example.ui.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.forPracticeSpeech
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class NarrationFallbackUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun changingResourceClosesPreviousTranscript() {
        val script = mutableStateOf("Una gota de agua. ".repeat(90))
        compose.setContent {
            androidx.compose.foundation.layout.Column {
                NarrationFallback("Voz no disponible", script.value)
            }
        }
        compose.onNodeWithTag("narration_read").performClick()
        compose.onNodeWithTag("narration_script").assertTextEquals(script.value)
        compose.runOnIdle { script.value = "El agua se evapora." }
        compose.onNodeWithTag("narration_script").assertDoesNotExist()
        compose.onNodeWithTag("narration_read").performClick()
        compose.onNodeWithTag("narration_script").assertTextEquals(script.value)
        compose.onNodeWithText("Cerrar").performClick()
        compose.onNodeWithTag("narration_script").assertDoesNotExist()
    }

    @Test fun recoveryReadsOnlyCatalogTextAndClosesActivePlayback() {
        val events = mutableListOf<String>()
        val course = PracticeCourse.PERCENTAGE
        val task = course.openResponse()
        val rate = mutableStateOf(.8f)
        val factory: (android.content.Context) -> NarrationPlayer = {
            object : NarrationPlayer {
                override val preparing = false
                override var playing = false
                override val message: String? = null
                override fun play(text: String, speed: Float) {
                    events.add("$speed $text")
                    playing = true
                }
                override fun stop() { playing = false }
                override fun close() {
                    if (playing) events.add("closed")
                    stop()
                }
            }
        }
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                    RecoveryExplanation(course, rate)
                }
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("recovery_toggle")
        compose.onNodeWithTag("recovery_draft").performScrollTo().performTextReplacement("Mi borrador privado")
        click("narration_control")
        click("recovery_check")
        click("narration_control")
        click("recovery_toggle")
        compose.runOnIdle {
            assertEquals(listOf("0.8 ${task.prompt.forPracticeSpeech()}", "closed",
                "0.8 ${task.explanation.forPracticeSpeech()}", "closed"), events)
        }
    }
}
