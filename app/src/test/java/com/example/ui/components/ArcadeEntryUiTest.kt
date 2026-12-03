package com.example.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArcadeEntryUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showsAllFiveGamesAndOnlyLaunchesInstalledPacks() {
        val available = setOf(Arcade3DGame.HEIST, Arcade3DGame.OBBY)
        val launched = mutableListOf<Arcade3DGame>()
        compose.setContent {
            MaterialTheme { Arcade3DMenu(available, feedback = null, onLaunch = { launched.add(it) }) }
        }
        Arcade3DGame.entries.forEach { game ->
            val button = compose.onNodeWithTag("arcade_3d_${game.id}")
            if (game in available) button.assertIsEnabled().performClick()
            else button.assertIsNotEnabled()
        }
        assertEquals(listOf(Arcade3DGame.OBBY, Arcade3DGame.HEIST), launched)
    }
}
