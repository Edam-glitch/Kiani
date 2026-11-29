package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.preferences.GuestProgress
import com.example.ui.components.KianiStudyJourney
import com.example.ui.screens.GuestLocalTutorPanel
import com.example.ui.theme.MentiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class KianiStudyJourneyUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun trailOpensActualClassAndDisabledActionCannotFire() {
        var opens = 0
        compose.setContent {
            MentiTheme {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.KianiTrailNode(
                        title = "Fracciones", category = "Matemáticas", detail = "Partes de un todo",
                        status = "Repaso recomendado", completed = true, recommended = true, index = 0,
                        onClick = { opens++ }
                    )
                    com.example.ui.components.KianiActionButton(onClick = { opens += 100 }, enabled = false) {
                        androidx.compose.material3.Text("Siguiente")
                    }
                }
            }
        }
        compose.onNodeWithText("Fracciones").performClick()
        compose.onNodeWithText("Siguiente").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(1, opens) }
    }

    @Test fun journeyPreservesRealProgressAndBothActions() {
        var continued = 0
        var visited = 0
        compose.setContent {
            MentiTheme {
                KianiStudyJourney(null, "Fracciones", "Practica a tu ritmo", 2, 14,
                    onContinue = { continued++ }, onVisit = { visited++ })
            }
        }
        compose.onNodeWithText("2 de 14 clases completadas").assertIsDisplayed()
        compose.onNodeWithTag("guest_discover").performClick()
        compose.onNodeWithText("Visitar a Mochi").performClick()
        compose.runOnIdle { assertEquals(1, continued); assertEquals(1, visited) }
    }

    @Test fun tutorKeepsComposerAccessibleWithoutSendingEmptyInput() {
        compose.setContent {
            MentiTheme {
                Box(Modifier.fillMaxSize()) {
                    GuestLocalTutorPanel(GuestProgress(), onChange = {})
                }
            }
        }
        compose.onNodeWithTag("guest_tutor_input").assertIsDisplayed().performTextInput("Fracciones")
        compose.onNodeWithTag("guest_tutor_send").assertIsEnabled()
    }
}
