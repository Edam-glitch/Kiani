package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.preferences.GuestProgress
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.screens.GuestHomeScreen
import com.example.ui.theme.MentiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class GuestNavigationParityTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun guestUsesSameFiveTabsAndPreservesLearningSubtab() {
        composeRule.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                GuestHomeScreen(progress = GuestProgress(active = true),
                    onChange = {}, onExit = {}, onReset = {}, error = null)
            }
        }
        listOf(ROUTE_HOME, ROUTE_LEARN, ROUTE_PET, ROUTE_TUTOR, ROUTE_PROFILE).forEach {
            composeRule.onNodeWithTag("nav_tab_$it").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("nav_tab_learn").performClick()
        composeRule.onNodeWithTag("guest_knowledge").performClick()
        composeRule.onNodeWithText("Biblioteca de conocimientos").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_tutor").performClick()
        composeRule.onNodeWithText("Tutor Kiani").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_learn").performClick()
        composeRule.onNodeWithText("Biblioteca de conocimientos").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_pet").performClick()
        composeRule.onNodeWithTag("pet_room_casa").assertIsDisplayed()
        composeRule.onNodeWithTag("pet_room_tienda").assertExists()
        composeRule.onNodeWithTag("pet_room_sala_juegos").assertExists()
        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        composeRule.onNodeWithText("Mi perfil").assertIsDisplayed()
    }
}
