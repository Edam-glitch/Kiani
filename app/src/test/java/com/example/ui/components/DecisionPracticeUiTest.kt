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
class DecisionPracticeUiTest {
    @get:Rule val compose = createComposeRule()

    private fun open(id: String): StateRestorationTester {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader(id, onExit = {}, modifier = Modifier.fillMaxSize())
            }
        }
        return restoration
    }

    private fun click(label: String) = compose.onNodeWithText(label).performScrollTo().performClick()

    @Test fun libraryIncludesAbsentNeighborsAndChecksAttendance() {
        val restoration = open("citizenship")
        click("Votar solo entre asistentes")
        compose.onNodeWithText("Siguiente decisión").assertDoesNotExist()
        click("Leer caso")
        compose.onNodeWithTag("decision_script").assertTextContains("quedarían fuera", substring = true)
        compose.onNodeWithText("Cerrar").performClick()
        click("Aceptar propuestas por escrito")
        click("Siguiente decisión")
        click("Ambos horarios y sus costos")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Decisión 2 de 3").performScrollTo().assertIsDisplayed()
        click("Siguiente decisión")
        click("Contar los votos iniciales")
        compose.onNodeWithText("Repetir caso").assertDoesNotExist()
        click("Revisar la asistencia tras un mes")
        click("Repetir caso")
        compose.onNodeWithText("Decisión 1 de 3").assertExists()
        compose.onNodeWithText("Siguiente decisión").assertDoesNotExist()
    }

    @Test fun scholarshipUsesAnIndependentChannelBeforeReporting() {
        open("digital_safety")
        click("Responder al remitente")
        compose.onNodeWithText("Siguiente decisión").assertDoesNotExist()
        click("Consultar el portal habitual")
        click("Siguiente decisión")
        click("Reenviarlo al grupo")
        compose.onNodeWithText("Repetir caso").assertDoesNotExist()
        click("Reportar fraude y bloquear")
        click("Repetir caso")
        compose.onNodeWithText("Decisión 1 de 2").assertExists()
    }
}
