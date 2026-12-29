package com.example.ui.screens

import com.example.ui.pedagogy.profile.*
import com.example.ui.pedagogy.profile.ProfileEvent.Command.*
import com.example.domain.pedagogy.profile.Preference
import android.content.Context
import androidx.room.Room
import com.example.data.local.KianiDatabase
import com.example.data.local.KianiEducationRepository
import com.example.data.repository.VerifiedPracticeEvidence
import kotlinx.coroutines.runBlocking
import androidx.test.core.app.ApplicationProvider
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.PracticeSchedule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasTestTag
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.EvaluationRecord
import com.example.data.model.LearningTopic
import com.example.data.model.StudentProfile
import com.example.data.preferences.AccessibilitySettings
import com.example.domain.pedagogy.KaleProfileAdvice
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.ui.theme.MentiTheme
import com.example.ui.viewmodel.DashboardData
import com.example.ui.viewmodel.LessonSessionUiState
import com.example.ui.viewmodel.privateSession
import com.example.ui.viewmodel.privateGame
import com.example.ui.viewmodel.RoundSubmission
import com.example.ui.viewmodel.finishGameSave
import com.example.ui.viewmodel.submitActivity
import com.example.ui.viewmodel.finishPrivateSave
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.ui.components.OfflineLearningLibrary
import com.example.domain.pedagogy.LocalLearningRecommendation
import com.example.data.model.EvaluationType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class KaleTopicPracticeUiTest {
    @get:Rule val compose = createComposeRule()

    private fun checkQuestionTranscript(prefix: String, order: List<Int>) {
        fun visibleText(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text].single().text
        val question = visibleText("${prefix}_question")
        val options = order.mapIndexed { index, value ->
            val label = visibleText("${prefix}_pick_$value")
            "Opción ${index + 1}. $label."
        }
        checkProjectTranscript("${prefix}_pick", question + " " + options.joinToString(" "), exact = true)
    }

    @Test fun savingsCheckRecalculatesAfterReplacingAnEarlierDeposit() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            com.example.ui.components.VerifiedMathPractice("saving-check",
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.SAVINGS)
        }
        fun tap(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        tap("savings_hide")
        listOf(10, 15, 20).forEach { tap("deposit_$it") }
        fun order() = listOf(20, 45, 65).sortedBy {
            compose.onNodeWithTag("savings_pick_$it").fetchSemanticsNode().positionInRoot.y
        }
        val initial = order()
        checkQuestionTranscript("savings", initial)
        val feedback = compose.onNodeWithTag("savings_feedback")
        compose.onNodeWithTag("savings_plan_read").assertDoesNotExist()
        fun checkSelection(expected: Int?) {
            order().forEach { value ->
                val option = compose.onNodeWithTag("savings_pick_$value")
                if (expected == value) option.assertIsSelected() else option.assertIsNotSelected()
            }
        }
        checkSelection(null)
        tap("savings_pick_45")
        checkSelection(45)
        feedback.assertTextContains("Ese es el acumulado", substring = true)
        tap("savings_pick_20")
        checkSelection(20)
        assertEquals(initial, order())
        tap("savings_next")
        checkSelection(null)
        val next = order()
        org.junit.Assert.assertNotEquals(initial, next)
        tap("savings_pick_65")
        restoration.emulateSavedInstanceStateRestore()
        assertEquals(next, order())
        checkQuestionTranscript("savings", next)
        checkSelection(65)
        feedback.assertTextContains("dos veces", substring = true)
        tap("week_0")
        tap("deposit_25")
        feedback.assertDoesNotExist()
        compose.onNodeWithTag("savings_pick_45").assertDoesNotExist()
        tap("savings_pick_20")
        tap("savings_next")
        tap("savings_pick_60")
        feedback.assertTextContains("suman 60 mil", substring = true)
        tap("savings_hide")
        compose.onNodeWithTag("savings_plan").assertTextContains("meta exacta", substring = true)
    }

    @Test fun hiddenBudgetResultsStayOutOfTheLessonUntilRevealed() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            com.example.ui.components.VerifiedMathPractice("hidden-budget",
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.BUDGET)
        }
        fun tap(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun enterBudget() {
            listOf("income_70", "transit_20", "meals_30", "saving_15").forEach { tap("weekly_$it") }
        }
        fun assertHidden() {
            for (prefix in listOf("weekly_balance", "weekly_projection")) {
                for (suffix in listOf("", "_control", "_read")) {
                    compose.onNodeWithTag(prefix + suffix).assertDoesNotExist()
                }
            }
            compose.onNodeWithTag("weekly_goal_60").assertDoesNotExist()
        }
        tap("weekly_hide_results")
        enterBudget()
        assertHidden()
        tap("balance_pick_20")
        tap("balance_next")
        restoration.emulateSavedInstanceStateRestore()
        assertHidden()
        tap("balance_pick_5")
        tap("weekly_hide_results")
        compose.onNodeWithTag("balance_feedback").assertTextContains("Correcto", substring = true)
        compose.onNodeWithTag("weekly_balance").assertTextContains("quedan 5 mil", substring = true)
        compose.onNodeWithTag("weekly_projection").assertTextContains("45 mil", substring = true)
        tap("weekly_hide_results")
        assertHidden()
        tap("weekly_reset")
        enterBudget()
        compose.onNodeWithTag("weekly_balance").assertExists()
    }

    @Test fun weeklySelfCheckRestoresFeedbackAndClearsItOnBudgetChange() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            com.example.ui.components.VerifiedMathPractice("balance-test",
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.BUDGET)
        }
        fun tap(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        listOf("income_70", "transit_20", "meals_40", "saving_20").forEach { tap("weekly_$it") }
        fun order() = listOf(-10, 10, 70).sortedBy {
            compose.onNodeWithTag("balance_pick_$it").fetchSemanticsNode().positionInRoot.y
        }
        val initial = order()
        checkQuestionTranscript("balance", initial)
        val feedback = compose.onNodeWithTag("balance_feedback")
        fun checkSelection(expected: Int?) {
            order().forEach { value ->
                val option = compose.onNodeWithTag("balance_pick_$value")
                if (expected == value) option.assertIsSelected() else option.assertIsNotSelected()
            }
        }
        checkSelection(null)
        tap("balance_pick_-10")
        checkSelection(-10)
        feedback.assertTextContains("Ya descontaste", substring = true)
        compose.onNodeWithTag("balance_next").assertDoesNotExist()
        tap("balance_pick_10")
        checkSelection(10)
        assertEquals(initial, order())
        tap("balance_next")
        checkSelection(null)
        val next = order()
        org.junit.Assert.assertNotEquals(initial, next)
        tap("balance_pick_10")
        restoration.emulateSavedInstanceStateRestore()
        assertEquals(next, order())
        checkQuestionTranscript("balance", next)
        checkSelection(10)
        feedback.assertTextContains("Falta descontar", substring = true)
        tap("balance_pick_-10")
        feedback.assertTextContains("Correcto. Faltan 10 mil", substring = true)
        tap("weekly_saving_10")
        feedback.assertDoesNotExist()
        tap("balance_pick_10")
        tap("balance_next")
        tap("balance_pick_0")
        feedback.assertTextContains("saldo queda en cero", substring = true)
    }

    @Test fun weeklyProjectionUsesOnlyAffordableContributionsAndUpdatesWithTheGoal() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            com.example.ui.components.VerifiedMathPractice("projection-test",
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.BUDGET)
        }
        fun tap(tag: String) = compose.onNodeWithTag("weekly_$tag").performScrollTo().performClick()
        val projection = compose.onNodeWithTag("weekly_projection")
        tap("income_70")
        tap("transit_20")
        tap("meals_30")
        tap("saving_15")
        projection.assertTextContains("permite aportar 20 mil", substring = true)
        tap("goal_75")
        tap("saving_20")
        restoration.emulateSavedInstanceStateRestore()
        projection.assertTextContains("en 4 semanas", substring = true)
        tap("saving_25")
        projection.assertDoesNotExist()
        compose.onNodeWithTag("weekly_projection_read").assertDoesNotExist()
        tap("income_90")
        projection.assertTextContains("meta exacta", substring = true)
        tap("goal_45")
        checkProjectTranscript("weekly_projection", "Superarías la meta por 30 mil")
        tap("reset")
        projection.assertDoesNotExist()
    }

    @Test fun weeklyBudgetDistinguishesExpenseDeficitFromSavingsShortfall() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            com.example.ui.components.VerifiedMathPractice("weekly-project",
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.BUDGET)
        }
        fun tap(tag: String) = compose.onNodeWithTag("weekly_$tag").performScrollTo().performClick()
        val result = compose.onNodeWithTag("weekly_balance")
        compose.onNodeWithTag("kale_method_draft").assertDoesNotExist()
        tap("income_50")
        tap("transit_30")
        tap("meals_40")
        result.assertDoesNotExist()
        tap("saving_20")
        result.assertTextContains("Faltan 20 mil para cubrir los gastos", substring = true)
        tap("income_70")
        tap("transit_20")
        restoration.emulateSavedInstanceStateRestore()
        result.assertTextContains("Para ahorrar 20 mil faltan 10 mil", substring = true)
        tap("saving_10")
        result.assertTextContains("saldo en cero", substring = true)
        tap("meals_20")
        checkProjectTranscript("weekly_balance", "quedan 20 mil")
        tap("reset")
        result.assertDoesNotExist()
        compose.onNodeWithTag("weekly_balance_read").assertDoesNotExist()
    }

    @Test fun savingsProjectReplacesContributionsAndRecomputesTheBalance() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            com.example.ui.components.VerifiedMathPractice("savings-project",
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.SAVINGS)
        }
        fun tap(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        val plan = compose.onNodeWithTag("savings_plan")
        compose.onNodeWithTag("kale_method_draft").assertDoesNotExist()
        tap("deposit_10")
        tap("deposit_20")
        tap("deposit_20")
        plan.assertTextContains("Faltan 10 mil", substring = true)
        tap("week_0")
        plan.assertDoesNotExist()
        restoration.emulateSavedInstanceStateRestore()
        tap("deposit_20")
        plan.assertTextContains("meta exacta", substring = true)
        compose.onNodeWithTag("week_1").assertTextContains("Acumulado 40 mil", substring = true)
        tap("goal_45")
        checkProjectTranscript("savings_plan", "Superaste la meta por 15 mil")
        tap("savings_restart")
        plan.assertDoesNotExist()
        compose.onNodeWithTag("week_0").assertDoesNotExist()
    }

    private fun checkProjectTranscript(tag: String, phrase: String, exact: Boolean = false) {
        compose.onNodeWithTag("${tag}_control").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("${tag}_read").performScrollTo().performClick()
        compose.onNodeWithTag("${tag}_script").assertTextContains(phrase, substring = !exact)
        compose.onNodeWithText("Cerrar").performClick()
    }

    private fun trackNarration(active: MutableSet<String>): (android.content.Context) -> com.example.ui.components.NarrationPlayer = {
            object : com.example.ui.components.NarrationPlayer {
                override val preparing = false
                override var playing by mutableStateOf(false)
                override val message: String? = null
                var script = ""
                override fun play(text: String, speed: Float) {
                    script = text
                    active.add(text)
                    playing = true
                }
                override fun stop() {
                    active.remove(script)
                    playing = false
                }
                override fun close() = stop()
            }
        }

    @Test fun savingsFeedbackAudioStopsOnCorrectionAndAdvance() {
        checkFeedbackAudio(PracticeCourse.SAVINGS, "savings",
            listOf("deposit_10", "deposit_15", "deposit_20"), 45, 20)
    }

    @Test fun budgetFeedbackAudioStopsOnCorrectionAndAdvance() {
        checkFeedbackAudio(PracticeCourse.BUDGET, "balance",
            listOf("weekly_income_70", "weekly_transit_20", "weekly_meals_40", "weekly_saving_20"), -10, 10)
    }

    private fun checkFeedbackAudio(course: PracticeCourse, prefix: String, setup: List<String>, wrong: Int, right: Int) {
        val active = mutableSetOf<String>()
        val factory = trackNarration(active)
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                com.example.ui.components.LocalNarrationFactory provides factory
            ) {
                com.example.ui.components.VerifiedMathPractice("feedback-$prefix",
                    PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = course)
            }
        }
        fun tap(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        setup.forEach { tap(it) }
        val tag = "${prefix}_feedback"
        compose.onNodeWithTag("${tag}_control").assertDoesNotExist()
        tap("${prefix}_pick_$wrong")
        tap("${prefix}_pick_control")
        tap("${tag}_control")
        val hint = compose.runOnIdle { active.single() }
        compose.onNodeWithTag(tag).assertTextContains(hint)
        checkProjectTranscript(tag, hint, exact = true)
        tap("${prefix}_pick_$right")
        compose.runOnIdle { assertEquals(0, active.size) }
        tap("${tag}_control")
        val confirmation = compose.runOnIdle { active.single() }
        org.junit.Assert.assertTrue(confirmation.startsWith("Correcto"))
        checkProjectTranscript(tag, confirmation, exact = true)
        tap("${prefix}_next")
        compose.runOnIdle { assertEquals(0, active.size) }
        compose.onNodeWithTag("${tag}_read").assertDoesNotExist()
    }

    @Test fun condensationAndMainLessonTakeTurnsAndUpdateTranscript() {
        val active = mutableSetOf<String>()
        val factory = trackNarration(active)
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                com.example.ui.components.LocalNarrationFactory provides factory
            ) {
                com.example.ui.components.VerifiedMathPractice("dew-audio",
                    PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.WATER)
            }
        }
        fun tap(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        tap("dew_20")
        tap("dew_compare")
        tap("narration_control")
        val main = compose.runOnIdle { active.single() }
        tap("dew_results_control")
        val comparison = compose.runOnIdle { active.single() }
        org.junit.Assert.assertTrue(comparison.startsWith("A 20 grados Celsius"))
        org.junit.Assert.assertTrue(comparison.contains("8 grados Celsius aparecen gotas"))
        org.junit.Assert.assertTrue(comparison.contains("nubes"))
        tap("dew_results_read")
        compose.onNodeWithTag("dew_results_script").assertTextContains(comparison)
        compose.onNodeWithText("Cerrar").performClick()
        tap("dew_teacher_control")
        val prompt = compose.runOnIdle { active.single() }
        org.junit.Assert.assertNotEquals(main, prompt)
        tap("dew_teacher_read")
        compose.onNodeWithTag("dew_teacher_script").assertTextContains(prompt)
        compose.onNodeWithText("Cerrar").performClick()
        tap("narration_control")
        compose.runOnIdle { assertEquals(main, active.single()) }
        tap("dew_teacher_toggle")
        tap("dew_teacher_control")
        val expanded = compose.runOnIdle { active.single() }
        org.junit.Assert.assertTrue(expanded.contains("6 grados"))
        tap("dew_teacher_read")
        compose.onNodeWithTag("dew_teacher_script").assertTextContains(expanded)
        compose.onNodeWithText("Cerrar").performClick()
        tap("dew_reset")
        compose.runOnIdle { assertEquals(0, active.size) }
        tap("dew_8")
        compose.onNodeWithTag("dew_results_read").assertDoesNotExist()
        tap("dew_compare")
        tap("dew_results_control")
        compose.runOnIdle { org.junit.Assert.assertTrue(active.single().startsWith("A 8 grados Celsius")) }
        tap("dew_reset")
        compose.runOnIdle { assertEquals(0, active.size) }
    }

    @Test fun waterProjectComparesBothPredictionsWithoutManga() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            com.example.ui.components.VerifiedMathPractice("dew-test",
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.WATER)
        }
        fun tap(tag: String) = compose.onNodeWithTag("dew_$tag").performScrollTo().performClick()
        val conclusion = compose.onNodeWithTag("dew_conclusion")
        for (temperature in listOf(20, 8)) {
            tap("$temperature")
            conclusion.assertDoesNotExist()
            compose.onNodeWithTag("dew_first").assertTextContains(
                if (temperature == 8) "aparecen gotas" else "sigue seco", substring = true)
            tap("compare")
            if (temperature == 20) restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithTag("dew_other").assertTextContains(
                if (temperature == 8) "sigue seco" else "aparecen gotas", substring = true)
            conclusion.assertTextContains("nubes", substring = true)
            val guide = compose.onNodeWithTag("dew_teacher_example")
            compose.onNodeWithTag("dew_teacher_focus").assertTextContains(
                if (temperature == 8) "vaso está cerrado" else "Elegiste 20", substring = true)
            guide.assertDoesNotExist()
            tap("teacher_toggle")
            restoration.emulateSavedInstanceStateRestore()
            guide.assertTextContains(if (temperature == 8) "espejo" else "6 grados", substring = true)
            tap("teacher_toggle")
            guide.assertDoesNotExist()
            tap("reset")
            conclusion.assertDoesNotExist()
        }
    }

    @Test fun emergencyProjectChecksSafetyLocationAndObservations() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            com.example.ui.components.VerifiedMathPractice("aid-test",
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.FIRST_AID)
        }
        fun tap(tag: String) = compose.onNodeWithTag("aid_$tag").performScrollTo().performClick()
        val hint = compose.onNodeWithTag("aid_hint")
        val summary = compose.onNodeWithTag("aid_summary")
        compose.onNodeWithTag("kale_method_draft").assertDoesNotExist()
        listOf("No entres", "dirección", "Se desconoce").forEachIndexed { stage, message ->
            val wrong = stage % 2
            tap("option_$wrong")
            if (stage == 1) restoration.emulateSavedInstanceStateRestore()
            hint.assertTextContains(message, substring = true)
            summary.assertDoesNotExist()
            tap("option_${1 - wrong}")
            hint.assertDoesNotExist()
        }
        summary.assertTextContains("entrada norte", substring = true)
        checkProjectTranscript("aid_summary", "Aviso de práctica")
        tap("reset")
        summary.assertDoesNotExist()
        compose.onNodeWithTag("aid_question").assertTextContains("¿Desde dónde pides ayuda?")
    }

    @Test fun citizenshipAgreementSupportsBothFairPlansAndRevision() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            com.example.ui.components.VerifiedMathPractice("agreement-test",
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.CITIZENSHIP)
        }
        fun tap(tag: String) = compose.onNodeWithTag("agreement_$tag").performScrollTo().performClick()
        val hint = compose.onNodeWithTag("agreement_hint")
        val result = compose.onNodeWithTag("agreement_result")
        tap("vote")
        hint.assertTextContains("mayoría", substring = true)
        tap("listen")
        hint.assertDoesNotExist()
        tap("short")
        hint.assertTextContains("quedan 5", substring = true)
        result.assertDoesNotExist()
        tap("rotate")
        restoration.emulateSavedInstanceStateRestore()
        result.assertTextContains("20 minutos", substring = true)
        checkProjectTranscript("agreement_result", "20 minutos")
        tap("edit")
        tap("equal")
        result.assertTextContains("15 minutos", substring = true)
        checkProjectTranscript("agreement_result", "15 minutos")
        tap("reset")
        result.assertDoesNotExist()
        compose.onNodeWithTag("agreement_listen").performScrollTo().assertIsDisplayed()
    }

    @Test fun safetyProjectBuildsAGuideWithoutFreeText() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            com.example.ui.components.VerifiedMathPractice("safe-test",
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.DIGITAL_SAFETY)
        }
        fun tap(tag: String) = compose.onNodeWithTag("safety_$tag").performScrollTo().performClick()
        val retry = compose.onNodeWithTag("safety_retry")
        val guide = compose.onNodeWithTag("safety_guide")
        compose.onNodeWithTag("kale_method_draft").assertDoesNotExist()
        tap("first")
        retry.assertTextContains("canal independiente", substring = true)
        tap("second")
        retry.assertDoesNotExist()
        restoration.emulateSavedInstanceStateRestore()
        tap("second")
        retry.assertTextContains("datos personales", substring = true)
        guide.assertDoesNotExist()
        tap("first")
        guide.assertTextContains("protege tu código", substring = true)
        checkProjectTranscript("safety_guide", "protege tu código")
        tap("reset")
        guide.assertDoesNotExist()
        compose.onNodeWithTag("safety_first").assertTextContains("Llamar al número del aviso")
    }

    @Test fun readingProjectSeparatesFactsInferencesAndUnsupportedClaims() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            com.example.ui.components.VerifiedMathPractice("notice-test",
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.READING)
        }
        fun tap(tag: String) = compose.onNodeWithTag("notice_$tag").performScrollTo().performClick()
        val feedback = compose.onNodeWithTag("notice_feedback")
        tap("IMPLIED")
        feedback.assertTextContains("Revisa", substring = true)
        compose.onNodeWithTag("notice_next").assertDoesNotExist()
        for (choice in listOf("DIRECT", "IMPLIED", "UNSUPPORTED")) {
            tap(choice)
            if (choice == "IMPLIED") restoration.emulateSavedInstanceStateRestore()
            feedback.assertTextContains("Correcto", substring = true)
            tap("next")
            feedback.assertDoesNotExist()
        }
        compose.onNodeWithTag("notice_claim").assertTextContains("16 h", substring = true)
    }

    @Test fun equationQuoteRestoresOnlyWithinTheSamePractice() {
        val restoration = StateRestorationTester(compose)
        var owner by mutableStateOf("quote-a")
        restoration.setContent {
            com.example.ui.components.VerifiedMathPractice(owner,
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.EQUATIONS)
        }
        val price = compose.onNodeWithTag("quote_price")
        val result = compose.onNodeWithTag("quote_result")
        price.performScrollTo().performTextReplacement("8")
        restoration.emulateSavedInstanceStateRestore()
        price.assertTextContains("8")
        result.assertDoesNotExist()
        compose.onNodeWithTag("quote_check").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        result.assertTextContains("Quedan 6 mil", substring = true)
        compose.runOnIdle { owner = "quote-b" }
        price.assertTextContains("")
        result.assertDoesNotExist()
    }

    @Test fun equationProjectChecksPricesWithoutGradingAndClearsStaleTotals() {
        compose.setContent {
            com.example.ui.components.VerifiedMathPractice("budget-test",
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS, null, {}, course = PracticeCourse.EQUATIONS)
        }
        val result = compose.onNodeWithTag("quote_result")
        fun checkPrice(price: String, feedback: String) {
            compose.onNodeWithTag("quote_price").performScrollTo().performTextReplacement(price)
            result.assertDoesNotExist()
            compose.onNodeWithTag("quote_check").performScrollTo().performClick()
            result.assertTextContains(feedback, substring = true)
        }
        checkPrice("8", "29 mil pesos. Quedan 6 mil")
        checkPrice("11", "38 mil pesos. Te pasas por 3 mil")
        checkPrice("10", "35 mil pesos. Presupuesto exacto")
    }

    @Test fun automaticFallbackExplainsMissingResourcesAndRespectsManualChoice() {
        var strategy by mutableStateOf(PedagogicalStrategy.COGNITIVISMO)
        compose.setContent {
            com.example.ui.components.VerifiedMathPractice("fallback-test", strategy, null, {},
                course = PracticeCourse.WATER, recommendationNotice = "Método sugerido")
        }
        val reason = compose.onNodeWithTag("kale_method_fallback")
        val picker = compose.onNodeWithTag("kale_method_picker")
        reason.assertTextContains("viñetas", substring = true)
        picker.assertTextContains("Microaprendizaje")
        compose.onNodeWithText("Método sugerido").assertDoesNotExist()
        picker.performScrollTo().performClick()
        compose.onNodeWithText("Experiencial").performScrollTo().performClick()
        reason.assertDoesNotExist()
        picker.assertTextContains("Experiencial")
        compose.onNodeWithTag("kale_method_auto").performScrollTo().performClick()
        reason.assertTextContains("viñetas", substring = true)
        compose.runOnIdle { strategy = PedagogicalStrategy.APRENDIZAJE_PROYECTOS }
        reason.assertDoesNotExist()
        picker.assertTextContains("Basado en proyectos")
        compose.runOnIdle { strategy = PedagogicalStrategy.CARGA_COGNITIVA }
        reason.assertDoesNotExist()
        compose.onNodeWithText("Método sugerido").assertExists()
    }

    private fun ProfileRoomFixture.confirmAndReopen(owner: ProfileOwner, preference: Preference) = runBlocking {
        val session = ProfileSession(useOwner(owner), store()).settled().act(START)
        while (session.page is ProfilePage.Question) {
            val card = session.question.activity
            if (card.multiple) {
                val option = card.options.singleOrNull { it.text == preference.description }
                if (option == null) session.act(SKIP) else {
                    session.send(ProfileEvent.Choose(option.id))
                    session.act(SUBMIT)
                }
            } else {
                session.answer()
                session.settled()
            }
        }
        session.act(FINISH)
        session.detach()
        reopen()
        useOwner(owner)
    }

    @Test fun restoredRoomPreferenceCanBeReappliedAfterManualLessonOrder() {
        ProfileRoomFixture().use { fixture ->
            val owner = exampleOwner.copy(grade = "decimo")
            val lease = fixture.confirmAndReopen(owner, Preference.EXAMPLE)
            val store = fixture.store()
            val water = EvaluationRecord(userId = owner.account, topicId = "verified_water",
                correctCount = 1, totalCount = 3)
            val restoration = StateRestorationTester(compose)
            restoration.setContent {
                MentiTheme(accessibility = AccessibilitySettings()) {
                    HomeScreen(
                        data = DashboardData(
                            profile = StudentProfile(userId = owner.account, grade = owner.grade, age = 20L),
                            evaluations = listOf(water), hasEducationalProfile = true
                        ),
                        generatingTopics = false, surpriseDismissed = true,
                        onGenerateTopics = {}, onOpenPetWorld = {}, onOpenProgress = {},
                        onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                        onStartMinigame = {}, onDismissEvolution = {}, onPostponeSurprise = {},
                        lessonAdvice = { id ->
                            check(id == PracticeCourse.WATER.id)
                            store.read(lease).confirmedAdvice(PracticeCourse.WATER)
                        },
                        onOpenPractice = { error("Unexpected practice") }
                    )
                }
            }
            fun awaitTag(tag: String) = compose.waitUntil(10000) {
                compose.onAllNodesWithTag(tag).fetchSemanticsNodes().size == 1
            }
            compose.onNodeWithTag("home_scroll").performScrollToNode(hasTestTag("home_reinforce_water"))
            compose.onNodeWithTag("home_reinforce_water").performClick()
            awaitTag("lesson_format")
            val example = "Formato de la clase: Ejemplo práctico"
            compose.onNodeWithTag("lesson_format").assertTextContains(example)
            compose.onNodeWithTag("lesson_swap_order").performScrollTo().performClick()
            restoration.emulateSavedInstanceStateRestore()
            awaitTag("lesson_restore_order")
            compose.onNodeWithTag("lesson_format").assertTextContains("Formato de la clase: Texto y lectura")
            compose.onNodeWithTag("lesson_restore_order").performScrollTo().performClick()
            compose.onNodeWithTag("lesson_format").assertTextContains(example)
            compose.onNodeWithTag("lesson_restore_order").assertDoesNotExist()
        }
    }

    @Test fun budgetSelfCheckDoesNotReplaceVerifiedAdviceAfterReopen() {
        checkFinancialAdvice(PracticeCourse.BUDGET, "balance",
            listOf("weekly_income_70", "weekly_transit_20", "weekly_meals_40", "weekly_saving_20"), -10, 10)
    }

    @Test fun savingsSelfCheckDoesNotReplaceVerifiedAdviceAfterReopen() {
        checkFinancialAdvice(PracticeCourse.SAVINGS, "savings",
            listOf("deposit_10", "deposit_15", "deposit_20"), 45, 20)
    }

    private fun checkFinancialAdvice(course: PracticeCourse, prefix: String, setup: List<String>, wrong: Int, right: Int) {
        ProfileRoomFixture().use { fixture ->
            val owner = exampleOwner.copy(grade = "autodidacta")
            var lease = fixture.confirmAndReopen(owner, Preference.AUTONOMY)
            var store = fixture.store()
            var results by mutableStateOf(emptyList<EvaluationRecord>())
            var visible by mutableStateOf(true)
            val writes = java.util.concurrent.atomic.AtomicInteger()
            compose.setContent {
                if (visible) {
                    MentiTheme(accessibility = AccessibilitySettings()) {
                        LearnScreen(
                            data = DashboardData(profile = StudentProfile(userId = owner.account, grade = owner.grade,
                                age = 20L, testCompleted = false), evaluations = results, hasEducationalProfile = true),
                            onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                            onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                            requestedPractice = course.id,
                            onRecordVerifiedPractice = { selected, method, correct, total, attempt ->
                                writes.incrementAndGet()
                                runCatching {
                                    val repo = KianiEducationRepository(fixture.db)
                                    repo.recordVerified(owner.account,
                                        VerifiedPracticeEvidence(selected, method, correct, total, attempt), owner.grade)
                                    results = repo.learning(owner.account).second
                                }
                            },
                            connectedRecommendation = { id ->
                                check(id == course.id)
                                store.read(lease).confirmedAdvice(course)
                            }
                        )
                    }
                }
            }
            fun reopen() {
                compose.runOnIdle { visible = false }
                compose.waitForIdle()
                fixture.reopen()
                store = fixture.store()
                val saved = runBlocking {
                    lease = fixture.useOwner(owner)
                    KianiEducationRepository(fixture.db).learning(owner.account).second
                }
                compose.runOnIdle {
                    results = saved
                    visible = true
                }
            }
            fun expectMethod(label: String) {
                compose.waitUntil(10000) {
                    compose.onAllNodesWithTag("kale_method_picker").fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithTag("kale_method_picker").performScrollTo().assertTextContains(label)
            }
            fun tap(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
            val prefs = ApplicationProvider.getApplicationContext<Context>()
                .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
            val other = if (course == PracticeCourse.BUDGET) PracticeCourse.SAVINGS else PracticeCourse.BUDGET
            val otherKey = PracticeSchedule.dueKey(other, owner.account)
            val otherDay = PracticeSchedule.today() + 7L
            prefs.edit().putLong(otherKey, otherDay).apply()
            expectMethod("Basado en proyectos")
            setup.forEach { tap(it) }
            tap("${prefix}_pick_$wrong")
            tap("${prefix}_pick_$right")
            tap("${prefix}_next")
            tap("${prefix}_pick_$wrong")
            reopen()
            expectMethod("Basado en proyectos")
            assertEquals(0, writes.get())
            assertEquals(0, results.size)

            fun completeAttempt(secondChoice: Int, explanation: String) {
                tap("verified_math_start")
                for (choice in listOf(1, secondChoice)) {
                    tap("verified_choice_$choice")
                    tap("verified_math_check")
                    tap("verified_math_next")
                }
                compose.onNodeWithTag("verified_open_answer").performScrollTo().performTextInput(explanation)
                tap("verified_math_check")
                tap("verified_math_next")
                compose.waitUntil(10000) {
                    compose.onAllNodesWithTag("kale_evidence_saved").fetchSemanticsNodes().size == 1
                }
            }
            completeAttempt(1, "Primero pensaría en lo que quiero comprar.")
            val original = results.single()
            check(original.correctCount == 1L && original.totalCount == 3L)
            repeat(2) {
                reopen()
                expectMethod("Aprendizaje por dominio")
                assertEquals(original, results.single())
                assertEquals(1, writes.get())
                assertEquals(1L, runBlocking { fixture.db.records().verifiedCount(owner.account) })
            }
            val dueKey = PracticeSchedule.dueKey(course, owner.account)
            assertEquals(0L, prefs.getLong(dueKey, 0L))
            if (course == PracticeCourse.BUDGET) {
                completeAttempt(2, "Resto los gastos de los ingresos para comprobar el saldo disponible.")
            } else {
                completeAttempt(0, "Defino una meta y un plazo, calculo el aporte y reviso el avance.")
            }
            val due = prefs.getLong(dueKey, 0L)
            assertEquals(PracticeSchedule.today() + 1L, due)
            reopen()
            expectMethod("Práctica de recuperación")
            compose.onNodeWithTag("mochi_recovered_review").performScrollTo()
                .assertTextContains(requireNotNull(PracticeSchedule.notice(due, PracticeSchedule.today())))
            assertEquals(listOf(3L, 1L), results.map { it.correctCount })
            assertEquals(original, results.last())
            assertEquals(2, writes.get())
            assertEquals(otherDay, prefs.getLong(otherKey, 0L))
        }
    }

    @Test fun firstBudgetPracticeExplainsConfirmedProfileUntilManualChoice() {
        ProfileRoomFixture().use { fixture ->
            val owner = exampleOwner.copy(grade = "autodidacta")
            val lease = fixture.confirmAndReopen(owner, Preference.AUTONOMY)
            val store = fixture.store()
            val course = PracticeCourse.BUDGET
            var results by mutableStateOf(emptyList<EvaluationRecord>())
            val restoration = StateRestorationTester(compose)
            restoration.setContent {
                MentiTheme(accessibility = AccessibilitySettings()) {
                    LearnScreen(
                        data = DashboardData(profile = StudentProfile(userId = owner.account, grade = owner.grade,
                            age = 20L, testCompleted = false), evaluations = results, hasEducationalProfile = true),
                        onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                        onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                        requestedPractice = course.id,
                        connectedRecommendation = { id ->
                            check(id == course.id)
                            store.read(lease).confirmedAdvice(course)
                        }
                    )
                }
            }
            val notice = "Mochi usó tu diagnóstico para sugerir este método. Puedes cambiarlo."
            fun checkMethod(label: String, manual: Boolean = false) {
                compose.waitUntil(10000) {
                    compose.onAllNodesWithTag("kale_method_picker").fetchSemanticsNodes().size == 1
                }
                val picker = compose.onNodeWithTag("kale_method_picker").performScrollTo().assertTextContains(label)
                val announced = picker.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.StateDescription]
                val source = if (manual) "Método elegido por ti" else "Método automático"
                check(announced.startsWith("$source. Formato recomendado: "))
                compose.onNodeWithText(announced.substringAfter(". ")).performScrollTo().assertIsDisplayed()
            }
            checkMethod("Basado en proyectos")
            compose.onNodeWithText(notice).performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("kale_method_picker").performScrollTo().performClick()
            compose.onNodeWithText("Experiencial").performScrollTo().performClick()
            checkMethod("Experiencial", manual = true)
            compose.onNodeWithText(notice).assertDoesNotExist()
            restoration.emulateSavedInstanceStateRestore()
            checkMethod("Experiencial", manual = true)
            compose.onNodeWithText(notice).assertDoesNotExist()
            compose.onNodeWithTag("kale_method_auto").performScrollTo().performClick()
            checkMethod("Basado en proyectos")
            compose.onNodeWithText(notice).performScrollTo().assertIsDisplayed()

            val saved = runBlocking {
                val repo = KianiEducationRepository(fixture.db)
                repo.recordVerified(owner.account, VerifiedPracticeEvidence(
                    course, com.example.domain.pedagogy.KaleMethod.PROYECTOS,
                    1, 3, "00000000-0000-4000-8000-000000000057"
                ), owner.grade)
                repo.learning(owner.account).second
            }
            compose.runOnIdle { results = saved }
            restoration.emulateSavedInstanceStateRestore()
            checkMethod("Aprendizaje por dominio")
            compose.onNodeWithText(notice).assertDoesNotExist()
            compose.onNodeWithText(
                "Por tu resultado verificado anterior, Mochi sugiere reforzar la base paso a paso. Puedes cambiar el método."
            ).performScrollTo().assertIsDisplayed()
        }
    }


    @Test fun recoveredScoreOpensGuidedPracticeFromHome() {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), KianiDatabase::class.java
        ).build()
        try { completeGuidedReview(db) } finally { db.close() }
    }

    @Test fun gameMistakesDetermineReviewHintsAndOrder() {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), KianiDatabase::class.java
        ).build()
        try { completeGuidedReview(db, playGame = true) } finally { db.close() }
    }

    private fun completeGuidedReview(db: KianiDatabase, playGame: Boolean = false) {
        val repo = KianiEducationRepository(db)
        val owner = runBlocking {
            val id = repo.register("Estudiante", "secundaria")
            repo.addTopics(id, "Matematicas")
            if (!playGame) {
                repo.stagePractice(id, "low", "fractions", EvaluationType.MINIJUEGO, 0, 3)
                repo.recoverPractices(id)
            }
            id
        }
        suspend fun dashboard(): DashboardData {
            val (topics, results) = repo.learning(owner)
            return DashboardData(profile = StudentProfile(userId = owner, grade = "secundaria", testCompleted = true),
                topics = topics, evaluations = results,
                stagnationTopicId = LocalLearningRecommendation.reviewTopic(topics)?.id)
        }
        var data by mutableStateOf(runBlocking { dashboard() })
        val content = requireNotNull(OfflineLearningLibrary.open("fractions"))
        var game by mutableStateOf(content.privateGame(data.topics.single { it.id == "fractions" }))
        var playing by mutableStateOf(playGame)
        var session by mutableStateOf(LessonSessionUiState())
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                if (playing) MinigameScreen(game, null, 3.0, false, { won ->
                    game = requireNotNull(RoundSubmission(game, won).claim(MutableStateFlow(game)))
                }, { playing = false })
                else if (session.lesson == null) HomeScreen(
                    data = data, generatingTopics = false, surpriseDismissed = true,
                    onGenerateTopics = {}, onOpenPetWorld = {}, onOpenProgress = {},
                    onStartLesson = { topic, index, type ->
                        assertEquals(0, index)
                        session = requireNotNull(OfflineLearningLibrary.open(topic.id)).privateSession(topic, type)
                    },
                    onStartMinigame = {}, onDismissEvolution = {}, onPostponeSurprise = {}
                ) else LessonPlayerScreen(session, null, 0L, 3.0, false,
                    { session = session.copy(showingIntro = false) }, {}, {}, {},
                    { correct, score, weak ->
                        session = requireNotNull(session.submitActivity(MutableStateFlow(session), correct, score, weak))
                    }, { session = LessonSessionUiState() })
            }
        }
        if (playGame) {
            for ((index, question) in content.questions.withIndex()) {
                val choice = if (index == 0) question.correctIndex else (question.correctIndex + 1) % question.choices.size
                compose.onNodeWithTag("minigame_option_$choice").performScrollTo().performClick()
                if (index > 0) compose.onNodeWithText(requireNotNull(question.reviewHint), substring = true)
                    .performScrollTo().assertIsDisplayed()
                compose.onNodeWithTag("minigame_next_button").performScrollTo().performClick()
            }
            compose.waitForIdle()
            assertEquals(listOf(1, 2), game.missedIndices)
            runBlocking {
                game = game.finishGameSave({ attempt, challenge, correct ->
                    repo.saveFinalPractice(owner, attempt, challenge.topicId, EvaluationType.MINIJUEGO,
                        correct, challenge.rounds.size, game.missedIndices)
                }, { data = dashboard() })
            }
            val missedReview = listOf(1, 2).joinToString(" ") { index ->
                "Ronda ${index + 1}. ${requireNotNull(content.questions[index].reviewHint)}"
            }
            compose.onNodeWithText(missedReview).performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("minigame_finish_button").performScrollTo().performClick()
        }
        compose.onNodeWithTag("home_scroll").performScrollToNode(hasTestTag("home_adaptive_support"))
        val title = data.topics.single { it.id == "fractions" }.title
        val expected = if (playGame) "$title · 2 retos pendientes. Empezarás por ellos."
            else "Refuerza $title con una actividad adaptada."
        compose.onNodeWithTag("home_review_guidance").assertTextContains(expected)
        compose.onNodeWithTag("home_adaptive_support").performClick()
        if (playGame) {
            val review = requireNotNull(session.lesson)
            assertEquals(listOf("local_1", "local_2", "local_0"), review.activities.map { it.id })
            val hints = content.questions.drop(1).joinToString(" ") { requireNotNull(it.reviewHint) }
            assertEquals(hints, review.microIntroBody)
            compose.onNodeWithText(hints).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithTag("lesson_start_practice_button").performScrollTo().performClick()
        val lesson = requireNotNull(session.lesson)
        assertEquals("fractions", lesson.topicId)
        assertEquals(EvaluationType.MINITEST_ADAPTATIVO, lesson.evaluationType)
        compose.onNodeWithText(lesson.activities.first().contextCard).performScrollTo().assertIsDisplayed()
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        for (activity in lesson.activities) {
            click("activity_option_${activity.options.indexOf(activity.correctAnswer)}")
            click("lesson_check_button")
            click("lesson_next_button")
        }
        compose.waitForIdle()
        val pending = session
        assertEquals(true, pending.loading)
        assertEquals(3, pending.correctCount)
        runBlocking {
            session = pending.finishPrivateSave({
                repo.saveFinalPractice(owner, requireNotNull(pending.attemptId), lesson.topicId,
                    lesson.evaluationType, pending.correctCount, lesson.activities.size)
            }, { data = dashboard() })
            assertEquals(75L, repo.offlineWallet(owner).balance)
        }
        assertEquals(true, session.outcome?.passed)
        compose.onNodeWithText("Finalizar repaso").performScrollTo().performClick()
        compose.onNodeWithTag("home_scroll").assertIsDisplayed()
        assertEquals(null, data.stagnationTopicId)
        assertEquals(emptyList<Int>(), data.topics.single { it.id == "fractions" }.localReviewIndices)
        compose.onNodeWithTag("home_review_guidance").assertDoesNotExist()
        compose.onNodeWithTag("home_adaptive_support").assertDoesNotExist()
    }

    @Test fun pendingTopicSurvivesRecreationOnlyForItsProfileAndLevel() {
        val restoration = StateRestorationTester(compose)
        var owner = "local"
        var grade = "secundaria"
        lateinit var target: androidx.compose.runtime.MutableState<String?>
        restoration.setContent { target = rememberRestoredTopic(owner, grade) }
        fun recreate(id: String?, expected: String?) {
            compose.runOnIdle { target.value = id }
            restoration.emulateSavedInstanceStateRestore()
            compose.runOnIdle { assertEquals(expected, target.value) }
        }
        recreate("fractions", "fractions")
        recreate(null, null)
        recreate("unknown-topic", null)
        owner = "other"
        recreate("fractions", null)
        grade = "primaria"
        recreate("equations", null)
        recreate("equations", "equations")
    }

    @Test fun restoredTopicScrollsToItsCardOnceAfterTopicsArrive() {
        val topics = List(12) { LearningTopic(id = "topic$it", title = "Tema $it") }
        var visible by mutableStateOf(topics.dropLast(1))
        var target by mutableStateOf<String?>("topic11")
        var shown = 0
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(data = DashboardData(profile = StudentProfile(userId = "local", testCompleted = true),
                    topics = visible), privateProfile = true, restoredTopic = target,
                    onTopicShown = { shown++; target = null },
                    onStartLesson = { _, _, _ -> }, onStartMinigame = {},
                    onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {})
            }
        }
        compose.runOnIdle {
            assertEquals(0, shown)
            visible = topics
        }
        compose.onNodeWithTag("hide_topic_topic11").assertIsDisplayed()
        compose.runOnIdle { target = "topic3" }
        compose.onNodeWithTag("hide_topic_topic3").assertIsDisplayed()
        compose.runOnIdle { assertEquals(2, shown) }
    }

    @Test fun restoredCardStartsGuidedReviewWithOriginalIndices() {
        val content = requireNotNull(OfflineLearningLibrary.open("fractions"))
        var topic by mutableStateOf(LearningTopic(id = "fractions", title = content.card.title,
            localReviewIndices = listOf(2, 1, 2, 99)))
        var session = LessonSessionUiState()
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(data = DashboardData(profile = StudentProfile(userId = "local", testCompleted = true),
                    topics = listOf(topic)), privateProfile = true, restoredTopic = topic.id,
                    onStartLesson = { selected, index, type ->
                        assertEquals(0, index)
                        assertEquals(EvaluationType.MINITEST_ADAPTATIVO, type)
                        session = content.privateSession(selected, type)
                    }, onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {})
            }
        }
        val button = compose.onNodeWithTag("topic_guided_review_fractions").assertTextContains("Repasar errores con guía")
        compose.onNodeWithText("Empezarás por los 2 retos pendientes.").assertIsDisplayed()
        button.performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(listOf(1, 2), session.initialReviewIndices)
            assertEquals(listOf("local_1", "local_2", "local_0"),
                requireNotNull(session.lesson).activities.map { it.id })
            topic = topic.copy(localReviewIndices = listOf(2))
        }
        compose.onNodeWithText("Empezarás por el reto pendiente.").assertIsDisplayed()
        compose.runOnIdle { topic = topic.copy(localReviewIndices = emptyList()) }
        compose.onNodeWithTag("hide_topic_fractions").assertIsDisplayed()
        button.assertDoesNotExist()
    }

    @Test fun privateTopicHidingRequiresConfirmation() {
        val hidden = mutableListOf<String>()
        val topic = LearningTopic(id = "fractions", title = "Fracciones")
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(data = DashboardData(profile = StudentProfile(userId = "local", testCompleted = true),
                    topics = listOf(topic)), privateProfile = true,
                    onStartLesson = { _, _, _ -> }, onStartMinigame = {},
                    onDeleteTopic = { hidden.add(it) }, onOpenPetWorld = {}, onGoHomeToAddTopics = {})
            }
        }
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("hide_topic_fractions"))
        val hide = compose.onNodeWithTag("hide_topic_fractions")
        hide.performClick()
        compose.onNodeWithText("¿Ocultar Fracciones?").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").performClick()
        compose.runOnIdle { assertEquals(emptyList<String>(), hidden) }
        hide.performClick()
        compose.onNodeWithText("Ocultar tema").performClick()
        compose.runOnIdle { assertEquals(listOf("fractions"), hidden) }
    }

    @Test fun homePromotesNextReviewAfterSavingFirstTopic() {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), KianiDatabase::class.java
        ).build()
        try {
            val repo = KianiEducationRepository(db)
            val type = EvaluationType.MINITEST_ADAPTATIVO
            val owner = runBlocking {
                val id = repo.register("Estudiante", "secundaria")
                repo.addTopics(id, "Matematicas")
                repo.saveFinalPractice(id, "eq", "equations", type, 1, 3, listOf(0, 2))
                repo.saveFinalPractice(id, "frac", "fractions", type, 0, 3, listOf(0, 1, 2))
                id
            }
            suspend fun dashboard(): DashboardData {
                val (topics, results, hidden) = repo.learningSnapshot(owner)
                return DashboardData(profile = StudentProfile(userId = owner, grade = "secundaria", testCompleted = true),
                    topics = topics, evaluations = results, hiddenTopics = hidden,
                    stagnationTopicId = LocalLearningRecommendation.reviewTopic(topics)?.id)
            }
            var data by mutableStateOf(runBlocking { dashboard() })
            val opened = mutableListOf<String>()
            val requests = mutableListOf<String>()
            compose.setContent {
                MentiTheme(accessibility = AccessibilitySettings()) {
                    HomeScreen(data = data, generatingTopics = false, surpriseDismissed = true,
                        onRestoreTopic = { account, id -> assertEquals(owner, account); requests.add(id) },
                        onGenerateTopics = { error("Unexpected topic search") }, onOpenPetWorld = {}, onOpenProgress = {},
                        onStartLesson = { topic, _, evaluation ->
                            assertEquals(type, evaluation)
                            opened.add(topic.id)
                        }, onStartMinigame = {}, onDismissEvolution = {}, onPostponeSurprise = {})
                }
            }
            val home = compose.onNodeWithTag("home_scroll")
            home.performScrollToNode(hasTestTag("home_adaptive_support"))
            val title = data.topics.single { it.id == "equations" }.title
            compose.onNodeWithTag("home_next_review").assertTextContains("Después puedes repasar $title.")
            compose.onNodeWithTag("home_adaptive_support").performClick()
            compose.waitForIdle()
            assertEquals(listOf("fractions"), opened)
            val original = data.topics.single { it.id == "fractions" }
            runBlocking {
                repo.hideTopic(owner, original.id)
                data = dashboard()
            }
            assertEquals("equations", data.stagnationTopicId)
            assertEquals(mapOf(original.id to original.title), data.hiddenTopics)
            home.performScrollToNode(hasTestTag("home_adaptive_support"))
            compose.onNodeWithTag("home_next_review").assertDoesNotExist()
            compose.onNodeWithTag("home_review_guidance")
                .assertTextContains("$title · 2 retos pendientes. Empezarás por ellos.")
            home.performScrollToNode(hasTestTag("home_restore_fractions"))
            compose.onNodeWithTag("home_restore_fractions")
                .assertTextContains("Recuperar ${original.title}").performClick()
            compose.waitForIdle()
            assertEquals(listOf(original.id), requests)
            runBlocking {
                repo.restoreTopic(owner, requests.single())
                data = dashboard()
            }
            assertEquals(original.id, data.stagnationTopicId)
            assertEquals(emptyMap<String, String>(), data.hiddenTopics)
            home.performScrollToNode(hasTestTag("home_adaptive_support"))
            compose.onNodeWithTag("home_restore_fractions").assertDoesNotExist()
            val restored = data.topics.single { it.id == original.id }
            assertEquals(original.attemptsCount, restored.attemptsCount)
            assertEquals(listOf(0, 1, 2), restored.localReviewIndices)
            assertEquals(original.nextReviewEpochMs, restored.nextReviewEpochMs)
            compose.onNodeWithTag("home_next_review").assertTextContains("Después puedes repasar $title.")
            runBlocking {
                repo.saveFinalPractice(owner, "fixed", "fractions", type, 3, 3)
                data = dashboard()
            }
            home.performScrollToNode(hasTestTag("home_adaptive_support"))
            compose.onNodeWithTag("home_next_review").assertDoesNotExist()
            compose.onNodeWithTag("home_review_guidance")
                .assertTextContains("$title · 2 retos pendientes. Empezarás por ellos.")
            compose.onNodeWithTag("home_adaptive_support").performClick()
            compose.runOnIdle { assertEquals(listOf("fractions", "equations"), opened) }
        } finally { db.close() }
    }

    @Test fun homeReviewReusesAttemptAfterLostAcknowledgement() {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), KianiDatabase::class.java
        ).build()
        try {
            verifyHomeRetry(db)
        } finally {
            db.close()
        }
    }

    private fun verifyHomeRetry(db: KianiDatabase) {
        val repo = KianiEducationRepository(db)
        val grade = "secundaria"
        val owner = runBlocking { repo.register("Luz", grade) }
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val pinKey = "${PracticeSchedule.owner(prefs, owner, grade)}:mock_review"
        prefs.edit().putString(pinKey, "equations:recuperacion_activa").apply()
        val requests = mutableListOf<VerifiedPracticeEvidence>()
        fun awaitStatus(tag: String) {
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag(tag).fetchSemanticsNodes().size == 1
            }
        }
        var history by mutableStateOf(emptyList<EvaluationRecord>())
        var progress by mutableStateOf<DashboardData?>(null)
        val opened = mutableListOf<String>()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                val dashboard = progress
                if (dashboard != null) ProgressScreen(dashboard, onOpenPractice = { opened.add(it) })
                else HomeScreen(
                    data = DashboardData(profile = StudentProfile(userId = owner, grade = grade, age = 20L, testCompleted = true), evaluations = history),
                    generatingTopics = false, surpriseDismissed = true,
                    onGenerateTopics = {}, onOpenPetWorld = {}, onOpenProgress = {},
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDismissEvolution = {}, onPostponeSurprise = {},
                    onRecordVerifiedPractice = { course, method, score, total, id ->
                        check(id.isNotBlank())
                        requests.add(VerifiedPracticeEvidence(course, method, score, total, id))
                        if (requests.size > 1) {
                            repo.recordVerified(owner, requests.last(), grade)
                        }
                        // Offline, then accepted without acknowledgement, then confirmed.
                        if (requests.size < 3) Result.failure(java.net.SocketTimeoutException())
                        else Result.success(Unit)
                    },
                    onOpenPractice = { error("Expected pinned method") }
                )
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.onNodeWithTag("home_scroll").performScrollToNode(hasTestTag("home_mock_review"))
        click("home_mock_review")
        click("verified_math_start")
        for ((tag, response) in listOf(
            "verified_math_answer" to "4",
            "verified_math_answer" to "-4",
            "verified_open_answer" to "Intenté despejar la incógnita en ambos lados."
        )) {
            compose.onNodeWithTag(tag).performScrollTo().performTextInput(response)
            click("verified_math_check")
            click("verified_math_next")
        }
        compose.onNodeWithTag("kale_evidence_connection").assertExists()
        compose.runOnIdle { assertEquals(1, requests.size) }
        assertEquals(0L, runBlocking { db.records().verifiedCount(owner) })
        click("kale_evidence_retry")
        awaitStatus("kale_evidence_connection")
        compose.runOnIdle { assertEquals(2, requests.size) }
        val original = runBlocking { repo.learning(owner).second.single() }
        assertEquals(1L, runBlocking { db.records().verifiedCount(owner) })
        repeat(2) {
            restoration.emulateSavedInstanceStateRestore()
            awaitStatus("kale_evidence_saved")
        }
        compose.runOnIdle {
            assertEquals(3, requests.size)
            val request = requests.distinct().single()
            assertEquals(PracticeCourse.EQUATIONS, request.course)
            assertEquals("recuperacion_activa", request.method.key)
            assertEquals(request.documentId, original.id)
            assertEquals(request.correct.toLong(), original.correctCount)
            assertEquals(request.method.key, original.localMethodKey)
        }
        val rows = runBlocking {
            assertEquals(1L, db.records().verifiedCount(owner))
            assertEquals(0L, repo.offlineWallet(owner).balance)
            repo.learning(owner).second
        }
        assertEquals(original, rows.single())
        // The write was acknowledged before the dashboard refreshed.
        compose.onNodeWithTag("kale_return_method").assertDoesNotExist()
        compose.runOnIdle {
            history = listOf(original.copy(id = "older"), original.copy(userId = "other"))
        }
        compose.onNodeWithTag("kale_return_method").assertDoesNotExist()
        compose.runOnIdle { history = rows }
        compose.onNodeWithTag("kale_return_method").performScrollTo()
            .assertTextContains("Al volver al repaso guardado en Inicio: Práctica de recuperación")
        compose.runOnIdle { assertEquals(3, requests.size) }
        click("verified_math_exit")
        compose.runOnIdle {
            progress = DashboardData(
                profile = StudentProfile(userId = owner, grade = grade, testCompleted = true),
                evaluations = rows
            )
        }
        fun show(tag: String) = compose.onNodeWithTag("progress_scroll")
            .performScrollToNode(hasTestTag(tag))
        show("progress_review_reason")
        compose.onNodeWithTag("progress_review_reason")
            .assertTextContains("Ecuaciones acertaste ${original.correctCount} de 3", substring = true)
        val activity = if (original.correctCount < 2L) PracticeCourse.EQUATIONS.reinforcement
            else PracticeCourse.EQUATIONS.openResponse().prompt
        show("progress_review_guidance")
        compose.onNodeWithTag("progress_review_guidance").assertTextContains(activity, substring = true)
        show("practice_progress_equations")
        compose.onNodeWithTag("practice_progress_equations").assertTextContains("· 1 intento", substring = true)
        compose.onNodeWithTag("practice_method_equations").assertTextContains("Práctica de recuperación", substring = true)
        compose.onNodeWithTag("practice_previous_equations").assertDoesNotExist()
        show("progress_review_equations")
        compose.onNodeWithTag("progress_review_equations").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf("equations"), opened) }
    }

    @Test fun savedMockReviewOpensFromHomeForItsOwnerOnly() {
        var owner by mutableStateOf("pin-owner")
        var grade by mutableStateOf("10")
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val pinKey = "${PracticeSchedule.owner(prefs, owner, grade)}:mock_review"
        prefs.edit().putString(pinKey, "percent:recuperacion_activa").apply()
        var home by mutableStateOf(false)
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                if (home) HomeScreen(
                    data = DashboardData(profile = StudentProfile(userId = owner, grade = grade, testCompleted = true)),
                    generatingTopics = false, surpriseDismissed = true,
                    onGenerateTopics = {}, onOpenPetWorld = {}, onOpenProgress = {},
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDismissEvolution = {}, onPostponeSurprise = {},
                    onOpenPractice = { error("Expected pinned method") }
                ) else LearnScreen(
                    data = DashboardData(
                        profile = StudentProfile(userId = owner, grade = grade, testCompleted = true),
                        topics = listOf(LearningTopic(id = "linear", title = "Ecuaciones de primer grado",
                            subject = "Álgebra", totalLessons = 1))
                    ),
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {}
                )
            }
        }
        fun openMock() {
            compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("topic_mock_linear"))
            compose.onNodeWithTag("topic_mock_linear").performClick()
        }
        fun enter(text: String) {
            compose.onNodeWithTag("learn_scroll").assertDoesNotExist()
            compose.onNodeWithTag("mock_answer").performScrollTo()
                .performTextInput(text)
            compose.onNodeWithTag("mock_answer").assertTextContains(text)
        }
        fun next() = compose.onNodeWithTag("mock_next").performScrollTo().performClick()
        openMock()
        for (value in listOf("4", "4", "0")) {
            enter(value)
            next()
        }
        val pin = compose.onNodeWithTag("mock_pin")
        pin.performScrollTo().assertTextContains("Sustituir Porcentajes por Ecuaciones en Inicio")
        compose.runOnIdle { assertEquals("percent:recuperacion_activa", prefs.getString(pinKey, null)) }
        pin.performClick()
        pin.assertTextContains("Repaso guardado en Inicio")
        restoration.emulateSavedInstanceStateRestore()
        pin.assertTextContains("Repaso guardado en Inicio")
        compose.runOnIdle { assertEquals("equations:recuperacion_activa", prefs.getString(pinKey, null)) }
        compose.runOnIdle { home = true }
        fun clickHome(tag: String) {
            compose.onNodeWithTag("home_scroll").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performScrollTo().performClick()
        }
        clickHome("home_mock_review")
        compose.onNodeWithTag("kale_method_picker").performScrollTo().assertTextContains("Práctica de recuperación")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextReplacement("73")
        compose.runOnIdle { grade = "11" }
        compose.onNodeWithTag("verified_math_answer").assertDoesNotExist()
        compose.onNodeWithTag("home_mock_review").assertDoesNotExist()
        compose.runOnIdle { grade = "10" }
        compose.onNodeWithTag("home_scroll").assertExists()
        clickHome("home_mock_review")
        compose.onNodeWithTag("verified_math_start").assertExists()
        compose.runOnIdle {
            prefs.edit().putString(pinKey, "percent:recuperacion_activa").apply()
        }
        compose.onNodeWithTag("verified_math_start").assertDoesNotExist()
        compose.onNodeWithTag("home_scroll").performScrollToNode(hasTestTag("home_mock_review"))
        compose.onNodeWithText("Repaso del simulacro · Porcentajes").assertExists()
        clickHome("home_mock_review")
        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_answer").assertTextContains("")
        compose.onNodeWithTag("verified_math_exit").performScrollTo().performClick()
        compose.runOnIdle { owner = "other-owner" }
        compose.onNodeWithTag("home_mock_review").assertDoesNotExist()
        compose.runOnIdle { owner = "pin-owner" }
        clickHome("home_mock_remove")
        compose.runOnIdle { assertEquals(false, prefs.contains(pinKey)) }
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("home_mock_review").assertDoesNotExist()
    }

    @Test fun mockRetryRestoresNumericDraftOnlyForTheSameProfile() {
        val writes = mutableListOf<String>()
        var owner by mutableStateOf("ana")
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(
                        profile = StudentProfile(userId = owner, testCompleted = true),
                        topics = listOf(LearningTopic(id = "linear", title = "Ecuaciones de primer grado",
                            subject = "Álgebra", totalLessons = 1))
                    ),
                    onRecordVerifiedPractice = { course, method, score, total, id ->
                        writes.add("${course.id}/${method.key}/$total/$score/$id")
                        if (writes.size == 1) Result.failure(java.net.SocketTimeoutException())
                        else Result.success(Unit)
                    },
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {}
                )
            }
        }
        fun openMock() {
            compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("topic_mock_linear"))
            compose.onNodeWithTag("topic_mock_linear").performClick()
        }
        fun enter(text: String) {
            compose.onNodeWithTag("learn_scroll").assertDoesNotExist()
            compose.onNodeWithTag("mock_answer").performScrollTo()
                .performTextInput(text)
            compose.onNodeWithTag("mock_answer").assertTextContains(text)
        }
        fun next() = compose.onNodeWithTag("mock_next").performScrollTo().performClick()
        openMock()
        compose.onNodeWithTag("narration_speed").performScrollTo().performClick()
        enter("4,")
        next()
        compose.onNodeWithTag("numeric_format_hint").assertTextContains("coma o el punto", substring = true)
        compose.onNodeWithTag("mock_answer").performScrollTo().performTextReplacement("4,00")
        compose.onNodeWithTag("numeric_format_hint").assertDoesNotExist()
        next()
        for (value in listOf("4", "0")) {
            enter(value)
            next()
        }
        compose.onNodeWithTag("mock_filter_errors").performScrollTo().performClick()
        compose.onNodeWithTag("mock_review").performScrollTo().performClick()
        compose.onNodeWithTag("offline_next").performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("offline_option_0").assertExists()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithTag("mock_result").assertTextContains("2 de 3", substring = true)
        compose.onNodeWithTag("mock_guidance").assertTextContains("Práctica de recuperación", substring = true)
        compose.onNodeWithTag("mock_filter_errors").assertTextContains("Mostrar todas las preguntas")
        compose.onNodeWithTag("mock_explanation_0").assertDoesNotExist()
        compose.onNodeWithTag("mock_explanation_2").assertExists()
        compose.onNodeWithTag("mock_review").performScrollTo().performClick()
        compose.onNodeWithTag("offline_option_0").assertExists()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithTag("mock_explanation_0").assertDoesNotExist()
        compose.onNodeWithTag("mock_explanation_1").assertDoesNotExist()
        compose.onNodeWithTag("mock_explanation_2").assertExists()
        compose.onNodeWithTag("mock_practice").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Práctica de recuperación")
        compose.onNodeWithTag("verified_math_exit").performScrollTo().performClick()
        compose.onNodeWithTag("mock_filter_errors").assertTextContains("Mostrar todas las preguntas")
        compose.onNodeWithTag("mock_explanation_0").assertDoesNotExist()
        compose.onNodeWithTag("mock_explanation_1").assertDoesNotExist()
        compose.onNodeWithTag("mock_explanation_2").assertExists()
        compose.onNodeWithTag("mock_retry").performScrollTo().performClick()
        enter("Ana privada")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("mock_answer").assertTextContains("")
        enter("3")
        fun toggleSign(label: String, expected: String) {
            compose.onNodeWithText(label).performScrollTo().performClick()
            compose.onNodeWithTag("mock_answer").assertTextContains(expected)
        }
        toggleSign("Poner el signo menos", "-3")
        toggleSign("Quitar el signo menos", "3")
        toggleSign("Poner el signo menos", "-3")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("mock_answer").assertTextContains("-3")
        next()
        compose.onNodeWithTag("mock_result").assertTextContains("2 de 3", substring = true)
            .assertTextContains("3 de 3", substring = true)
        compose.onNodeWithTag("mock_guidance").assertTextContains("Repetición espaciada", substring = true)
        compose.onNodeWithTag("mock_practice").performScrollTo().performClick()
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Repetición espaciada")
        compose.runOnIdle { assertEquals(0, writes.size) }
        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
        val numeric = compose.onNodeWithTag("verified_math_answer")
        numeric.performScrollTo().performTextReplacement("4,000")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("numeric_format_hint").assertTextContains("hasta dos decimales", substring = true)
        compose.onNodeWithTag("verified_math_next").assertDoesNotExist()
        numeric.performScrollTo().performTextReplacement("4,0")
        compose.onNodeWithTag("numeric_format_hint").assertDoesNotExist()
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        for ((tag, response) in listOf(
            "verified_math_answer" to "0",
            "verified_open_answer" to "Intenté despejar la incógnita en ambos lados."
        )) {
            compose.onNodeWithTag(tag).performScrollTo().performTextInput(response)
            compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
            if (tag == "verified_open_answer") {
                compose.onNodeWithTag("open_partial_hint").assertTextContains("restas tres", substring = true)
            }
            compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        }
        compose.onNodeWithTag("kale_evidence_connection").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_evidence_saved").assertDoesNotExist()
        compose.onNodeWithTag("kale_evidence_retry").performScrollTo().performClick()
        compose.onNodeWithTag("kale_evidence_connection").assertDoesNotExist()
        compose.onNodeWithTag("kale_evidence_saved").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("kale_evidence_saved").assertExists()
        compose.runOnIdle {
            assertEquals(2, writes.size)
            val record = writes.distinct().single()
            assertEquals("${PracticeCourse.EQUATIONS.id}/repeticion_espaciada/3", record.substringBeforeLast('/').substringBeforeLast('/'))
            check(record.substringAfterLast('/').isNotBlank())
        }
        compose.onNodeWithTag("verified_math_exit").performScrollTo().performClick()
        compose.onNodeWithTag("mock_result").assertTextContains("2 de 3", substring = true)
            .assertTextContains("3 de 3", substring = true)
        compose.onNodeWithTag("mock_filter_errors").assertDoesNotExist()
        compose.onNodeWithTag("mock_explanation_0").assertExists()
        compose.runOnIdle { owner = "luz" }
        compose.onNodeWithTag("mock_result").assertDoesNotExist()
        openMock()
        compose.onNodeWithText("Pregunta 1 de 3").assertExists()
        compose.onNodeWithTag("narration_speed").assertTextContains("Normal")
    }

    @Test fun missedChallengesSurviveMockAndMochiDetours() = reviewAfterDetours(false)

    @Test fun resolvingEquationsPreservesPausedSavings() = reviewAfterDetours(true)

    @Test fun dueReviewFromLibraryPreservesMissedChallenge() = reviewAfterDetours(false, due = true)

    @Test fun completedLibraryReviewPersistsOnceAndKeepsMissedChallenge() = completeLibraryReview(false)

    @Test fun libraryReviewWaitsForConfirmationBeforeRescheduling() = completeLibraryReview(true)

    private fun completeLibraryReview(retry: Boolean) {
        ProfileRoomFixture().use { fixture ->
            val repo = KianiEducationRepository(fixture.db)
            val owner = runBlocking { repo.register("Luz", "secundaria") }
            reviewAfterDetours(false, due = true, repo = repo, owner = owner, retry = retry)
            fixture.reopen()
            runBlocking {
                assertEquals(1L, fixture.db.records().verifiedCount(owner))
                val saved = KianiEducationRepository(fixture.db).learning(owner).second.single()
                assertEquals("verified_equations", saved.topicId)
                assertEquals(2L, saved.correctCount)
                assertEquals(2L, saved.totalCount)
            }
        }
    }

    private fun reviewAfterDetours(
        pauseSavings: Boolean, due: Boolean = false,
        repo: KianiEducationRepository? = null, owner: String = "library-ana", retry: Boolean = false
    ) {
        val grade = if (repo == null) "10" else "secundaria"
        val writes = mutableListOf<String>()
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val key = PracticeSchedule.dueKey(PracticeCourse.EQUATIONS, owner)
        val yesterday = PracticeSchedule.today() - 1L
        if (due) prefs.edit().putLong(key, yesterday).apply()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = owner, grade = grade, testCompleted = true)),
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                    onRecordVerifiedPractice = { course, method, correct, total, attempt ->
                        writes.add(attempt)
                        runCatching {
                            if (retry && writes.size == 1) throw java.net.SocketTimeoutException()
                            checkNotNull(repo).recordVerified(owner,
                                VerifiedPracticeEvidence(course, method, correct, total, attempt), grade)
                            if (retry && writes.size == 2) throw java.net.SocketTimeoutException()
                        }
                    }
                )
            }
        }
        fun open(list: String, tag: String) {
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag(list).fetchSemanticsNodes().size == 1
            }
            compose.onNodeWithTag(list).performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performClick()
        }
        fun library() = open("learn_scroll", "learn_open_practice_library")
        fun equations() = open("practice_library_scroll", "offline_lesson_equations")
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        library()
        if (pauseSavings) {
            open("practice_library_scroll", "offline_lesson_savings")
            compose.onNodeWithTag("offline_next").performClick()
            click("offline_option_0")
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
            compose.onNodeWithTag("lesson_return").performClick()
        }
        equations()
        compose.onNodeWithTag("offline_next").performClick()
        for (choice in listOf(0, 2, 0)) {
            click("offline_option_$choice")
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        click("lesson_mock_exam")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("mock_close").performClick()
        library()
        compose.onNodeWithTag("library_close_filtered").assertExists()
        equations()
        compose.onNodeWithText("Repasa el reto 1").performScrollTo().assertExists()
        compose.onNodeWithTag("lesson_practice_mochi").assertTextContains(
            if (due) "Hacer el repaso pendiente con Mochi" else "Practicar con Mochi")
        click("lesson_practice_mochi")
        if (due) {
            compose.onNodeWithTag("lesson_return").assertDoesNotExist()
            compose.onNodeWithText("Tu repaso está disponible.").performScrollTo().assertIsDisplayed()
            restoration.emulateSavedInstanceStateRestore()
        }
        if (repo == null) {
            click("verified_math_start")
            click("verified_math_exit")
        } else {
            click("kale_pace_picker")
            compose.onNodeWithText("Breve").performClick()
            click("verified_math_start")
            for (answer in listOf("4", "-4")) {
                compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput(answer)
                click("verified_math_check")
                click("verified_math_next")
            }
            if (retry) repeat(2) { failed ->
                compose.waitUntil(10000) {
                    compose.onAllNodesWithTag("kale_evidence_connection").fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithTag("kale_review_pending_save").assertExists()
                compose.onNodeWithTag("kale_review_completed").assertDoesNotExist()
                compose.onNodeWithTag("kale_review_date").assertDoesNotExist()
                assertEquals(yesterday, prefs.getLong(key, 0L))
                assertEquals(failed, runBlocking { repo.learning(owner).second.size })
                click("kale_evidence_retry")
            }
            compose.waitUntil(10000) {
                compose.onAllNodesWithTag("kale_evidence_saved").fetchSemanticsNodes().size == 1
            }
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithTag("kale_review_completed").assertTextContains("en 3 días", substring = true)
            click("kale_finish")
        }
        val expectedDate = if (repo == null) yesterday else PracticeSchedule.today() + 3L
        if (due) assertEquals(expectedDate, prefs.getLong(key, 0L))
        library()
        compose.onNodeWithTag("library_close_filtered").assertExists()
        equations()
        compose.onNodeWithText("Repetir solo los retos fallados").performScrollTo().performClick()
        click("offline_option_1")
        repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        compose.onNodeWithText("Repaso completado").assertExists()
        if (due && repo == null) compose.onNodeWithTag("lesson_pending_review").assertExists()
        else compose.onNodeWithTag("lesson_pending_review").assertDoesNotExist()
        if (due) assertEquals(expectedDate, prefs.getLong(key, 0L))
        assertEquals(if (repo == null) 0 else 1, writes.distinct().size)
        if (retry) assertEquals(3, writes.size)
        compose.onNodeWithTag("lesson_return").performClick()
        if (pauseSavings) {
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithTag("library_resume_last").performClick()
            compose.onNodeWithText("Reto 2 de 3").assertExists()
        } else {
            compose.onNodeWithTag("library_pending_filter").assertDoesNotExist()
            compose.onNodeWithTag("library_resume_last").assertDoesNotExist()
        }
    }

    @Test fun recommendedReviewResumesMatchingLesson() {
        val owner = "library-ana"
        val water = EvaluationRecord(userId = owner, topicId = "verified_water", correctCount = 1, totalCount = 3)
        val math = water.copy(topicId = "verified_percent", correctCount = 2)
        var results by mutableStateOf(listOf(water, math))
        val grade = "10"
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = owner, grade = grade, testCompleted = true),
                        evaluations = results),
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                    onRecordVerifiedPractice = { _, _, _, _, _ -> error("Ungraded lesson") }
                )
            }
        }
        fun open(list: String, tag: String) {
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag(list).fetchSemanticsNodes().size == 1
            }
            compose.onNodeWithTag(list).performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performClick()
        }
        fun library() = open("learn_scroll", "learn_open_practice_library")
        library()
        open("practice_library_scroll", "offline_lesson_ecosystem")
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithTag("lesson_return").performClick()
        open("practice_library_scroll", "offline_lesson_fractions")
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithTag("offline_option_0").performScrollTo().performClick()
        repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithText("Volver").performClick()
        restoration.emulateSavedInstanceStateRestore()
        val list = compose.onNodeWithTag("learn_scroll")
        val resume = compose.onNodeWithTag("learn_resume_recommended")
        list.performScrollToNode(hasTestTag("learn_resume_recommended"))
        resume.assertTextContains("Energía en un ecosistema", substring = true)
            .assertTextContains("Reto 1 de 3", substring = true)
        compose.runOnIdle { results = listOf(water.copy(correctCount = 3)) + results }
        resume.assertTextContains("Fracciones equivalentes", substring = true)
            .assertTextContains("Reto 2 de 3", substring = true).performClick()
        compose.onNodeWithText("Reto 2 de 3").assertExists()
        compose.onNodeWithTag("lesson_return").performClick()
        open("practice_library_scroll", "offline_lesson_ecosystem")
        compose.onNodeWithText("Reto 1 de 3").assertExists()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithText("Volver").performClick()
        compose.runOnIdle { results = listOf(math.copy(correctCount = 3)) + results }
        list.performScrollToNode(hasTestTag("learn_open_verified_math"))
        resume.assertDoesNotExist()
    }

    @Test fun filteredLibraryReopensOnlyForItsStudentAndGrade() {
        var owner by mutableStateOf("library-ana")
        var grade by mutableStateOf("10")
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = owner, grade = grade, testCompleted = true)),
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                    onRecordVerifiedPractice = { _, _, _, _, _ -> error("Ungraded lesson") }
                )
            }
        }
        fun open(list: String, tag: String) {
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag(list).fetchSemanticsNodes().size == 1
            }
            compose.onNodeWithTag(list).performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performClick()
        }
        fun library() = open("learn_scroll", "learn_open_practice_library")
        library()
        open("practice_library_scroll", "offline_lesson_savings")
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithTag("library_pending_filter").performClick()
        compose.onNodeWithTag("library_close_filtered").performClick()
        restoration.emulateSavedInstanceStateRestore()
        library()
        compose.onNodeWithTag("library_close_filtered").assertExists()
        open("practice_library_scroll", "offline_lesson_savings")
        compose.onNodeWithText("Reto 1 de 3").assertExists()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.runOnIdle { grade = "11" }
        library()
        compose.onNodeWithTag("library_pending_filter").assertDoesNotExist()
        compose.runOnIdle { grade = "10"; owner = "library-luz" }
        library()
        compose.onNodeWithTag("library_pending_filter").assertDoesNotExist()
        open("practice_library_scroll", "offline_lesson_savings")
        compose.onNodeWithText("Comenzar práctica").assertExists()
    }

    @Test fun libraryAndPracticeDraftStayWithinOneProfile() {
        var owner by mutableStateOf("library-ana")
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = owner, grade = "10", testCompleted = true)),
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                    onRecordVerifiedPractice = { _, _, _, _, _ -> error("Ungraded lesson") }
                )
            }
        }
        fun open(list: String, tag: String) {
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag(list).fetchSemanticsNodes().size == 1
            }
            compose.onNodeWithTag(list).performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performClick()
        }
        open("learn_scroll", "learn_open_practice_library")
        compose.onNodeWithTag("practice_library_scroll").assertExists()
        compose.runOnIdle { owner = "library-luz" }
        compose.onNodeWithTag("practice_library_scroll").assertDoesNotExist()
        fun startEquations() {
            open("learn_scroll", "learn_open_practice_library")
            open("practice_library_scroll", "offline_lesson_equations")
            compose.onNodeWithTag("offline_next").performClick()
            for (choice in listOf(1, 2, 0)) {
                compose.onNodeWithTag("offline_option_$choice").performScrollTo().performClick()
                repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
            }
            compose.onNodeWithTag("lesson_practice_mochi").performScrollTo().performClick()
            compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        }
        startEquations()
        val field = compose.onNodeWithTag("verified_math_answer")
        field.performScrollTo().performTextReplacement("Luz privada")
        field.assertTextContains("Luz privada")
        restoration.emulateSavedInstanceStateRestore()
        field.assertTextContains("")
        field.performScrollTo().performTextReplacement("12345678")
        field.assertTextContains("12345678")
        restoration.emulateSavedInstanceStateRestore()
        field.assertTextContains("")
        field.performScrollTo().performTextReplacement("4")
        compose.onNodeWithText("Poner el signo menos").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        field.assertTextContains("-4")
        compose.runOnIdle { owner = "library-ana" }
        field.assertDoesNotExist()
        startEquations()
        field.assertTextContains("")
    }

    @Test fun completedFractionsLessonOpensFreshPercentageMock() {
        var grade by mutableStateOf("10")
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = "library-mock", grade = grade, testCompleted = true)),
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                    onRecordVerifiedPractice = { _, _, _, _, _ -> error("Ungraded lesson") }
                )
            }
        }
        fun open(list: String, tag: String) {
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag(list).fetchSemanticsNodes().size == 1
            }
            compose.onNodeWithTag(list).performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performClick()
        }
        open("learn_scroll", "learn_open_practice_library")
        compose.onNodeWithText("Nivel educativo de tu matrícula: 10").assertExists()
        for (nextGrade in listOf("11", "10", "11")) {
            compose.runOnIdle { grade = nextGrade }
            compose.onNodeWithTag("practice_library_scroll").assertDoesNotExist()
            open("learn_scroll", "learn_open_practice_library")
            compose.onNodeWithText("Nivel educativo de tu matrícula: $nextGrade").assertExists()
        }
        open("practice_library_scroll", "offline_lesson_fractions")
        compose.onNodeWithTag("narration_speed").performScrollTo().performClick()
        compose.onNodeWithTag("lesson_mock_exam").assertDoesNotExist()
        compose.onNodeWithTag("offline_next").performClick()
        repeat(3) {
            compose.onNodeWithTag("offline_option_0").performScrollTo().performClick()
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        compose.onNodeWithTag("lesson_mock_exam").performScrollTo().performClick()
        compose.onNodeWithTag("mock_answer").performScrollTo().performTextInput("12")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("practice_library_scroll").assertDoesNotExist()
        compose.onNodeWithTag("mock_answer").assertTextContains("12")
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×", substring = true)
        compose.onNodeWithText("Simulacro · ${PracticeCourse.PERCENTAGE.title}").assertExists()
        compose.onNodeWithText("Pregunta 1 de 3").assertExists()
        compose.onNodeWithTag("mock_close").performClick()
        compose.onNodeWithTag("learn_scroll").assertExists()
    }

    @Test fun completedBudgetMovesAheadOfLaterSavingsOnReturn() = budgetReturn(true)

    @Test fun partialBudgetOffersRetrievalBeforeScheduling() = budgetReturn(false)

    @Test fun perfectBudgetAfterPartialUsesCombinedHistoryOnReturn() = budgetReturn(true, true)

    private fun budgetReturn(perfect: Boolean, priorPartial: Boolean = false) {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), KianiDatabase::class.java
        ).build()
        try { checkBudgetReturn(KianiEducationRepository(db), perfect, priorPartial) } finally { db.close() }
    }

    private fun checkBudgetReturn(repo: KianiEducationRepository, perfect: Boolean, priorPartial: Boolean) {
        val grade = "secundaria"
        val owner = runBlocking { repo.register("Luz", grade) }
        val initial = runBlocking {
            if (priorPartial) repo.recordVerified(owner, VerifiedPracticeEvidence(
                PracticeCourse.BUDGET, com.example.domain.pedagogy.KaleMethod.VISUAL,
                1, 2, "00000000-0000-4000-8000-000000000060"
            ), grade)
            repo.learning(owner).second
        }
        var results by mutableStateOf(initial)
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val today = PracticeSchedule.today()
        prefs.edit().putLong(PracticeSchedule.dueKey(PracticeCourse.SAVINGS, owner), today + 7).apply()
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = owner, grade = grade, age = 20L, testCompleted = true), evaluations = results),
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                    requestedPractice = PracticeCourse.BUDGET.id,
                    onRecordVerifiedPractice = { course, method, correct, total, attempt ->
                        runCatching {
                            repo.recordVerified(owner, VerifiedPracticeEvidence(course, method, correct, total, attempt), grade)
                            results = repo.learning(owner).second
                        }
                    }
                )
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("kale_pace_picker")
        compose.onNodeWithText("Breve").performClick()
        click("verified_math_start")
        for (choice in listOf(1, if (perfect) 2 else 0)) {
            click("verified_choice_$choice")
            click("verified_math_check")
            click("verified_math_next")
        }
        compose.waitUntil(10000) {
            compose.onAllNodesWithTag("kale_evidence_saved").fetchSemanticsNodes().size == 1
        }
        val expected = if (perfect && !priorPartial) "Repetición espaciada" else "Práctica de recuperación"
        compose.onNodeWithTag("kale_return_method").performScrollTo()
            .assertTextContains("Al volver, según tu historial: $expected")
        val due = prefs.getLong(PracticeSchedule.dueKey(PracticeCourse.BUDGET, owner), 0L)
        if (!perfect) {
            assertEquals(0L, due)
            compose.onNodeWithTag("kale_review_retry").performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("kale_review_date").assertDoesNotExist()
            click("kale_finish")
            compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_review_verified"))
            compose.onNodeWithTag("learn_review_verified").performClick()
            compose.onNodeWithTag("kale_method_picker").performScrollTo().assertTextContains("Práctica de recuperación")
            return
        }
        assertEquals(today + 1L, due)
        val notice = requireNotNull(PracticeSchedule.notice(due, today))
        compose.onNodeWithTag("kale_review_date").assertTextContains(notice)
        click("kale_finish")
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_upcoming_review"))
        compose.onNodeWithText(notice).assertIsDisplayed()
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_later_savings"))
        compose.onNodeWithTag("learn_later_savings").assertTextContains(requireNotNull(PracticeSchedule.notice(today + 7, today)))
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_open_budget"))
        compose.onNodeWithTag("learn_open_budget").performClick()
        compose.onNodeWithTag("kale_method_picker").performScrollTo().assertTextContains(expected)
        compose.onNodeWithTag("kale_next_method").assertDoesNotExist()
    }

    @Test fun homeKeepsMissedLessonAfterPracticeAndHistoryChange() {
        val owner = "home-reader"
        var opened = ""
        val equation = EvaluationRecord(userId = owner, topicId = "verified_equations", correctCount = 1, totalCount = 3)
        var history by mutableStateOf(listOf(equation))
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                HomeScreen(
                    data = DashboardData(
                        profile = StudentProfile(userId = owner, grade = "decimo", age = 20L, testCompleted = true),
                        evaluations = history
                    ),
                    generatingTopics = false, surpriseDismissed = true,
                    onGenerateTopics = {}, onOpenPetWorld = {}, onOpenProgress = {},
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDismissEvolution = {}, onPostponeSurprise = {},
                    onOpenPractice = { opened = it }
                )
            }
        }
        fun open(tag: String) {
            compose.onNodeWithTag("home_scroll").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performClick()
        }
        open("home_reinforce_equations")
        compose.onNodeWithTag("offline_next").performClick()
        for (choice in listOf(1, 2, 1)) {
            compose.onNodeWithTag("offline_option_$choice").performScrollTo().performClick()
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        compose.onNodeWithTag("lesson_practice_mochi").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals("equations", opened)
            history = listOf(equation.copy(topicId = "verified_water", correctCount = 3))
        }
        restoration.emulateSavedInstanceStateRestore()
        open("home_resume_lesson_equations")
        compose.onNodeWithTag("lesson_retry_missed").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("lesson_discard_review").performScrollTo().performClick()
        compose.onNodeWithTag("home_resume_lesson_equations").assertDoesNotExist()
    }

    @Test fun learnRefreshesGroupedDatesOnlyForTheActiveProfile() {
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val today = PracticeSchedule.today()
        val first = "agenda-first"
        val second = "agenda-second"
        var owner by mutableStateOf(first)
        val budget = PracticeSchedule.dueKey(PracticeCourse.BUDGET, first)
        val savings = PracticeSchedule.dueKey(PracticeCourse.SAVINGS, first)
        val water = PracticeSchedule.dueKey(PracticeCourse.WATER, second)
        prefs.edit().putLong(budget, today - 1).putLong(savings, today)
            .putLong(water, today + 4).apply()
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = owner, grade = "decimo",
                        age = 20L, testCompleted = true)),
                    onStartLesson = { _, _, _ -> error("Unexpected lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {}
                )
            }
        }
        fun expect(tag: String, text: String) {
            compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).assertTextContains(text)
        }
        expect("learn_review_summary", "Tienes 2 repasos pendientes de 2 fechas. Empieza por el más antiguo.")
        compose.runOnIdle { prefs.edit().putLong(budget, today).apply() }
        expect("learn_review_day_$today", "Hoy · 2 repasos pendientes")
        compose.onNodeWithTag("learn_review_summary").assertDoesNotExist()
        compose.runOnIdle { prefs.edit().putLong(budget, today + 2).putLong(savings, today + 2).apply() }
        val pair = "${PracticeCourse.BUDGET.title} · ${PracticeCourse.SAVINGS.title}"
        expect("learn_review_courses", pair)
        compose.runOnIdle { owner = second }
        expect("learn_review_courses", PracticeCourse.WATER.title)
        compose.runOnIdle { prefs.edit().remove(savings).apply() }
        expect("learn_review_courses", PracticeCourse.WATER.title)
        expect("learn_review_date", requireNotNull(PracticeSchedule.notice(today + 4, today)))
        compose.runOnIdle { owner = first }
        expect("learn_review_courses", PracticeCourse.BUDGET.title)
    }

    @Test fun waterCycleFollowsLiveDatesWithoutReusingOldHints() {
        val owner = "home-reader"
        val water = EvaluationRecord(userId = owner, topicId = "verified_water", correctCount = 1, totalCount = 3)
        val grade = "decimo"
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val key = PracticeSchedule.dueKey(PracticeCourse.WATER, owner)
        val today = PracticeSchedule.today()
        fun schedule(day: Long) = prefs.edit().putLong(key, day).apply()
        schedule(today)
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                HomeScreen(
                    data = DashboardData(
                        profile = StudentProfile(userId = owner, grade = grade, age = 20L, testCompleted = true),
                        evaluations = listOf(water)
                    ),
                    generatingTopics = false, surpriseDismissed = true,
                    onGenerateTopics = {}, onOpenPetWorld = {}, onOpenProgress = {},
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDismissEvolution = {}, onPostponeSurprise = {},
                    onOpenPractice = { error("Review should stay in Home") }
                )
            }
        }
        fun openCycle() {
            compose.onNodeWithTag("home_scroll").performScrollToNode(hasTestTag("home_due_water_cycle"))
            compose.onNodeWithTag("home_due_water_cycle").performClick()
        }
        openCycle()
        compose.onNodeWithTag("lesson_toggle_hint").performScrollTo().performClick()
        compose.onNodeWithTag("lesson_return").performClick()
        openCycle()
        compose.onNodeWithTag("lesson_hint").assertExists()
        compose.runOnIdle { schedule(today + 2) }
        compose.onNodeWithTag("lesson_return").assertDoesNotExist()
        compose.onNodeWithTag("home_due_water_cycle").assertDoesNotExist()
        compose.runOnIdle { schedule(today) }
        openCycle()
        compose.onNodeWithTag("lesson_recall").assertExists()
        compose.onNodeWithTag("lesson_hint").assertDoesNotExist()
    }

    @Test fun homeReviewReopensOnlyInTheOriginalGrade() {
        val owner = "home-reader"
        val water = EvaluationRecord(userId = owner, topicId = "verified_water", correctCount = 1, totalCount = 3)
        var grade = "decimo"
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                HomeScreen(
                    data = DashboardData(
                        profile = StudentProfile(userId = owner, grade = grade, age = 20L, testCompleted = true),
                        evaluations = listOf(water), hasEducationalProfile = true
                    ),
                    generatingTopics = false, surpriseDismissed = true,
                    onGenerateTopics = {}, onOpenPetWorld = {}, onOpenProgress = {},
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDismissEvolution = {}, onPostponeSurprise = {},
                    lessonAdvice = {
                        val preferred = if (grade == "decimo") com.example.domain.pedagogy.KaleMediaMode.EXAMPLE else null
                        KaleProfileAdvice(PedagogicalStrategy.METACOGNICION, preferred)
                    },
                    onOpenPractice = { error("Review should stay in Home") }
                )
            }
        }
        compose.onNodeWithTag("home_scroll").performScrollToNode(hasTestTag("home_reinforce_water"))
        compose.onNodeWithTag("home_reinforce_water").performScrollTo().performClick()
        compose.onNodeWithTag("lesson_format").assertTextContains("Formato de la clase: Ejemplo práctico")
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithTag("offline_option_0").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("offline_option_0").assertExists()
        compose.runOnIdle { grade = "once" }
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("home_scroll").assertExists()
        compose.onNodeWithTag("lesson_return").assertDoesNotExist()
        compose.onNodeWithTag("offline_option_0").assertDoesNotExist()
        compose.onNodeWithTag("home_scroll").performScrollToNode(hasTestTag("home_reinforce_water"))
        compose.onNodeWithTag("home_reinforce_water").performScrollTo().performClick()
        compose.onNodeWithTag("lesson_format").assertTextContains("Formato de la clase: Texto y lectura")
        compose.onNodeWithTag("lesson_swap_order").performScrollTo().performClick()
        compose.onNodeWithTag("lesson_format").assertTextContains("Formato de la clase: Ejemplo práctico")
    }

    @Test fun resumingLibraryLessonDoesNotSettleScheduledReview() {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), KianiDatabase::class.java
        ).build()
        try { checkAgendaWallet(KianiEducationRepository(db)) } finally { db.close() }
    }

    private fun checkAgendaWallet(repo: KianiEducationRepository) {
        val grade = "primaria"
        val owner = runBlocking {
            val id = repo.register("Luz", grade)
            repo.addTopics(id, OfflineLearningLibrary.cards.single { it.id == "equations" }.title)
            repo.recordPractice(id, "local-equations", "equations", EvaluationType.QUIZ_LECCION, 3, 3)
            repo.recordVerified(id, VerifiedPracticeEvidence(
                PracticeCourse.PERCENTAGE, com.example.domain.pedagogy.KaleMethod.VISUAL,
                1, 3, "00000000-0000-4000-8000-000000000001"
            ), grade)
            id
        }
        val wallet = runBlocking { repo.offlineWallet(owner) }
        org.junit.Assert.assertTrue(wallet.balance > 0)
        val results = runBlocking { repo.learning(owner).second }
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val percentKey = PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, owner)
        val date = PracticeSchedule.today() - 1
        prefs.edit().putLong(percentKey, date).apply()
        val restoration = StateRestorationTester(compose)
        val active = mutableSetOf<String>()
        val factory = trackNarration(active)
        restoration.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                com.example.ui.components.LocalNarrationFactory provides factory
            ) {
                MentiTheme(accessibility = AccessibilitySettings()) {
                    LearnScreen(
                        data = DashboardData(profile = StudentProfile(userId = owner, grade = grade, testCompleted = true), evaluations = results),
                        onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                        onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                        onRecordVerifiedPractice = { course, method, correct, total, attempt ->
                            runCatching {
                                repo.recordVerified(owner, VerifiedPracticeEvidence(course, method, correct, total, attempt), grade)
                            }
                        }
                    )
                }
            }
        }
        fun reveal(list: String, tag: String) {
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag(list).fetchSemanticsNodes().singleOrNull()
                    ?.boundsInRoot?.isEmpty == false
            }
            compose.onNodeWithTag(list).performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).assertIsDisplayed()
        }
        fun show(tag: String) = reveal("learn_scroll", tag)
        fun answer(index: Int) {
            compose.onNodeWithTag("offline_option_$index").performScrollTo().performClick()
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        show("learn_open_practice_library")
        compose.onNodeWithTag("learn_open_practice_library").performClick()
        // Finish the asynchronous bank update before switching Compose owners in Robolectric.
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("practice_library_scroll").fetchSemanticsNodes().size == 1 &&
                compose.onAllNodesWithTag("library_loading").fetchSemanticsNodes().isEmpty()
        }
        compose.waitForIdle()
        reveal("practice_library_scroll", "offline_lesson_fractions")
        compose.onNodeWithTag("offline_lesson_fractions").performClick()
        compose.onNodeWithTag("offline_next").performClick()
        answer(1)
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithText("Volver").performClick()
        restoration.emulateSavedInstanceStateRestore()
        show("learn_resume_recommended")
        compose.onNodeWithTag("learn_pending_review_notice").assertTextContains("no da Koins", substring = true)
        compose.onNodeWithTag("learn_resume_recommended").performClick()
        compose.onNodeWithText("Reto 2 de 3").assertExists()
        answer(3)
        answer(2)
        compose.onNodeWithText("Práctica completada").assertExists()
        val pending = compose.onNodeWithTag("lesson_pending_review")
        pending.performScrollTo().assertIsDisplayed().assertTextContains("Porcentajes", substring = true)
        val otherKey = PracticeSchedule.dueKey(PracticeCourse.SAVINGS, owner)
        compose.runOnIdle { prefs.edit().putLong(otherKey, date).apply() }
        fun listen(): String {
            compose.onNodeWithTag("narration_control").performScrollTo().performClick()
            return compose.runOnIdle { active.single() }
        }
        val notice = pending.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text].single().text
        val withReminder = listen()
        check(withReminder.endsWith(notice) && PracticeCourse.SAVINGS.title !in withReminder)
        compose.runOnIdle { prefs.edit().putLong(percentKey, PracticeSchedule.today() + 3).apply() }
        pending.assertDoesNotExist()
        compose.runOnIdle { check(active.isEmpty()) }
        assertEquals(withReminder.removeSuffix(" $notice"), listen())
        compose.runOnIdle { prefs.edit().remove(otherKey).putLong(percentKey, date).apply() }
        pending.assertExists()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithText("Volver").performClick()
        restoration.emulateSavedInstanceStateRestore()
        show("learn_due_percent")
        compose.onNodeWithTag("learn_resume_recommended").assertDoesNotExist()
        compose.onNodeWithTag("learn_pending_review_notice").assertDoesNotExist()
        assertEquals(date, prefs.getLong(percentKey, 0L))
        runBlocking {
            assertEquals(wallet, repo.offlineWallet(owner))
            assertEquals(results.map { it.id }, repo.learning(owner).second.map { it.id })
        }
        val start = completePercentReview()
        runBlocking {
            assertEquals(wallet, repo.offlineWallet(owner))
            val attempts = repo.learning(owner).second.filter { it.topicId == "verified_percent" }
            assertEquals(2, attempts.size)
            assertEquals(2L, attempts.first().correctCount)
            assertEquals(2L, attempts.first().totalCount)
        }
        val next = prefs.getLong(percentKey, 0L)
        org.junit.Assert.assertTrue(next in (start + 3)..(PracticeSchedule.today() + 3))
        restoration.emulateSavedInstanceStateRestore()
        show("learn_upcoming_review")
        compose.onNodeWithTag("learn_reviews_current").assertIsDisplayed()
        compose.onNodeWithTag("learn_review_date").assertTextContains(
            requireNotNull(PracticeSchedule.notice(next, PracticeSchedule.today())))
        compose.onNodeWithTag("learn_due_percent").assertDoesNotExist()
        runBlocking {
            assertEquals(wallet, repo.offlineWallet(owner))
            assertEquals(2, repo.learning(owner).second.count { it.topicId == "verified_percent" })
        }
    }

    @Test fun sameDayReviewsKeepDatesUntilOnlyOneCourseIsCompleted() {
        val writes = mutableListOf<PracticeCourse>()
        val owner = "same-day-learn"
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val waterKey = PracticeSchedule.dueKey(PracticeCourse.WATER, owner)
        val percentKey = PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, owner)
        val date = PracticeSchedule.today() - 1
        prefs.edit().putLong(percentKey, date).putLong(waterKey, date).apply()
        val percent = EvaluationRecord(userId = owner, topicId = "verified_percent", correctCount = 1, totalCount = 3)
        val water = percent.copy(topicId = "verified_water", correctCount = 2)
        var results by mutableStateOf(listOf(percent, water))
        val grade = "primaria"
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = owner, grade = grade, testCompleted = true), evaluations = results),
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                    onRecordVerifiedPractice = { course, _, _, _, _ ->
                        writes.add(course)
                        Result.success(Unit)
                    }
                )
            }
        }
        fun show(tag: String) {
            compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag(tag))
        }
        fun checkAdvice(course: String) {
            show("learn_scheduled_advice_$course")
            compose.onNodeWithTag("learn_scheduled_advice_$course").assertIsDisplayed()
            show("learn_open_verified_math")
            compose.onNodeWithTag("learn_review_verified").assertDoesNotExist()
        }
        checkAdvice("percent")
        for ((course, clue) in listOf("water" to "energía", "percent" to "fracciones")) {
            show("learn_review_day_$date")
            compose.onNodeWithTag("learn_review_day_$date").assertTextContains("2 repasos pendientes", substring = true)
            show("learn_due_$course")
            compose.onNodeWithTag("learn_due_$course").performClick()
            compose.onNodeWithTag("lesson_recall").assertTextContains(clue, substring = true)
            compose.onNodeWithTag("lesson_return").performClick()
            compose.onNodeWithTag("verified_math_exit").performScrollTo().performClick()
            assertEquals(date, prefs.getLong(percentKey, 0L))
            assertEquals(date, prefs.getLong(waterKey, 0L))
        }
        assertEquals(emptyList<PracticeCourse>(), writes)

        val start = completePercentReview()
        compose.runOnIdle { results = listOf(percent.copy(correctCount = 3)) + results }
        checkAdvice("water")
        show("learn_upcoming_review")
        compose.onNodeWithTag("learn_reviews_current").assertDoesNotExist()
        show("learn_review_day_$date")
        compose.onNodeWithTag("learn_review_day_$date").assertTextContains("1 repaso pendiente", substring = true)
        show("learn_due_water")
        compose.onNodeWithTag("learn_due_water").assertIsDisplayed()
        compose.onNodeWithTag("learn_due_percent").assertDoesNotExist()
        assertEquals(date, prefs.getLong(waterKey, 0L))
        assertEquals(listOf(PracticeCourse.PERCENTAGE), writes)
        org.junit.Assert.assertTrue(prefs.getLong(percentKey, 0L) in (start + 3)..(PracticeSchedule.today() + 3))
    }

    private fun completePercentReview(): Long {
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_due_percent"))
        click("learn_due_percent")
        compose.onNodeWithTag("lesson_return").performClick()
        click("kale_pace_picker")
        compose.onNodeWithText("Breve").performClick()
        click("verified_math_start")
        val start = PracticeSchedule.today()
        for (response in listOf("14", "102")) {
            compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextReplacement(response)
            click("verified_math_check")
            click("verified_math_next")
        }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("kale_evidence_saved").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("kale_evidence_saved").performScrollTo().assertIsDisplayed()
        click("kale_finish")
        return start
    }

    @Test fun restoredReviewRetryKeepsOriginalDayAndReplacesPendingSpeech() {
        ProfileRoomFixture().use { fixture ->
            val repo = KianiEducationRepository(fixture.db)
            val owner = runBlocking { repo.register("Luz", "secundaria") }
            val course = PracticeCourse.BUDGET
            val key = PracticeSchedule.dueKey(course, owner)
            val prefs = ApplicationProvider.getApplicationContext<Context>()
                .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
            var day = 20000L
            prefs.edit().putLong(key, day).apply()
            val active = mutableSetOf<String>()
            val factory = trackNarration(active)
            val attempts = mutableListOf<String>()
            val restoration = StateRestorationTester(compose)
            restoration.setContent {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.example.ui.components.LocalNarrationFactory provides factory
                ) {
                    MentiTheme(accessibility = AccessibilitySettings()) {
                        com.example.ui.components.VerifiedMathPractice(
                            owner, PedagogicalStrategy.CARGA_COGNITIVA, null, {}, course,
                            readDay = { day },
                            onRecordEvidence = { selected, method, correct, total, id ->
                                attempts.add(id)
                                runCatching {
                                    repo.recordVerified(owner,
                                        VerifiedPracticeEvidence(selected, method, correct, total, id), "secundaria")
                                    if (attempts.size == 1) throw java.net.SocketTimeoutException()
                                }
                            }
                        )
                    }
                }
            }
            fun tap(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
            fun awaitTag(tag: String) = compose.waitUntil(10000) {
                compose.onAllNodesWithTag(tag).fetchSemanticsNodes().size == 1
            }
            tap("verified_math_start")
            for (choice in listOf(0, 2)) {
                tap("verified_choice_$choice")
                tap("verified_math_check")
                tap("verified_math_next")
            }
            awaitTag("kale_evidence_connection")
            val notice = compose.onNodeWithTag("kale_review_pending_save").fetchSemanticsNode()
                .config[androidx.compose.ui.semantics.SemanticsProperties.Text].single().text
            tap("narration_control")
            compose.runOnIdle {
                check(notice in active.single() && course.title in notice)
                assertEquals(day, prefs.getLong(key, 0L))
                day++
            }
            restoration.emulateSavedInstanceStateRestore()
            awaitTag("kale_evidence_saved")
            compose.onNodeWithTag("kale_review_pending_save").assertDoesNotExist()
            compose.onNodeWithTag("kale_review_completed").assertTextContains("en 2 días", substring = true)
            compose.runOnIdle { check(active.isEmpty()) }
            tap("narration_control")
            compose.runOnIdle {
                check("en 2 días" in active.single() && notice !in active.single())
                assertEquals(20003L, prefs.getLong(key, 0L))
                assertEquals(2, attempts.size)
                assertEquals(1, attempts.distinct().size)
            }
            assertEquals(1L, runBlocking { fixture.db.records().verifiedCount(owner) })
        }
    }

    @Test fun resumedSummaryAnnouncesDueCourseWithoutSavingAgain() {
        val screen = object : androidx.lifecycle.LifecycleOwner {
            override val lifecycle = androidx.lifecycle.LifecycleRegistry(this)
        }
        val active = mutableSetOf<String>()
        val factory = trackNarration(active)
        val course = PracticeCourse.BUDGET
        val owner = "budget-summary-rollover"
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        var day = 20000L
        val attempts = mutableListOf<String>()
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.lifecycle.compose.LocalLifecycleOwner provides screen,
                com.example.ui.components.LocalNarrationFactory provides factory
            ) {
                MentiTheme(accessibility = AccessibilitySettings()) {
                    com.example.ui.components.VerifiedMathPractice(
                        owner, PedagogicalStrategy.CARGA_COGNITIVA, null, {}, course,
                        readDay = { day },
                        onRecordEvidence = { _, _, _, _, id ->
                            attempts.add(id)
                            Result.success(Unit)
                        }
                    )
                }
            }
        }
        fun resume() = compose.runOnIdle {
            screen.lifecycle.currentState = androidx.lifecycle.Lifecycle.State.RESUMED
        }
        fun tap(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        resume()
        tap("verified_math_start")
        for (choice in listOf(1, 2)) {
            tap("verified_choice_$choice")
            tap("verified_math_check")
            tap("verified_math_next")
        }
        compose.waitUntil(10000) {
            compose.onAllNodesWithTag("kale_evidence_saved").fetchSemanticsNodes().size == 1
        }
        tap("narration_control")
        compose.runOnIdle {
            check("mañana" in active.single())
            screen.lifecycle.currentState = androidx.lifecycle.Lifecycle.State.STARTED
            day++
        }
        resume()
        val message = "Ya puedes repasar ${course.title}."
        compose.onNodeWithText(message).performScrollTo().assertIsDisplayed()
        compose.runOnIdle { check(active.isEmpty()) }
        tap("narration_control")
        compose.runOnIdle {
            check(message in active.single() && "mañana" !in active.single())
            assertEquals(1, attempts.size)
            assertEquals(day, prefs.getLong(PracticeSchedule.dueKey(course, owner), 0L))
            screen.lifecycle.currentState = androidx.lifecycle.Lifecycle.State.DESTROYED
        }
    }

    @Test fun overdueFinancialReviewsAdvanceOnlyAfterMastery() = checkReviewInterval(0, 3L)

    @Test fun secondBudgetReviewAnnouncesSevenDays() = checkReviewInterval(1, 7L)

    private fun checkReviewInterval(level: Int, days: Long) {
        val active = mutableSetOf<String>()
        val factory = trackNarration(active)
        val owner = "financial-review"
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val budget = PracticeSchedule.dueKey(PracticeCourse.BUDGET, owner)
        val savings = PracticeSchedule.dueKey(PracticeCourse.SAVINGS, owner)
        val today = PracticeSchedule.today()
        val writes = mutableListOf<Pair<PracticeCourse, Int>>()
        prefs.edit().putInt("${PracticeCourse.BUDGET.progressScope(owner)}:level", level)
            .putLong(budget, today - 1).putLong(savings, today - 1).apply()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                com.example.ui.components.LocalNarrationFactory provides factory
            ) {
                MentiTheme(accessibility = AccessibilitySettings()) {
                    LearnScreen(
                        data = DashboardData(profile = StudentProfile(userId = owner, grade = "autodidacta",
                            age = 20L, testCompleted = true)),
                        onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                        onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                        onRecordVerifiedPractice = { course, _, correct, total, _ ->
                            check(total == 2)
                            writes.add(course to correct)
                            Result.success(Unit)
                        }
                    )
                }
            }
        }
        fun tap(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun review(course: PracticeCourse, first: Int) {
            val tag = "learn_due_${course.id}"
            compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performClick()
            compose.onNodeWithTag("lesson_recall").assertExists()
            compose.onNodeWithTag("lesson_return").performClick()
            tap("kale_pace_picker")
            compose.onNodeWithText("Breve").performClick()
            tap("verified_math_start")
            for (choice in listOf(first, 2)) {
                tap("verified_choice_$choice")
                tap("verified_math_check")
                tap("verified_math_next")
            }
            compose.waitUntil(10000) {
                compose.onAllNodesWithTag("kale_evidence_saved").fetchSemanticsNodes().size == 1
            }
        }
        review(PracticeCourse.BUDGET, if (level == 0) 0 else 2)
        compose.onNodeWithTag("kale_review_completed").assertTextContains("en $days días", substring = true)
        assertEquals(today + days, prefs.getLong(budget, 0L))
        tap("narration_control")
        compose.runOnIdle {
            val script = active.single()
            check("en $days días" in script)
            check(requireNotNull(PracticeSchedule.spokenNotice(today + days, today)) in script)
        }
        assertEquals(today - 1, prefs.getLong(savings, 0L))
        tap("kale_finish")
        restoration.emulateSavedInstanceStateRestore()
        review(PracticeCourse.SAVINGS, 2)
        compose.onNodeWithTag("kale_review_tomorrow").assertExists()
        tap("narration_control")
        compose.runOnIdle { check("mañana" in active.single()) }
        assertEquals(today + 1, prefs.getLong(savings, 0L))
        assertEquals(today + days, prefs.getLong(budget, 0L))
        assertEquals(listOf(PracticeCourse.BUDGET to 2, PracticeCourse.SAVINGS to 1), writes)
    }

    @Test fun lastReviewClearsDayAndKeepsNextDateAfterRestoration() {
        val writes = mutableListOf<PracticeCourse>()
        val owner = "last-review-learn"
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val percentKey = PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, owner)
        val date = PracticeSchedule.today() - 1
        prefs.edit().putLong(percentKey, date).apply()
        val grade = "primaria"
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = owner, grade = grade, testCompleted = true)),
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                    onRecordVerifiedPractice = { course, _, _, _, _ ->
                        writes.add(course)
                        Result.success(Unit)
                    }
                )
            }
        }
        fun show(tag: String) {
            compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag(tag))
        }
        show("learn_review_day_$date")
        compose.onNodeWithTag("learn_review_day_$date").assertIsDisplayed()
        val start = completePercentReview()
        val next = prefs.getLong(percentKey, 0L)
        org.junit.Assert.assertTrue(next in (start + 3)..(PracticeSchedule.today() + 3))
        repeat(2) { pass ->
            if (pass == 1) restoration.emulateSavedInstanceStateRestore()
            show("learn_upcoming_review")
            compose.onNodeWithTag("learn_reviews_current").assertIsDisplayed()
            compose.onNodeWithTag("learn_review_day_$date").assertDoesNotExist()
            compose.onNodeWithTag("learn_due_percent").assertDoesNotExist()
            compose.onNodeWithText(requireNotNull(PracticeSchedule.notice(next, PracticeSchedule.today()))).assertIsDisplayed()
            assertEquals(next, prefs.getLong(percentKey, 0L))
            assertEquals(listOf(PracticeCourse.PERCENTAGE), writes)
        }
    }

    @Test fun dueShortcutOpensChosenRecallAndReturnsToTheSamePractice() {
        val owner = "scheduled-learn"
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val waterKey = PracticeSchedule.dueKey(PracticeCourse.WATER, owner)
        prefs.edit().putLong(PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, owner), 1L)
            .putLong(waterKey, 2L).apply()
        // A plain variable changes the grade only on recreation, without live recomposition.
        var grade = "10"
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = owner, grade = grade, testCompleted = true)),
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                    onRecordVerifiedPractice = { _, _, _, _, _ -> error("Review is ungraded") }
                )
            }
        }
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_due_water"))
        compose.onNodeWithTag("learn_due_water").performClick()
        compose.onNodeWithTag("lesson_recall").assertTextContains("energía", substring = true)
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("lesson_recall").assertTextContains("energía", substring = true)
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithText("Ciclo del agua con Mochi").assertIsDisplayed()
        compose.onNodeWithTag("verified_math_exit").performScrollTo().performClick()
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_due_water"))
        compose.onNodeWithTag("learn_due_water").performClick()
        compose.onNodeWithTag("lesson_recall").assertExists()
        compose.runOnIdle { grade = "11" }
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("learn_scroll").assertExists()
        compose.onNodeWithTag("lesson_recall").assertDoesNotExist()
        compose.onNodeWithTag("verified_math_exit").assertDoesNotExist()
        val other = PracticeSchedule.owner(prefs, owner, grade)
        assertEquals(emptyList<PracticeCourse>(), PracticeSchedule.dueCourses(other, prefs.all, 3L, emptySet()))
        prefs.edit().putLong(PracticeSchedule.dueKey(PracticeCourse.WATER, other), 9L).apply()
        assertEquals(2L, prefs.getLong(waterKey, 0L))
        assertEquals(9L, prefs.getLong(PracticeSchedule.dueKey(PracticeCourse.WATER, other), 0L))
    }

    @Test fun spacedPracticeKeepsOriginalOrderEvenWithPendingErrors() {
        val content = requireNotNull(OfflineLearningLibrary.open("fractions"))
        val topic = LearningTopic(id = "fractions", title = content.card.title,
            subject = "Práctica local", localReviewIndices = listOf(2))
        var session = LessonSessionUiState()
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(privateProfile = true, data = DashboardData(
                    profile = StudentProfile(userId = "local", testCompleted = true), topics = listOf(topic)),
                    onStartLesson = { selected, index, type ->
                        assertEquals(0, index)
                        assertEquals(EvaluationType.REPASO_ESPACIADO, type)
                        session = content.privateSession(selected, type)
                    }, onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {})
            }
        }
        val tag = "topic_review_button_fractions"
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag(tag))
        compose.onNodeWithTag(tag).assertTextContains("Práctica espaciada").performScrollTo().performClick()
        compose.runOnIdle {
            val lesson = requireNotNull(session.lesson)
            assertEquals("Práctica espaciada · ${topic.title}", lesson.lessonTitle)
            assertEquals(content.intro, lesson.microIntroBody)
            assertEquals(emptyList<Int>(), session.initialReviewIndices)
            assertEquals(listOf("local_0", "local_1", "local_2"), lesson.activities.map { it.id })
        }
    }

    @Test fun selectedTopicOpensExistingVerifiedTeacherWithoutRequestingRemoteLesson() {
        var requests = 0
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    privateProfile = true,
                    data = DashboardData(
                        profile = StudentProfile(userId = "kale-topic-ui", testCompleted = true),
                        topics = listOf(LearningTopic(id = "water", title = "Ciclo del agua",
                            subject = "Ciencias Naturales", totalLessons = 1))
                    ),
                    onStartLesson = { _, _, _ -> requests++ },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {}
                )
            }
        }
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("topic_mock_water"))
        compose.onNodeWithTag("topic_mock_water").performClick()
        for (option in listOf(0, 2, 0)) {
            compose.onNodeWithTag("mock_result").assertDoesNotExist()
            compose.onNodeWithTag("mock_review").assertDoesNotExist()
            compose.onNodeWithTag("mock_option_$option").performScrollTo().performClick()
            compose.onNodeWithTag("mock_next").performScrollTo().performClick()
        }
        compose.onNodeWithTag("mock_result").assertTextContains("1 de 3", substring = true)
        compose.onNodeWithTag("mock_retry").performScrollTo().performClick()
        repeat(2) {
            compose.onNodeWithTag("mock_feedback_audio").assertDoesNotExist()
            compose.onNodeWithTag("mock_option_1").performScrollTo().performClick()
            compose.onNodeWithTag("mock_next").performScrollTo().performClick()
        }
        compose.onNodeWithTag("mock_result").assertTextContains("1 de 3", substring = true)
            .assertTextContains("3 de 3", substring = true)
        compose.onNodeWithTag("mock_retry").assertDoesNotExist()
        compose.onNodeWithTag("mock_close").performClick()
        assertEquals(0, requests)
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("topic_review_button_water"))
        compose.onNodeWithTag("topic_review_button_water").assertTextContains("Práctica espaciada").performClick()
        compose.onNodeWithTag("lesson_recall").assertTextContains("energía", substring = true)
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithText("Ciclo del agua con Mochi").assertIsDisplayed()
        compose.onNodeWithTag("verified_math_exit").performScrollTo().performClick()
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("topic_verified_practice_water"))
        compose.onNodeWithTag("topic_verified_practice_water").performClick()
        compose.onNodeWithText("Ciclo del agua con Mochi").assertIsDisplayed()
        assertEquals(0, requests)
    }
    @Test fun connectedProfileMethodActuallyOpensTheMatchingTeacherMethodWithoutRemoteGeneration() =
        checkProfileMethod(true)

    @Test fun privateP1WorksWithoutLegacyDiagnostic() = checkProfileMethod(false)

    private fun checkProfileMethod(legacyCompleted: Boolean) {
        var grade by mutableStateOf("secundaria")
        val courses = mutableListOf<String>()
        var requests = 0
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = "kale-connected-ui", grade = grade,
                        testCompleted = legacyCompleted), hasEducationalProfile = true),
                    onStartLesson = { _, _, _ -> requests++ },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                    connectedRecommendation = { course ->
                        courses.add(course)
                        KaleProfileAdvice(PedagogicalStrategy.APRENDIZAJE_DOMINIO, com.example.domain.pedagogy.KaleMediaMode.VOICE)
                    }
                )
            }
        }
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_open_verified_math"))
        compose.onNodeWithTag("learn_open_verified_math").performClick()
        compose.onNodeWithTag("kale_method_picker").performScrollTo().assertTextContains("Aprendizaje por dominio")
        compose.onNodeWithTag("kale_media_recommendation").performScrollTo()
            .assertTextContains("Formato recomendado: Voz y audio")
        compose.onNodeWithTag("kale_method_picker").performScrollTo().performClick()
        compose.onNodeWithText("Lectura y escritura").performScrollTo().performClick()
        compose.onNodeWithTag("kale_media_recommendation").performScrollTo()
            .assertTextContains("Formato recomendado: Texto y lectura")
        for (level in listOf("decimo", "secundaria")) {
            compose.runOnIdle { grade = level }
            compose.onNodeWithTag("kale_method_picker").assertDoesNotExist()
            compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_open_verified_math"))
        }
        assertEquals(listOf("percent"), courses)
        assertEquals(0, requests)
    }


    @Test fun reopeningCourseUsesOnlySavedEvidenceFromCurrentOwnerAndCourse() {
        val owner = "kale-reopen-ui"
        var dashboard by mutableStateOf(
            DashboardData(
                profile = StudentProfile(userId = owner, grade = "secundaria", testCompleted = true),
                hasEducationalProfile = true
            )
        )
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = dashboard,
                    onStartLesson = { _, _, _ -> },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                    connectedRecommendation = { KaleProfileAdvice(PedagogicalStrategy.RECUPERACION_ACTIVA) }
                )
            }
        }

        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_open_verified_math"))
        compose.onNodeWithTag("learn_open_verified_math").performClick()
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Práctica de recuperación")
        compose.onNodeWithTag("verified_math_exit").performClick()

        compose.runOnIdle {
            dashboard = dashboard.copy(
                evaluations = listOf(
                    EvaluationRecord(
                        userId = owner,
                        topicId = "verified_percent",
                        correctCount = 0,
                        totalCount = 3
                    ),
                    EvaluationRecord(
                        userId = "different-owner",
                        topicId = "verified_percent",
                        correctCount = 3,
                        totalCount = 3
                    ),
                    EvaluationRecord(
                        userId = owner,
                        topicId = "verified_water",
                        correctCount = 3,
                        totalCount = 3
                    )
                )
            )
        }
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_open_verified_math"))
        compose.onNodeWithTag("learn_open_verified_math").performClick()

        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Aprendizaje por dominio")
        compose.onNodeWithText(
            "Por tu resultado verificado anterior, Mochi sugiere reforzar la base paso a paso. Puedes cambiar el método."
        ).performScrollTo().assertIsDisplayed()
    }


    @Test fun perfectResultMovesReviewToNextTopicAndClearsItWhenDone() {
        val owner = "review-ui"
        val water = EvaluationRecord(userId = owner, topicId = "verified_water", correctCount = 1, totalCount = 3)
        val math = water.copy(topicId = "verified_percent", correctCount = 2)
        var results by mutableStateOf(listOf(water, math))
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = owner, testCompleted = true),
                        evaluations = results),
                    onStartLesson = { _, _, _ -> error("Unexpected remote lesson") },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {}
                )
            }
        }
        val list = compose.onNodeWithTag("learn_scroll")
        val review = compose.onNodeWithTag("learn_review_verified")
        list.performScrollToNode(hasTestTag("learn_review_verified"))
        review.assertTextContains("Repasar Ciclo del agua").performClick()
        compose.onNodeWithText("Ciclo del agua con Mochi").assertIsDisplayed()
        compose.runOnIdle { results = listOf(water.copy(correctCount = 3)) + results }
        compose.onNodeWithTag("verified_math_exit").performClick()
        list.performScrollToNode(hasTestTag("learn_review_verified"))
        review.assertTextContains("Repasar ${com.example.domain.pedagogy.PracticeCourse.PERCENTAGE.title}")
        compose.runOnIdle { results = listOf(math.copy(correctCount = 3)) + results }
        list.performScrollToNode(hasTestTag("learn_open_verified_math"))
        review.assertDoesNotExist()
    }
}
