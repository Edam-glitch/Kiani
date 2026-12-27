package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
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
class GardenChainUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectedOrganismRestoresItsRoleAndOnlyItsEnergyTransfers() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("ecosystem", onExit = {}, modifier = Modifier.fillMaxSize())
            }
        }
        fun click(label: String) = compose.onNodeWithText(label).performScrollTo().performClick()
        fun script(expected: String) {
            click("Leer cadena")
            compose.onNodeWithTag("garden_script").assertIsDisplayed().assertTextContains(expected)
            compose.onNodeWithText("Cerrar").performClick()
        }
        val leaves = "La oruga obtiene energía al comer las hojas de la planta"
        val bird = "El ave obtiene energía al comer la oruga"
        script("Planta. Productora. Usa la luz solar para fabricar azúcares por fotosíntesis. $leaves")
        click("Oruga")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Oruga").assertIsSelected()
        script("Oruga. Consumidora primaria. Se alimenta de la productora. $leaves. $bird")
        click("Ave")
        script("Ave. Consumidora secundaria. Se alimenta de la consumidora primaria. $bird")
    }
}
