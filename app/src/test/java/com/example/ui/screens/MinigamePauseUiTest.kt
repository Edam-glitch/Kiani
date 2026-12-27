package com.example.ui.screens

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.model.AdaptiveMinigame
import com.example.data.model.MinigameRound
import com.example.ui.viewmodel.MinigameUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class MinigamePauseUiTest {
    @get:Rule val compose = createComposeRule()
    private val advances = mutableListOf<Boolean>()
    private var exits = 0

    private fun open(): StateRestorationTester {
        val round = MinigameRound("¿Cuánto es dos más dos?", "Piensa", listOf("3", "4"), "4", "Bien", "Revisa la suma")
        val game = AdaptiveMinigame("Sumas", "math", "Cálculo", "Práctica", "Reto", "Vamos", listOf(round))
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MinigameScreen(MinigameUiState(game = game), null, 3.0, false, { advances.add(it) }, { exits++ })
        }
        return restoration
    }

    @Test fun pauseRestoresFeedbackWithoutAwardingOrChangingTheAnswer() {
        val restoration = open()
        compose.onNodeWithTag("minigame_option_0").performScrollTo().performClick()
        compose.onNodeWithText("Pausar").performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("minigame_next_button").assertDoesNotExist()
        compose.onNodeWithText("Reanudar partida").performClick()
        compose.onNodeWithText("Revisa la suma").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("minigame_option_1").performScrollTo().performClick()
        compose.onNodeWithTag("minigame_next_button").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(listOf(false), advances)
            assertEquals(0, exits)
        }
    }

    @Test fun leavingBeforeAnswerDoesNotSubmitARound() {
        open()
        compose.onNodeWithText("Pausar").performClick()
        compose.onNodeWithTag("minigame_option_0").assertDoesNotExist()
        compose.onNodeWithText("Salir del minijuego").performClick()
        compose.runOnIdle {
            assertEquals(1, exits)
            assertEquals(emptyList<Boolean>(), advances)
        }
    }
}
