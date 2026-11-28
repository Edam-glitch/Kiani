package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.ThemeMode
import com.example.ui.screens.ProfileAccessibilityCard
import com.example.ui.theme.MentiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class ProfileAccessibilityParityTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun sharedSettingsRespondToChangesWithoutCloudAccount() {
        composeRule.setContent {
            var settings by remember { mutableStateOf(AccessibilitySettings()) }
            MentiTheme(accessibility = settings) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ProfileAccessibilityCard(settings, unlockedCustomThemes = false,
                        onSetThemeMode = { settings = settings.copy(themeMode = it) },
                        onSetHighContrast = { settings = settings.copy(highContrast = it) },
                        onSetFontStyle = { settings = settings.copy(fontStyle = it) },
                        onSetFontScale = { settings = settings.copy(fontScale = it) },
                        onSetHaptics = { settings = settings.copy(hapticsEnabled = it) },
                        onSetAccentTheme = {})
                }
            }
        }
        composeRule.onNodeWithTag("theme_mode_${ThemeMode.DARK.key}").performScrollTo().performClick().assertIsSelected()
        composeRule.onNodeWithTag("high_contrast_switch").performScrollTo().performClick().assertIsOn()
        composeRule.onNodeWithTag("font_style_readable").performScrollTo().performClick().assertIsSelected()
        composeRule.onNodeWithTag("font_scale_Grande").performScrollTo().performClick().assertIsSelected()
    }
}
