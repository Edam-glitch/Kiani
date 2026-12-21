package com.example.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.preferences.AccessibilitySettings
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.ui.theme.MentiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class KaleTeacherPauseUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun pauseRemovesExerciseControlsAndResumesSameAnswerWithoutPenalty() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings(fontScale = 1.35f)) {
                VerifiedMathPractice("kale-pause", PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {})
            }
        }
        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.onNodeWithTag("narration_speed").performScrollTo().performClick()
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("15")
        compose.onNodeWithTag("kale_teacher_pause").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_check").assertDoesNotExist()
        compose.onNodeWithTag("narration_control").assertDoesNotExist()
        compose.onNodeWithTag("kale_teacher_resume").performScrollTo().performClick()
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
        compose.onNodeWithText("15").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithText("Respuesta correcta").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("narration_control").assertTextContains("Escuchar explicación", substring = true)
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("narration_control").assertTextContains("Escuchar reto", substring = true)
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
    }
}
