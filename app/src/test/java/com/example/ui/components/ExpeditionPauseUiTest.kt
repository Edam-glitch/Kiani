package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExpeditionPauseUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun pausedReviewResumesAndCorrectAnswerRestoresLives() {
        compose.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                MochiArcadeSection(5L, 4L, "student")
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun choose(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()
        click("arcade_expedition")
        for (tile in listOf(1, 2, 1, 6, 6, 6)) click("expedition_tile_$tile")
        choose("Aprender y recuperar vidas")
        choose("Ave")
        compose.onNodeWithText("Recuperar 3 vidas").assertDoesNotExist()
        choose("Pausar")
        click("arcade_expedition")
        compose.onNodeWithText("Revisa la explicación y vuelve a elegir.").performScrollTo().assertIsDisplayed()
        choose("Planta")
        choose("Recuperar 3 vidas")
        compose.onNodeWithTag("expedition_lives").assertTextContains("♥ ♥ ♥", substring = true)
        compose.onNodeWithTag("expedition_tile_2").assertIsEnabled()
    }
}
