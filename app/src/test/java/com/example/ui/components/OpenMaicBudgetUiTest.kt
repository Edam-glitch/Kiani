package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.domain.pedagogy.KaleMediaMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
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
class OpenMaicBudgetUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun reserveChangesAvailableBalanceAndSurvivesRestoration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("budget", onExit = {}, modifier = Modifier.fillMaxSize(),
                    preferredMedia = KaleMediaMode.EXAMPLE)
            }
        }
        fun balance(reserve: Int, available: Int) {
            compose.onNodeWithText("Reserva: $reserve").performScrollTo()
                .assertIsDisplayed().assertTextContains("Disponible: $available")
        }
        balance(70, 150)
        compose.onNodeWithText("Reservar 50 más").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        balance(120, 100)
        compose.onNodeWithText("Volver al ejemplo").performScrollTo().performClick()
        balance(70, 150)
    }
}
