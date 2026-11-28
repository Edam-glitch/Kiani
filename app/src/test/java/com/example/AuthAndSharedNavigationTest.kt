package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.MentiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h640dp")
class AuthAndSharedNavigationTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun guestEntryWorksWithoutGoogleAtLargeTextSize() {
        var entered = 0
        var google = 0
        composeRule.setContent {
            MentiTheme(accessibility = AccessibilitySettings(fontScale = 1.3f)) {
                AuthScreen(onAuthSuccess = { google++ }, onGuest = { entered++ }, googleAvailable = false)
            }
        }
        val guest = composeRule.onNodeWithTag("guest_enter").performScrollTo()
        guest.assertIsEnabled()
        composeRule.onNodeWithTag("google_sign_in_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("google_unavailable").performScrollTo().assertIsDisplayed()
        guest.performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(1, entered); assertEquals(0, google) }
    }

    @Test fun sameRouteGraphPreservesDestinationStateAndBlocksOverlayNavigation() {
        var overlay by mutableStateOf(false)
        composeRule.setContent {
            MentiTheme {
                val nav = rememberNavController()
                val entry by nav.currentBackStackEntryAsState()
                val snackbar = remember { SnackbarHostState() }
                KianiNavigationFrame(entry?.destination?.route ?: ROUTE_HOME,
                    { nav.navigateKianiTab(it) }, snackbar, overlayVisible = overlay) {
                    KianiRouteHost(nav) { route ->
                        var count by rememberSaveable { mutableIntStateOf(0) }
                        Column {
                            Text("route:$route")
                            androidx.compose.material3.Button(onClick = { count++ }) { Text("count:$count") }
                        }
                    }
                }
            }
        }
        composeRule.onNodeWithTag("nav_tab_learn").performClick()
        composeRule.onNodeWithText("count:0").performClick()
        composeRule.onNodeWithTag("nav_tab_tutor").performClick()
        composeRule.onNodeWithTag("nav_tab_learn").performClick()
        composeRule.onNodeWithText("count:1").assertIsDisplayed()
        composeRule.runOnIdle { overlay = true }
        composeRule.onNodeWithTag("nav_tab_home").assertDoesNotExist()
        composeRule.runOnIdle { overlay = false }
        composeRule.onNodeWithText("route:learn").assertIsDisplayed()
        composeRule.onNodeWithText("count:1").assertIsDisplayed()
    }
}
