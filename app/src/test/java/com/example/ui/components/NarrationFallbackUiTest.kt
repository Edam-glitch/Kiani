package com.example.ui.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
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
}
