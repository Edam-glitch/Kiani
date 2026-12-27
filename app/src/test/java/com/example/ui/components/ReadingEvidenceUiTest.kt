package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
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
class ReadingEvidenceUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun distinguishesInferenceFromEvidenceAndRestoresSelections() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("main-idea", onExit = {}, modifier = Modifier.fillMaxSize())
            }
        }
        fun click(label: String) = compose.onNodeWithText(label).performScrollTo().performClick()
        fun checkFeedback(prefix: String) {
            click("Comprobar evidencias")
            compose.onNodeWithText(prefix, substring = true).performScrollTo().assertIsDisplayed()
        }
        click("Compraron herramientas")
        checkFeedback("El texto no dice")
        click("Compraron herramientas")
        click("Recogieron residuos")
        checkFeedback("Te falta una pista")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Recogieron residuos").assertIsSelected()
        click("Organizaron una jornada de limpieza")
        click("Cuidaron las zonas verdes")
        checkFeedback("Los vecinos colaboraron")
        click("Leer comentario")
        compose.onNodeWithTag("evidence_script").assertIsDisplayed()
        compose.onNodeWithText("Cerrar").performClick()
        click("Repetir lectura")
        compose.onNodeWithTag("evidence_read").assertDoesNotExist()
    }
}
