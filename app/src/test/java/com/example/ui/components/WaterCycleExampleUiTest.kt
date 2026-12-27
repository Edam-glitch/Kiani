package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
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
class WaterCycleExampleUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun followsTheLakeCycleWithoutEnteringTheDiagnostic() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("water_cycle", onExit = {}, modifier = Modifier.fillMaxSize())
            }
        }
        fun click(label: String) = compose.onNodeWithText(label).performScrollTo().performClick()
        fun panel(number: Int, process: String) {
            val current = WaterJourneyComic.content.panels[number - 1]
            compose.onNodeWithContentDescription(current.sceneDescription).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Viñeta $number de 3").assertTextContains(process, substring = true)
            click("Leer viñeta")
            compose.onNodeWithTag("water_panel_script")
                .assertTextContains(current.sceneDescription, substring = true)
                .assertTextContains(process, substring = true)
            compose.onNodeWithText("Cerrar").performClick()
        }
        panel(1, "evaporación")
        click("Siguiente viñeta")
        restoration.emulateSavedInstanceStateRestore()
        panel(2, "condensación")
        click("Siguiente viñeta")
        panel(3, "precipitación")
        click("Repetir recorrido")
        panel(1, "evaporación")
    }
}
