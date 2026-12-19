package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.theme.MentiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class OpenMaicFractionLessonUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun validatedGeneratedContentUsesExistingReaderAndNativeCorrectAnswers() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                Box(Modifier.fillMaxSize()) {
                    OfflineLessonReader(id = "fractions", onExit = {}, modifier = Modifier.fillMaxSize())
                }
            }
        }
        compose.onNodeWithText("Fracciones equivalentes").assertIsDisplayed()
        compose.onNodeWithTag("offline_next").performClick()
        for (correctIndex in listOf(1, 3, 2)) {
            compose.onNodeWithTag("offline_option_$correctIndex").performScrollTo().performClick()
            compose.onNodeWithTag("offline_next").performClick()
            compose.onNodeWithTag("offline_next").performClick()
        }
        compose.onNodeWithText("3 de 3 respuestas correctas").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Puedes repetir esta práctica las veces que quieras. No modifica tus notas ni tus Koins.")
            .performScrollTo().assertIsDisplayed()
    }
}
