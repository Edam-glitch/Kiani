package com.example.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.runtime.mutableStateOf
import com.example.ClassicEntry
import com.example.entryStep
import com.example.data.model.StudentProfile
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.MentiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class RegistrationUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun comenzarDoesNotRequireGoogleConfiguration() {
        var started = 0
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                AuthScreen(onAuthSuccess = { error("Google not expected") },
                    onBeginLocal = { started++ }, googleAvailable = false)
            }
        }
        compose.onNodeWithTag("google_sign_in_button").assertDoesNotExist()
        compose.onNodeWithTag("begin_local").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, started) }
    }

    @Test fun unifiedWelcomeKeepsRecoveryAndHistoricalAccessOptional() {
        var start=0;var recover=0;var legacy=0
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                AuthScreen(onAuthSuccess={error("Unexpected Google exchange")},onBeginLocal={start++},
                    googleAvailable=false,onRecoverKiani={recover++},onLegacyAccess={legacy++})
            }
        }
        compose.onNodeWithText("Declaro que tengo 18 años o más").assertDoesNotExist()
        compose.onNodeWithTag("google_sign_in_button").assertDoesNotExist()
        compose.onNodeWithTag("recover_kiani").performScrollTo().performClick()
        compose.onNodeWithTag("legacy_access").performScrollTo().performClick()
        compose.onNodeWithTag("begin_local").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(1,1,1),listOf(start,recover,legacy)) }
    }

    @Test fun verifiesInputAndAllowsChangingAccountBeforeAnError() {
        var signOuts = 0
        var submitted: List<Any>? = null
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OnboardingScreen(false, { nickname, age, gender, grade ->
                    submitted = listOf(nickname, age, gender, grade)
                },
                    onChangeAccount = { signOuts++ })
            }
        }
        compose.onNodeWithText("Cambiar cuenta").assertIsDisplayed().performClick()
        assertEquals(1, signOuts)
        val next = compose.onNodeWithTag("onboarding_next_button")
        next.performClick()
        compose.onNodeWithTag("onboarding_nickname_input").performScrollTo().performTextReplacement("luz@example.com")
        next.assertIsNotEnabled()
        compose.onNodeWithTag("onboarding_nickname_input").performTextReplacement("Luz Ágil")
        next.performClick()
        compose.onNodeWithTag("onboarding_age_input").performScrollTo().performTextReplacement("9")
        next.assertIsNotEnabled()
        compose.onNodeWithTag("onboarding_age_input").performTextReplacement("10")
        compose.onNodeWithText("El registro de menores requiere autorización. La IA en línea está desactivada.")
            .performScrollTo().assertIsDisplayed()
        next.performClick()
        next.performClick()
        next.assertIsNotEnabled()
        compose.onNodeWithTag("grade_primaria").performScrollTo().performClick()
        next.performClick()
        compose.runOnIdle {
            assertEquals(listOf("Luz Ágil", 10, "prefiero_no_responder", "primaria"), submitted)
        }
    }

    @Test fun retriesRegistrationWithoutAnAdministrativeRequest() {
        var submissions = 0
        val message = mutableStateOf<String?>(null)
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OnboardingScreen(
                    hapticsEnabled = false,
                    draft = StudentProfile(userId = "student", nickname = "Luz Ágil", age = 22, grade = "universitario"),
                    saveError = message.value,
                    onComplete = { nickname, age, _, grade ->
                        assertEquals(listOf("Luz Ágil", 22, "universitario"), listOf(nickname, age, grade))
                        submissions++
                        message.value = "REG-PERM"
                    }
                )
            }
        }
        val next = compose.onNodeWithTag("onboarding_next_button")
        repeat(5) { next.performClick() }
        compose.onNodeWithTag("onboarding_save_error").assertIsDisplayed()
        compose.onNodeWithText("Solicitar revisión").assertDoesNotExist()
        compose.onNodeWithText("Aprender sin conexión").assertDoesNotExist()
        compose.onNodeWithText("Biblioteca sin conexión").assertDoesNotExist()
        next.performClick()
        compose.runOnIdle {
            assertEquals(2, submissions)
        }
    }

    @Test fun classicEntryResumesOnlyTheStepsStillPending() {
        val newProfile: StudentProfile? = null
        val completedRegistration = StudentProfile(onboardingCompleted = true)
        val returningStudent = completedRegistration.copy(testCompleted = true)
        assertEquals(ClassicEntry.REGISTRATION, newProfile.entryStep())
        assertEquals(ClassicEntry.REGISTRATION, StudentProfile(testCompleted = true).entryStep())
        assertEquals(ClassicEntry.DIAGNOSTIC, completedRegistration.entryStep())
        assertEquals(ClassicEntry.HOME, returningStudent.entryStep())
        assertEquals(ClassicEntry.DIAGNOSTIC, returningStudent.entryStep(retakingTest = true))
    }
}
