package com.example.ui.components

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AccessibilitySettings
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.ui.theme.MentiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h568dp")
class KaleMethodNarrowUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun sessionControlsRemainReadableAndTouchFriendlyWithLargeText() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings(fontScale = 1.35f, highContrast = true)) {
                VerifiedMathPractice(
                    "kale-narrow-large-text",
                    PedagogicalStrategy.KOLB_EXPERIENCIAL,
                    null,
                    {}
                )
            }
        }

        compose.onNodeWithTag("kale_pace_picker").performScrollTo()
            .assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithText("Breve").performClick()
        compose.onNodeWithTag("kale_challenge_picker").performScrollTo()
            .assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithText("Con apoyo").performClick()

        compose.onNodeWithText("Ritmo: Breve").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Nivel: Con apoyo").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Sesión: Breve · 2 retos").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("verified_math_start").performScrollTo()
            .assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }
}
