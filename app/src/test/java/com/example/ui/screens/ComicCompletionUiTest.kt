package com.example.ui.screens

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.ui.components.WaterJourneyComic
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class ComicCompletionUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun completionAndReplayAreIsolatedWhenSwitchingStudents() {
        val comic = WaterJourneyComic.content
        fun key(id: String) = "$id:${comic.activityId}:${comic.activityVersion}"
        val reading = RuntimeEnvironment.getApplication()
            .getSharedPreferences("kiani_manga_reading", Context.MODE_PRIVATE)
        reading.edit().putInt(key("ana"), ComicBookmark.CHALLENGE).putInt(key("luz"), 1).apply()
        val owner = mutableStateOf("ana")
        compose.setContent {
            DiagnosticBankLab(onClose = {}, profileId = owner.value, openWaterComic = true)
        }
        compose.onNodeWithTag("manga_option_${WaterJourneyComic.correctId}").performScrollTo().performClick()
        compose.onNodeWithTag("manga_submit").performClick()
        compose.onNodeWithText("¡Descubriste el ciclo!").assertIsDisplayed()
        compose.runOnIdle {
            assertFalse(reading.contains(key("ana")))
            assertTrue(reading.getBoolean(key("ana") + ":read", false))
            assertEquals(1, reading.getInt(key("luz"), -1))
            assertFalse(reading.contains(key("luz") + ":read"))
            owner.value = "luz"
        }
        compose.onNodeWithText("Viñeta 2 de 3").assertIsDisplayed()
        compose.runOnIdle { owner.value = "ana" }
        compose.onNodeWithText("Viñeta 1 de 3").assertIsDisplayed()
        compose.onNodeWithText("¡Descubriste el ciclo!").assertDoesNotExist()
    }
}
