package com.example.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.preferences.AccessibilitySettings
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.PracticeSchedule
import com.example.domain.pedagogy.KaleMediaMode
import com.example.ui.theme.MentiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class KaleMethodUiTest {
    @get:Rule val compose = createComposeRule()

    private fun practiceAcrossGrades(
        course: PracticeCourse, prefix: String, guidance: String,
        verify: (finish: (String) -> Unit, switchGrade: (String) -> Unit) -> Unit
    ) {
        val prefs = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
        fun owner(grade: String) = PracticeSchedule.owner(prefs, "$prefix-focus-a", grade)
        var learner by mutableStateOf(owner("primaria"))
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                androidx.compose.runtime.key(learner) {
                    VerifiedMathPractice(learner, PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {},
                        course, retryGuidance = guidance)
                }
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun finish(answer: String) {
            click("verified_math_start")
            for (option in listOf(1, 2)) {
                click("verified_choice_$option")
                click("verified_math_check")
                click("verified_math_next")
            }
            compose.onNodeWithTag("verified_open_answer").performScrollTo().performTextInput(answer)
            click("verified_math_check")
            click("verified_math_next")
            compose.runOnIdle { learner = "$prefix-focus-b" }
            compose.onNodeWithTag("${prefix}_retry_focus").assertDoesNotExist()
        }
        fun switchGrade(grade: String) {
            compose.runOnIdle { learner = owner(grade) }
        }
        verify(::finish, ::switchGrade)
    }

    @Test fun firstAidReviewClearsAfterReportingTheHazard() =
        practiceAcrossGrades(PracticeCourse.FIRST_AID, "first_aid", "Revisa el aviso.") { finish, switchGrade ->
            val review = com.example.domain.pedagogy.FirstAidFocus.HAZARD
            finish("Desde un lugar seguro daría la ubicación a emergencias.")
            switchGrade("secundaria")
            compose.onNodeWithTag("first_aid_retry_focus").assertDoesNotExist()
            switchGrade("primaria")
            compose.onNodeWithTag("first_aid_retry_focus").assertTextEquals(review.prompt)
            compose.onNodeWithTag("first_aid_retry_toggle").performScrollTo().performClick()
            compose.onNodeWithTag("first_aid_retry_example").assertTextEquals(review.example)
            finish("Desde un lugar seguro daría la ubicación a emergencias y describiría el peligro.")
            switchGrade("primaria")
            compose.onNodeWithTag("mochi_retry_guidance").assertExists()
            compose.onNodeWithTag("first_aid_retry_focus").assertDoesNotExist()
            compose.onNodeWithTag("first_aid_retry_control").assertDoesNotExist()
        }

    @Test fun citizenshipReviewDisappearsAfterCorrectingThePlan() =
        practiceAcrossGrades(PracticeCourse.CITIZENSHIP, "citizenship", "Revisa el desacuerdo.") { finish, switchGrade ->
            val review = com.example.domain.pedagogy.CitizenshipFocus.AGREEMENT
            finish("Escucharía con respeto.")
            switchGrade("secundaria")
            compose.onNodeWithTag("citizenship_retry_focus").assertDoesNotExist()
            switchGrade("primaria")
            compose.onNodeWithTag("citizenship_retry_focus").assertTextEquals(review.prompt)
            compose.onNodeWithTag("citizenship_retry_toggle").performScrollTo().performClick()
            compose.onNodeWithTag("citizenship_retry_example").assertTextEquals(review.example)
            finish("Escucharía con respeto y propondría un acuerdo.")
            switchGrade("primaria")
            compose.onNodeWithTag("mochi_retry_guidance").assertExists()
            compose.onNodeWithTag("citizenship_retry_focus").assertDoesNotExist()
            compose.onNodeWithTag("citizenship_retry_control").assertDoesNotExist()
        }

    @Test fun problemReviewDisappearsAfterCorrectingThePlan() =
        practiceAcrossGrades(PracticeCourse.PROBLEM_SOLVING, "problem", "Revisa tu plan.") { finish, switchGrade ->
            val review = com.example.domain.pedagogy.ProblemFocus.REVIEW
            finish("Defino el objetivo y comparo opciones.")
            switchGrade("secundaria")
            compose.onNodeWithTag("problem_retry_focus").assertDoesNotExist()
            switchGrade("primaria")
            compose.onNodeWithTag("problem_retry_focus").assertTextEquals(review.prompt)
            compose.onNodeWithTag("problem_retry_toggle").performScrollTo().performClick()
            compose.onNodeWithTag("problem_retry_example").assertTextEquals(review.example)
            finish("Defino el objetivo y comparo opciones para revisar el resultado.")
            switchGrade("primaria")
            compose.onNodeWithTag("mochi_retry_guidance").assertExists()
            compose.onNodeWithTag("problem_retry_focus").assertDoesNotExist()
            compose.onNodeWithTag("problem_retry_control").assertDoesNotExist()
        }

    @Test fun savingsReviewDisappearsAfterCorrectingThePlan() =
        practiceAcrossGrades(PracticeCourse.SAVINGS, "savings", "Revisa tu plan.") { finish, switchGrade ->
            val review = com.example.domain.pedagogy.SavingsFocus.REVIEW
            finish("Defino meta, plazo y aporte.")
            switchGrade("secundaria")
            compose.onNodeWithTag("savings_retry_focus").assertDoesNotExist()
            switchGrade("primaria")
            compose.onNodeWithTag("savings_retry_focus").assertTextEquals(review.prompt)
            compose.onNodeWithTag("savings_retry_toggle").performScrollTo().performClick()
            compose.onNodeWithTag("savings_retry_example").assertTextEquals(review.example)
            finish("Defino meta, plazo y aporte para revisar el avance.")
            switchGrade("primaria")
            compose.onNodeWithTag("mochi_retry_guidance").assertExists()
            compose.onNodeWithTag("savings_retry_focus").assertDoesNotExist()
            compose.onNodeWithTag("savings_retry_control").assertDoesNotExist()
        }

    @Test fun safetyReviewDisappearsAfterChoosingOfficialChannel() =
        practiceAcrossGrades(PracticeCourse.DIGITAL_SAFETY, "safety", "Protege tus datos.") { finish, switchGrade ->
            val review = com.example.domain.pedagogy.SafetyFocus.CHANNEL
            finish("No comparto el código.")
            switchGrade("secundaria")
            compose.onNodeWithTag("safety_retry_focus").assertDoesNotExist()
            switchGrade("primaria")
            compose.onNodeWithTag("safety_retry_focus").assertTextEquals(review.prompt)
            compose.onNodeWithTag("safety_retry_toggle").performScrollTo().performClick()
            compose.onNodeWithTag("safety_retry_example").assertTextEquals(review.example)
            finish("No comparto el código y consulto la app oficial.")
            switchGrade("primaria")
            compose.onNodeWithTag("mochi_retry_guidance").assertExists()
            compose.onNodeWithTag("safety_retry_focus").assertDoesNotExist()
            compose.onNodeWithTag("safety_retry_control").assertDoesNotExist()
        }

    @Test fun budgetCorrectionClearsOnlyTheCurrentGradesRetry() =
        practiceAcrossGrades(PracticeCourse.BUDGET, "budget", "Revisa tu presupuesto.") { finish, switchGrade ->
            val balance = com.example.domain.pedagogy.BudgetFocus.BALANCE
            finish("Comparo gastos e ingresos.")
            switchGrade("secundaria")
            compose.onNodeWithTag("budget_retry_focus").assertDoesNotExist()
            finish("Los gastos reducen el saldo.")
            switchGrade("primaria")
            compose.onNodeWithTag("budget_retry_focus").assertTextEquals(balance.prompt)
            compose.onNodeWithTag("budget_retry_toggle").performScrollTo().performClick()
            compose.onNodeWithTag("budget_retry_example").assertTextEquals(balance.example)
            finish("Comparo gastos e ingresos para evitar una deuda.")
            switchGrade("primaria")
            compose.onNodeWithTag("mochi_retry_guidance").assertExists()
            for (part in listOf("focus", "toggle", "example", "control")) {
                compose.onNodeWithTag("budget_retry_$part").assertDoesNotExist()
            }
            switchGrade("secundaria")
            compose.onNodeWithTag("budget_retry_focus").assertTextEquals(
                com.example.domain.pedagogy.BudgetFocus.INCOME.prompt)
        }

    @Test fun readingFocusSurvivesReentryAndStaysWithTheLearner() =
        practiceAcrossGrades(PracticeCourse.READING, "reading", "Revisa las pistas.") { finish, switchGrade ->
            finish("La inferencia se basa en pistas del texto.")
            switchGrade("secundaria")
            compose.onNodeWithTag("reading_retry_focus").assertDoesNotExist()
            finish("Una suposición inventa algo.")
            switchGrade("secundaria")
            compose.onNodeWithTag("reading_retry_focus").assertTextContains("Busca dos detalles", substring = true)
            switchGrade("primaria")
            compose.onNodeWithTag("reading_retry_focus").assertTextContains("añade información", substring = true)
            finish("La inferencia usa pistas del texto y la suposición añade algo sin respaldo.")
            switchGrade("primaria")
            compose.onNodeWithTag("reading_retry_focus").assertDoesNotExist()
            switchGrade("secundaria")
            compose.onNodeWithTag("reading_retry_focus").assertTextContains("Busca dos detalles", substring = true)
        }

    @Test fun readingRetryUsesSavedGuidanceAndKeepsRehearsalSeparateFromTheFirstChallenge() {
        val course = PracticeCourse.READING
        val method = com.example.domain.pedagogy.KaleMethod.DOMINIO
        val previous = com.example.domain.pedagogy.KaleVerifiedEvidenceSnapshot(
            "reader", "verified_reading", 2L, 3L, method.strategy.key, method.key
        )
        val guidance = requireNotNull(previous.guidanceFor("reader", course))
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("reader", method.strategy, null, {}, course, retryGuidance = guidance)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.onNodeWithTag("reading_retry_feedback").assertDoesNotExist()
        click("reading_retry_guess")
        compose.onNodeWithTag("reading_retry_feedback").assertTextContains("Busca dos pistas", substring = true)
        click("reading_retry_evidence")
        compose.onNodeWithTag("reading_retry_feedback").assertTextContains("paraguas y los charcos", substring = true)
        click("verified_math_start")
        compose.onNodeWithTag("reading_retry_feedback").assertDoesNotExist()
        compose.onNodeWithTag("verified_choice_0").performScrollTo().assertIsDisplayed()
    }

    @Test fun recallHidesExplanationUntilLearnerRequestsIt() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings(fontScale = 1.35f)) {
                VerifiedMathPractice("kale-recall", PedagogicalStrategy.RECUPERACION_ACTIVA, null, {})
            }
        }
        compose.onNodeWithText(PracticeCourse.PERCENTAGE.rule).assertDoesNotExist()
        compose.onNodeWithTag("kale_reveal_example").performScrollTo().performClick()
        compose.onNodeWithText(PracticeCourse.PERCENTAGE.rule).performScrollTo().assertIsDisplayed()
    }

    @Test fun automaticPresentationCanBeChangedWithoutChangingAccessibility() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings(fontScale = 1.35f, highContrast = true)) {
                VerifiedMathPractice("kale-presentation", PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {})
            }
        }
        compose.onNodeWithText("Presentación activa: Guiada").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_presentation_picker").performScrollTo().performClick()
        compose.onNodeWithText("Enfocada").performClick()
        compose.onNodeWithText("Presentación activa: Enfocada").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("verified_math_start").performScrollTo().assertIsDisplayed()
    }

    @Test fun learnerCanChooseBriefSupportSessionWithoutTimers() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("kale-session-controls", PedagogicalStrategy.KOLB_EXPERIENCIAL, null, {})
            }
        }
        compose.onNodeWithText("Sesión: Completo · 3 retos").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_pace_picker").performScrollTo().performClick()
        compose.onNodeWithText("Breve").performClick()
        compose.onNodeWithText("Sesión: Breve · 2 retos").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_challenge_picker").performScrollTo().performClick()
        compose.onNodeWithText("Con apoyo").performClick()
        compose.onNodeWithText("Nivel: Con apoyo").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.onNodeWithText("Reto 1 de 2").performScrollTo().assertIsDisplayed()
    }

    @Test fun learnerCanChangeModeAndUseAnOptionalUngradedDraft() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("kale-draft", PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {},
                    PracticeCourse.READING)
            }
        }
        compose.onNodeWithTag("kale_method_picker").performScrollTo().performClick()
        compose.onNodeWithText("Lectura y escritura").performClick()
        compose.onNodeWithTag("kale_media_recommendation").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Formato recomendado: Texto y lectura").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_method_draft").performScrollTo().performTextInput("Busco la pista en el texto.")
        compose.onNodeWithText("Busco la pista en el texto.").assertIsDisplayed()
        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.onNodeWithTag("verified_choice_0").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_method_draft").assertDoesNotExist()
    }

    @Test fun automaticMethodFollowsNewVerifiedRecommendationWhileCourseIsOpen() {
        var recommendation by mutableStateOf(PedagogicalStrategy.RECUPERACION_ACTIVA)
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("kale-fresh-evidence", recommendation, null, {})
            }
        }
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Práctica de recuperación")

        compose.runOnIdle { recommendation = PedagogicalStrategy.APRENDIZAJE_DOMINIO }

        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Aprendizaje por dominio")
    }

    @Test fun automaticPreviewTracksProfileMediaWithoutResettingPresentationOrSpeed() {
        var format by mutableStateOf(KaleMediaMode.TEXT)
        val speed = mutableStateOf(0.8f)
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings(highContrast = true, fontScale = 1.2f)) {
                VerifiedMathPractice("kale-format-reset", PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    null, {}, preferredMedia = format, sharedSpeed = speed)
            }
        }
        val media = compose.onNodeWithTag("kale_media_recommendation")
        media.performScrollTo().assertTextContains("Formato recomendado: Texto y lectura")
        compose.onNodeWithTag("kale_presentation_picker").performScrollTo().performClick()
        compose.onNodeWithText("Enfocada").performClick()
        compose.onNodeWithTag("kale_method_picker").performScrollTo().performClick()
        compose.onNodeWithText("Experiencial").performClick()
        val auto = compose.onNodeWithTag("kale_method_auto")
        auto.performScrollTo().assertTextContains("Texto y lectura", substring = true)
        compose.runOnIdle { format = KaleMediaMode.VOICE }
        media.performScrollTo().assertTextContains("Formato recomendado: Actividad interactiva")
        auto.performScrollTo().assertTextContains("Voz y audio", substring = true).performClick()
        media.performScrollTo().assertTextContains("Formato recomendado: Voz y audio")
        compose.onNodeWithText("Presentación activa: Enfocada").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { check(speed.value == 0.8f) }
    }

    @Test fun explicitLearnerMethodWinsOverLaterAutomaticRecommendation() {
        var recommendation by mutableStateOf(PedagogicalStrategy.RECUPERACION_ACTIVA)
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("kale-manual-method", recommendation, null, {})
            }
        }
        compose.onNodeWithTag("kale_method_picker").performScrollTo().performClick()
        compose.onNodeWithText("Experiencial").performClick()
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Experiencial")

        compose.runOnIdle { recommendation = PedagogicalStrategy.APRENDIZAJE_DOMINIO }

        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Experiencial")

        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Experiencial")
        compose.onNodeWithTag("kale_method_auto").performScrollTo().performClick()
        compose.onNodeWithTag("kale_method_auto").assertDoesNotExist()
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Aprendizaje por dominio")

        compose.runOnIdle { recommendation = PedagogicalStrategy.RECUPERACION_ACTIVA }
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Práctica de recuperación")
    }


    @Test fun restoredAutomaticMethodUsesRecommendationAvailableAfterRecreation() {
        var recommendation = PedagogicalStrategy.RECUPERACION_ACTIVA
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("kale-restored-method", recommendation, null, {})
            }
        }
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Práctica de recuperación")

        recommendation = PedagogicalStrategy.APRENDIZAJE_DOMINIO
        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Aprendizaje por dominio")
    }

}
