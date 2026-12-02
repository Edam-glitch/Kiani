package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.MentiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric + Compose coverage for the recovered registration flow.
 *
 * The "22 años / universidad" path is the exact case that still needs a real
 * Firebase check with an authorised account; these tests only verify the local
 * form contract (validation, single submission and error recovery).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KianiOnboardingUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var submissions = 0
    private var lastNickname: String? = null
    private var lastAge: Int? = null
    private var lastGender: String? = null
    private var lastGrade: String? = null

    private fun setOnboarding(
        submitting: Boolean = false,
        saveError: String? = null,
        onChangeAccount: (() -> Unit)? = null
    ) {
        composeRule.setContent {
            MentiTheme {
                OnboardingScreen(
                    hapticsEnabled = false,
                    onComplete = { nickname, age, gender, grade ->
                        submissions += 1
                        lastNickname = nickname
                        lastAge = age
                        lastGender = gender
                        lastGrade = grade
                    },
                    submitting = submitting,
                    saveError = saveError,
                    onChangeAccount = onChangeAccount
                )
            }
        }
    }

    @Test
    fun `registration validates nickname age and grade before submitting once`() {
        setOnboarding()

        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.onNodeWithTag("onboarding_next_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("onboarding_nickname_input").performTextInput("Sofi")
        composeRule.onNodeWithTag("onboarding_next_button").performClick()

        composeRule.onNodeWithTag("onboarding_next_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("onboarding_age_input").performTextInput("7")
        composeRule.onNodeWithTag("onboarding_next_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("onboarding_age_input").performTextClearance()
        composeRule.onNodeWithTag("onboarding_age_input").performTextInput("22")
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.onNodeWithTag("onboarding_next_button").performClick()

        composeRule.onNodeWithTag("onboarding_next_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("grade_universitario").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_next_button").performClick()

        composeRule.runOnIdle {
            assertEquals(1, submissions)
            assertEquals("Sofi", lastNickname)
            assertEquals(22, lastAge)
            assertEquals("prefiero_no_responder", lastGender)
            assertEquals("universitario", lastGrade)
        }
    }

    @Test
    fun `back navigation preserves entered nickname and never submits`() {
        setOnboarding()

        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.onNodeWithTag("onboarding_nickname_input").performTextInput("Pipe")
        composeRule.onNodeWithTag("onboarding_back_button").performClick()
        composeRule.onNodeWithTag("onboarding_next_button").performClick()

        composeRule.onNodeWithTag("onboarding_nickname_input").assertTextContains("Pipe")
        composeRule.runOnIdle { assertEquals(0, submissions) }
    }

    @Test
    fun `save error offers retry and account change without hiding the form`() {
        var changedAccount = false
        setOnboarding(
            saveError = "No pudimos guardar tu perfil. Revisa tu conexión.",
            onChangeAccount = { changedAccount = true }
        )

        composeRule.onNodeWithTag("onboarding_save_error").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_retry_button").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_change_account_button").performClick()
        composeRule.runOnIdle {
            assertTrue(changedAccount)
            assertEquals(0, submissions)
        }
    }

    @Test
    fun `submitting state blocks duplicate taps and reports progress`() {
        setOnboarding(submitting = true)

        composeRule.onNodeWithText("Guardando tu perfil…").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_next_button").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(0, submissions) }
    }
}
