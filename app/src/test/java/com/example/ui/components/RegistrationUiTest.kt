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
import com.example.data.model.StudentProfile
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.screens.OnboardingScreen
import com.example.ProtectedLearningEntry
import com.example.ui.theme.MentiTheme
import com.example.ui.viewmodel.DashboardData
import com.example.ui.viewmodel.ProfileSyncFailure
import com.example.ui.viewmodel.SyncState
import com.example.ui.viewmodel.allowsProtectedLearning
import com.example.ui.viewmodel.opensProtectedLearningAutomatically
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class RegistrationUiTest {
    @get:Rule val compose = createComposeRule()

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

    @Test fun requestsReviewAndRetriesTheSameRegistration() {
        var reviews = 0
        var submissions = 0
        val message = mutableStateOf<String?>(null)
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OnboardingScreen(
                    hapticsEnabled = false,
                    draft = StudentProfile(userId = "student", nickname = "Luz Ágil", age = 22, grade = "universitario"),
                    saveError = message.value,
                    onRequestReview = if (message.value == "REG-PERM") {
                        {
                            reviews++
                            message.value = "Solicitud registrada"
                        }
                    } else null,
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
        compose.onNodeWithText("Solicitar revisión").assertIsDisplayed().performClick()
        compose.onNodeWithText("Solicitud registrada").assertIsDisplayed()
        compose.onNodeWithText("Solicitar revisión").assertDoesNotExist()
        next.performClick()
        compose.runOnIdle {
            assertEquals(1, reviews)
            assertEquals(2, submissions)
        }
    }

    @Test fun protectedLearningEntryOffersLearningBeforeSynchronizedProfileSetup() {
        val actions = mutableListOf<String>()
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                ProtectedLearningEntry(
                    onOpenLibrary = { actions += "local" },
                    onConfigureProfile = { actions += "setup" },
                    onChangeAccount = { actions += "account" }
                )
            }
        }
        compose.onNodeWithText("Abrir biblioteca").assertIsDisplayed().performClick()
        compose.onNodeWithText("Configurar perfil sincronizado").assertIsDisplayed().performClick()
        compose.onNodeWithText("Cambiar cuenta").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(listOf("local", "setup", "account"), actions) }
    }

    @Test fun protectedLearningDoesNotRequireRegistrationApprovalOrReplaceACompleteProfile() {
        assertTrue(SyncState.Ready(DashboardData()).opensProtectedLearningAutomatically())
        assertTrue(SyncState.Ready(DashboardData(profile = StudentProfile())).opensProtectedLearningAutomatically())
        assertFalse(SyncState.Ready(DashboardData(profile = StudentProfile(onboardingCompleted = true)))
            .opensProtectedLearningAutomatically())
        assertTrue(SyncState.Loading.allowsProtectedLearning())
        assertTrue(SyncState.Error(ProfileSyncFailure.PERMISSION).allowsProtectedLearning())
        assertFalse(SyncState.Error(ProfileSyncFailure.AUTH).allowsProtectedLearning())
    }
}
