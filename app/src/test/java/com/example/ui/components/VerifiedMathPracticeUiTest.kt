package com.example.ui.components

import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.ThemeMode
import com.example.ui.theme.MentiTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.domain.pedagogy.PedagogicalStrategy
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class VerifiedMathPracticeUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun incorrectAnswerLeadsToReinforcementAndVerifiedReview() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings(themeMode = ThemeMode.DARK, fontScale = 1.35f)) {
                VerifiedMathPractice("math-ui-test", PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {})
            }
        }
        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("10")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithText("Respuesta incorrecta").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()

        compose.onNodeWithText("¿Cuánto es el 25 % de 40?").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("10")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithText("Respuesta correcta").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithText("1 de 2 respuestas correctas").performScrollTo().assertIsDisplayed()
    }
}
