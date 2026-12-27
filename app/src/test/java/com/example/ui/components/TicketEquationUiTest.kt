package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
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
class TicketEquationUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun bothSidesStayEqualAfterRestorationAndVerification() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("equations", onExit = {}, modifier = Modifier.fillMaxSize())
            }
        }
        fun show(text: String) = compose.onNodeWithText(text).performScrollTo().assertIsDisplayed()
        show("3x + 6 = 30")
        show("Restar 6 a ambos lados").performClick()
        restoration.emulateSavedInstanceStateRestore()
        show("3x + 6 − 6 = 30 − 6")
        show("3x = 24")
        show("Dividir ambos lados entre 3").performClick()
        show("3x ÷ 3 = 24 ÷ 3")
        show("x = 8")
        show("Leer paso").performClick()
        compose.onNodeWithTag("ticket_script").assertTextContains(
            "Dividimos ambos lados entre tres. Cada entrada cuesta 8.")
        compose.onNodeWithText("Cerrar").performClick()
        show("Comprobar el precio").performClick()
        show("3 × 8 + 6 = 30")
        show("30 = 30")
        show("Reiniciar ecuación").performClick()
        show("3x + 6 = 30")
    }
}
