package com.example.ui.components

import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.ThemeMode
import com.example.ui.theme.MentiTheme
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import com.example.domain.pedagogy.PracticeSchedule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.KalePracticeEvaluator
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class VerifiedMathPracticeUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun adaptiveRetrySeparatesScoresMethodsAndGuidanceAcrossRestoration() {
        val restoration = StateRestorationTester(compose)
        val attempts = mutableListOf<Triple<String, KaleMethod, Int>>()
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("retry-history", PedagogicalStrategy.CARGA_COGNITIVA, null, {},
                    onRecordEvidence = { _, method, score, total, id ->
                        assertEquals(2, total)
                        attempts.add(Triple(id, method, score))
                        Result.success(Unit)
                    })
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun answer(value: String, review: Boolean = false) {
            compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput(value)
            click("verified_math_check")
            if (review) click("mochi_guidance_toggle")
            click("verified_math_next")
        }
        click("kale_pace_picker")
        compose.onNodeWithText("Breve").performClick()
        click("verified_math_start")
        answer("1", review = true)
        answer("1")
        compose.onNodeWithTag("kale_previous_result").assertDoesNotExist()
        click("kale_adaptive_retry")
        compose.onNodeWithTag("mochi_retry_guidance").assertTextContains("Porcentajes", substring = true)
        compose.onNodeWithTag("math_retry_focus").assertTextContains("Revisa el reto 1", substring = true)
        compose.onNodeWithTag("math_retry_example").assertDoesNotExist()
        click("math_retry_toggle")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("math_retry_example").assertExists()
        compose.runOnIdle { assertEquals(1, attempts.size) }
        click("verified_math_start")
        compose.onNodeWithTag("math_retry_focus").assertDoesNotExist()
        answer("1")
        answer("10")
        compose.onNodeWithTag("kale_previous_result").assertTextContains("0 de 2 (0%)", substring = true)
        compose.onNodeWithTag("narration_control").assertTextContains("Escuchar comparación", substring = true)
        compose.onNodeWithTag("kale_traditional_result").assertTextContains("1 de 2", substring = true)
        click("kale_toggle_corrections")
        compose.onNodeWithTag("kale_correction_1").assertExists()
        compose.onNodeWithTag("mochi_reviewed_1").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(listOf(0, 1), attempts.map { it.third })
            assertEquals(2, attempts.map { it.first }.distinct().size)
            assertEquals(listOf(KaleMethod.MICROAPRENDIZAJE, KaleMethod.DOMINIO), attempts.map { it.second })
        }
    }

    @Test fun numericReviewKeepsFirstScoreAndRecordsOnceAcrossRestoration() {
        val restoration = StateRestorationTester(compose)
        val ids = mutableListOf<String>()
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("numeric-review", PedagogicalStrategy.CARGA_COGNITIVA, null, {},
                    onRecordEvidence = { course, _, score, total, id ->
                        assertEquals(PracticeCourse.PERCENTAGE, course)
                        assertEquals(1, score)
                        assertEquals(2, total)
                        ids.add(id)
                        Result.success(Unit)
                    })
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun answer(value: String) {
            compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput(value)
            click("verified_math_check")
        }
        click("verified_math_start")
        answer("1")
        repeat(3) { click("mochi_guidance_toggle") }
        restoration.emulateSavedInstanceStateRestore()
        compose.runOnIdle { assertEquals(0, ids.size) }
        click("verified_math_next")
        answer("10")
        click("verified_math_next")
        compose.onNodeWithTag("kale_traditional_result").assertTextContains("1 de 2", substring = true)
        compose.runOnIdle { assertEquals(1, ids.size) }
        restoration.emulateSavedInstanceStateRestore()
        click("kale_toggle_corrections")
        compose.onNodeWithTag("mochi_reviewed_1").assertExists()
        compose.onNodeWithTag("mochi_reviewed_2").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, ids.size) }
    }

    @Test fun incorrectAnswerOpensTeacherGuidanceWithoutChangingAttempt() {
        val restoration = StateRestorationTester(compose)
        val course = PracticeCourse.BUDGET
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("teacher-review", PedagogicalStrategy.CARGA_COGNITIVA, null, {}, course,
                    onRecordEvidence = { _, _, _, _, _ -> error("Registro prematuro") })
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("verified_math_start")
        compose.onNodeWithTag("mochi_guidance_toggle").assertDoesNotExist()
        click("verified_choice_2")
        click("verified_math_check")
        click("mochi_guidance_toggle")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("mochi_guidance").assertTextContains(course.exampleExplanation, substring = true)
        compose.onNodeWithTag("narration_control").assertTextContains("Escuchar el repaso", substring = true)
        click("mochi_guidance_toggle")
        compose.onNodeWithTag("mochi_guidance").assertDoesNotExist()
        click("mochi_guidance_toggle")
        click("verified_math_next")
        compose.onNodeWithTag("mochi_guidance").assertDoesNotExist()
        compose.onNodeWithText(course.reinforcement).assertExists()
    }

    @Test fun discountRetryKeepsTheAdvancedProblemAndReleasesVoiceOnCourseChange() {
        val course = mutableStateOf(PracticeCourse.PERCENTAGE)
        val spoken = mutableListOf<String>()
        var stops = 0
        val factory: (Context) -> NarrationPlayer = {
            object : NarrationPlayer {
                override val preparing = false
                override var playing = false
                override val message: String? = null
                override fun play(text: String, speed: Float) {
                    spoken.add(text)
                    playing = true
                }
                override fun stop() {
                    if (playing) stops++
                    playing = false
                }
                override fun close() = stop()
            }
        }
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(LocalNarrationFactory provides factory) {
                MentiTheme(accessibility = AccessibilitySettings()) {
                    VerifiedMathPractice("discount-review", PedagogicalStrategy.CARGA_COGNITIVA,
                        null, {}, course = course.value)
                }
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("kale_pace_picker")
        compose.onNodeWithText("Breve").performClick()
        click("verified_math_start")
        for (answer in listOf("15", "18")) {
            compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput(answer)
            click("verified_math_check")
            click("verified_math_next")
        }
        click("kale_adaptive_retry")
        compose.onNodeWithTag("math_retry_focus")
            .assertTextContains("Revisa el reto 2 · Calculaste el descuento", substring = true)
            .assertTextContains("120 pesos", substring = true)
        click("math_retry_toggle")
        compose.onNodeWithTag("math_retry_example").assertTextContains("120 − 18 = 102", substring = true)
        click("math_retry_control")
        compose.runOnIdle {
            assertTrue(spoken.single().contains("Calculaste el descuento"))
            course.value = PracticeCourse.BUDGET
        }
        compose.onNodeWithTag("math_retry_focus").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, stops) }
    }

    @Test fun budgetLessonAndPracticeReleaseSpeechBeforeSwitching() {
        val events = mutableListOf<String>()
        var delayVoice = false
        val callbacks = mutableListOf<(Int) -> Unit>()
        val factory: (android.content.Context) -> NarrationPlayer = {
            object : NarrationPlayer {
                private val startup = NarrationStartup({ _, _ -> }, {})
                override var preparing = false
                override var playing = false
                override val message: String? = null
                override fun play(text: String, speed: Float) {
                    if (delayVoice) {
                        preparing = true
                        callbacks.add(startup.begin({ error("Unexpected timeout") }) {
                            events.add("late voice")
                        })
                        return
                    }
                    events.add("$speed $text")
                    playing = true
                }
                override fun stop() {
                    startup.cancel()
                    if (preparing) events.add("cancel")
                    preparing = false
                    if (playing) events.add("stop")
                    playing = false
                }
                override fun close() = stop()
            }
        }
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(LocalNarrationFactory provides factory) {
                MentiTheme(accessibility = AccessibilitySettings()) {
                    VerifiedMathPractice("budget-handoff", PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                        null, {}, course = PracticeCourse.BUDGET, practiceGame = MochiArcade.Game.MEMORY,
                        preferredMedia = com.example.domain.pedagogy.KaleMediaMode.NARRATED_EXAMPLE)
                }
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("narration_speed")
        click("narration_control")
        click("kale_review_budget")
        compose.runOnIdle {
            assertEquals(2, events.size)
            assertTrue(events.first().startsWith("1.15 "))
            assertEquals("stop", events.last())
        }
        click("narration_control")
        compose.onNodeWithTag("lesson_return").performClick()
        compose.runOnIdle {
            assertEquals(4, events.size)
            assertTrue(events[2].startsWith("1.15 ") && events[2] != events.first())
            assertEquals("stop", events.last())
        }
        click("narration_control")
        click("verified_math_start")
        compose.runOnIdle {
            assertEquals(listOf(events.first(), "stop", events[2], "stop", events.first(), "stop"), events)
        }
        for (option in listOf(1, 2)) {
            click("verified_choice_$option")
            click("verified_math_check")
            click("verified_math_next")
        }
        compose.onNodeWithTag("verified_open_answer").performScrollTo().performTextInput("Revisaría mis gastos.")
        click("verified_math_check")
        click("verified_math_next")
        click("narration_control")
        val resultVoice = compose.runOnIdle { events.last() }
        click("kale_game_reason_control")
        compose.runOnIdle { assertEquals("stop", events[events.lastIndex - 1]) }
        compose.runOnIdle {
            assertTrue(events.last().startsWith("1.15 "))
            assertTrue(events.last().contains("Parejas de Mochi"))
        }
        click("narration_control")
        compose.runOnIdle { assertEquals(listOf("stop", resultVoice), events.takeLast(2)) }
        click("kale_practice_game")
        compose.onNodeWithTag("memory_tile_0").assertExists()
        compose.runOnIdle { assertEquals("stop", events.last()) }
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        compose.onNodeWithTag("kale_game_reason_speed").assertTextContains("1,15×")
        compose.runOnIdle { delayVoice = true }
        click("narration_control")
        click("kale_game_reason_control")
        click("kale_practice_game")
        compose.onNodeWithTag("memory_tile_0").assertExists()
        compose.runOnIdle {
            assertEquals(2, callbacks.size)
            callbacks.reversed().forEach { it(0) }
            assertEquals(listOf("cancel", "cancel"), events.takeLast(2))
        }
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        click("kale_game_reason_read")
        compose.onNodeWithTag("kale_game_reason_script").assertTextContains("Jugar es opcional", substring = true)
    }

    @Test fun narratedExampleKeepsTheRecommendedMethodAndOffersVisibleText() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("voice-example", PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    null, {}, course = PracticeCourse.BUDGET,
                    preferredMedia = com.example.domain.pedagogy.KaleMediaMode.NARRATED_EXAMPLE)
            }
        }
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Aprendizaje por dominio")
        compose.onNodeWithText("Escuchar ejemplo y regla", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_leading_example").performScrollTo()
            .assertTextContains(PracticeCourse.BUDGET.exampleExplanation)
        compose.onNodeWithText("Escuchar explicación", substring = true).assertDoesNotExist()
        compose.onNodeWithTag("narration_speed").performScrollTo().performClick()
        compose.onNodeWithTag("kale_review_budget").performScrollTo().performClick()
        val voice = compose.onNodeWithTag("narration_control").getUnclippedBoundsInRoot().top
        val example = compose.onNodeWithText("Un ejemplo cercano").getUnclippedBoundsInRoot().top
        val concept = compose.onNodeWithText("El concepto").getUnclippedBoundsInRoot().top
        assertTrue(voice < example && example < concept)
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
        compose.onNodeWithTag("narration_speed").performScrollTo().performClick()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithTag("narration_speed").assertTextContains("0,8×")
    }

    @Test fun preferredExampleIsVisibleBeforePracticeAndCanBeOverridden() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("example-profile", PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    null, {}, course = PracticeCourse.BUDGET,
                    preferredMedia = com.example.domain.pedagogy.KaleMediaMode.EXAMPLE)
            }
        }
        compose.onNodeWithTag("kale_leading_example").performScrollTo()
            .assertTextContains(PracticeCourse.BUDGET.exampleExplanation)
        compose.onNodeWithTag("kale_method_picker").performScrollTo().performClick()
        compose.onNodeWithText("Lectura y escritura").performScrollTo().performClick()
        compose.onNodeWithTag("kale_leading_example").assertDoesNotExist()
        compose.onNodeWithTag("kale_review_budget").performScrollTo().performClick()
        val concept = compose.onNodeWithText("El concepto").getUnclippedBoundsInRoot().top
        val example = compose.onNodeWithText("Un ejemplo cercano").getUnclippedBoundsInRoot().top
        val voice = compose.onNodeWithTag("narration_control").getUnclippedBoundsInRoot().top
        assertTrue(concept < example && example < voice)
    }

    @Test fun budgetOpensMonthlyReviewAndReturnsWithoutRecordingAnAttempt() {
        checkLifeSkillsReview(PracticeCourse.BUDGET, "Presupuesto mensual")
    }

    @Test fun savingsReviewReturnsWithoutRecordingAnAttempt() {
        checkLifeSkillsReview(PracticeCourse.SAVINGS, "Plan de ahorro")
    }

    @Test fun digitalSafetyReviewReturnsWithoutRecordingAnAttempt() {
        checkLifeSkillsReview(PracticeCourse.DIGITAL_SAFETY, "Protección de cuentas")
    }

    @Test fun citizenshipReviewReturnsWithoutRecordingAnAttempt() {
        checkLifeSkillsReview(PracticeCourse.CITIZENSHIP, "Derechos y deberes")
    }

    @Test fun first_aidReviewReturnsWithoutRecordingAnAttempt() {
        checkLifeSkillsReview(PracticeCourse.FIRST_AID, "Respuesta segura a emergencias")
    }

    @Test fun problem_solvingReviewReturnsWithoutRecordingAnAttempt() {
        checkLifeSkillsReview(PracticeCourse.PROBLEM_SOLVING, "Solución de problemas")
    }

    private fun checkLifeSkillsReview(course: PracticeCourse, title: String) {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("${course.id}-review", PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    null, { error("Unexpected exit") }, course = course,
                    onRecordEvidence = { _, _, _, _, _ -> error("Unexpected grade") })
            }
        }
        compose.onNodeWithTag("kale_review_${course.id}").performScrollTo().performClick()
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithTag("verified_math_start").performScrollTo().assertIsDisplayed()
    }

    @Test fun waterOpensEcosystemReviewAndReturnsWithoutRecordingAnAttempt() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("water-review", PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    null, { error("Unexpected exit") }, course = PracticeCourse.WATER,
                    onRecordEvidence = { _, _, _, _, _ -> error("Unexpected grade") })
            }
        }
        compose.onNodeWithTag("kale_review_ecosystem").performScrollTo().performClick()
        compose.onNodeWithText("Energía en un ecosistema").assertIsDisplayed()
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithTag("lesson_passage").performScrollTo()
            .assertTextContains("Una oruga", substring = true)
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithTag("verified_math_start").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("mochi_evaluator").assertDoesNotExist()
    }

    @Test fun pendingSummarySurvivesReturnAndClearsOnlyAfterMastery() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("reading-review", PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    null, { error("Unexpected exit") }, course = PracticeCourse.READING,
                    onRecordEvidence = { _, _, _, _, _ -> error("Unexpected grade") })
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun next() = compose.onNodeWithTag("offline_next").performClick()
        fun answer(choice: Int) {
            click("offline_option_$choice")
            next()
            next()
        }
        click("kale_review_main-idea")
        next()
        answer(1)
        answer(1)
        answer(0)
        next()
        restoration.emulateSavedInstanceStateRestore()
        click("kale_review_main-idea")
        compose.onNodeWithText("1 de 3 respuestas correctas").assertExists()
        click("lesson_teacher_review")
        answer(0)
        answer(1)
        compose.onNodeWithTag("lesson_return").performClick()
        click("kale_review_main-idea")
        compose.onNodeWithTag("lesson_evaluator_recommendation").assertTextContains("reto 3", substring = true)
        click("lesson_retry_missed")
        compose.onNodeWithText("Reto original 3").assertExists()
        answer(2)
        compose.onNodeWithTag("lesson_discard_review").assertDoesNotExist()
        next()
        click("kale_review_main-idea")
        compose.onNodeWithText("Comenzar práctica").assertExists()
    }

    @Test fun readingReviewResumesWithoutStartingTheScoredPractice() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("reading-review", PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    null, { error("Unexpected exit") }, course = PracticeCourse.READING,
                    onRecordEvidence = { _, _, _, _, _ -> error("Unexpected grade") })
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.onNodeWithTag("kale_review_fractions").assertDoesNotExist()
        click("kale_review_main-idea")
        compose.onNodeWithText("La idea principal").assertIsDisplayed()
        compose.onNodeWithTag("offline_next").performClick()
        click("lesson_toggle_concept")
        compose.onNodeWithTag("lesson_concept").assertExists()
        compose.onNodeWithTag("lesson_retry_hint").assertDoesNotExist()
        compose.onNodeWithTag("lesson_passage").performScrollTo()
            .assertTextContains("clasificaron materiales", substring = true)
        click("offline_option_0")
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithTag("verified_math_start").performScrollTo().assertIsDisplayed()
        click("kale_review_main-idea")
        compose.onNodeWithText("¡Bien hecho!").assertIsDisplayed()
    }

    @Test fun activeRecallStartsWithOpenMaicQuestionBeforeShowingTheBudgetExample() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("budget-recall", PedagogicalStrategy.RECUPERACION_ACTIVA,
                    null, {}, course = PracticeCourse.BUDGET)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("kale_review_budget")
        compose.onNodeWithTag("lesson_recall").assertTextContains("cuota mensual", substring = true)
        click("lesson_toggle_hint")
        compose.onNodeWithTag("lesson_return").assertIsDisplayed().performClick()
        click("kale_reveal_example")
        click("kale_review_budget")
        compose.onNodeWithTag("lesson_recall").assertDoesNotExist()
        compose.onNodeWithTag("lesson_return").assertIsDisplayed().performClick()
        click("kale_hide_example")
        click("kale_review_budget")
        compose.onNodeWithTag("lesson_hint").assertExists()
    }

    @Test fun scheduledRecallKeepsTheDueDateUntilPracticeIsCompleted() {
        val owner = "scheduled-fractions"
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("kiani_math_review", Context.MODE_PRIVATE)
        val scope = PracticeCourse.PERCENTAGE.progressScope(owner)
        prefs.edit().putLong("$scope:due", 1L).putInt("$scope:completed", 2)
            .putString(KalePracticeEvaluator.suggestionKey(PracticeCourse.PERCENTAGE, owner), KaleMethod.DOMINIO.key)
            .apply()
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice(owner, PedagogicalStrategy.REPETICION_ESPACIADA, null, {})
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.onNodeWithTag("kale_reveal_example").assertExists()
        click("kale_review_fractions")
        compose.onNodeWithTag("lesson_recall").assertTextContains("fracciones", substring = true)
        click("lesson_toggle_hint")
        compose.onNodeWithTag("lesson_return").performClick()
        click("kale_review_fractions")
        compose.onNodeWithTag("lesson_hint").assertExists()
        compose.onNodeWithTag("lesson_return").performClick()
        fun assertRecallOnly() {
            compose.onNodeWithTag("narration_control").assertTextContains("Escuchar recomendación", substring = true)
            compose.onNodeWithText(PracticeCourse.PERCENTAGE.rule).assertDoesNotExist()
            compose.onNodeWithText(PracticeCourse.PERCENTAGE.exampleExplanation).assertDoesNotExist()
        }
        assertRecallOnly()
        click("kale_reveal_example")
        compose.onNodeWithTag("narration_control").assertTextContains("recomendación y explicación", substring = true)
        compose.onNodeWithText(PracticeCourse.PERCENTAGE.rule).assertExists()
        compose.onNodeWithText(PracticeCourse.PERCENTAGE.exampleExplanation).assertExists()
        click("kale_hide_example")
        assertRecallOnly()
        click("verified_math_start")
        compose.onNodeWithTag("verified_math_answer").assertExists()
        assertEquals(1L, prefs.getLong("$scope:due", 0L))
        assertEquals(2, prefs.getInt("$scope:completed", 0))
    }

    @Test fun changingPaceShowsOnlyTheBestForThatLength() {
        val id = "pace-best-ui"
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("kiani_math_review", Context.MODE_PRIVATE)
        prefs.edit().putInt("$id:completed", 3).putInt("$id:best", 2)
            .putInt("$id:best:2", 2).putInt("$id:best:3", 1).apply()
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice(id, PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {})
            }
        }
        compose.onNodeWithText("Mejor resultado en este ritmo: 1 de 3").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_pace_picker").performScrollTo().performClick()
        compose.onNodeWithText("Breve").performClick()
        compose.onNodeWithText("Mejor resultado en este ritmo: 2 de 2").performScrollTo().assertIsDisplayed()
    }

    @Test fun weeklyReviewReturnsToTomorrowAfterAnError() {
        val owner = "weekly-percent"
        val course = PracticeCourse.PERCENTAGE
        val due = PracticeSchedule.dueKey(course, owner)
        val level = "${course.progressScope(owner)}:level"
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val day = mutableStateOf(20000L)
        prefs.edit().putLong(due, day.value).putInt(level, 1).apply()
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                androidx.compose.runtime.key(day.value) {
                    VerifiedMathPractice(owner, PedagogicalStrategy.CARGA_COGNITIVA, null, {}, course,
                        readDay = { day.value })
                }
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun complete(first: String, second: String) {
            click("verified_math_start")
            for (response in listOf(first, second)) {
                compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput(response)
                click("verified_math_check")
                click("verified_math_next")
            }
        }
        complete("12", "102")
        compose.onNodeWithTag("kale_review_completed").assertExists()
        compose.onNodeWithTag("kale_review_tomorrow").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(20007L, prefs.getLong(due, 0L))
            assertEquals(2, prefs.getInt(level, -1))
            day.value = 20007L
        }
        complete("0", "10")
        compose.onNodeWithTag("kale_review_completed").assertDoesNotExist()
        compose.onNodeWithTag("kale_review_tomorrow").assertTextContains("Porcentajes", substring = true)
        compose.runOnIdle {
            assertEquals(20008L, prefs.getLong(due, 0L))
            assertEquals(0, prefs.getInt(level, -1))
        }
    }

    @Test fun restoringAnOrdinaryPracticeAfterMidnightPreservesThePendingReview() {
        val owner = "budget-midnight"
        val course = PracticeCourse.BUDGET
        val scope = course.progressScope(owner)
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        var day = 20000L
        prefs.edit().putLong("$scope:due", 20001L).putInt("$scope:level", 1).apply()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice(owner, PedagogicalStrategy.CARGA_COGNITIVA, null, {}, course,
                    readDay = { day })
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun answer(choice: Int) {
            click("verified_choice_$choice")
            click("verified_math_check")
            click("verified_math_next")
        }
        click("verified_math_start")
        answer(1)
        compose.runOnIdle { day++ }
        restoration.emulateSavedInstanceStateRestore()
        answer(2)
        compose.onNodeWithTag("kale_traditional_result").assertTextContains("2 de 2", substring = true)
        compose.onNodeWithTag("kale_review_date").assertTextContains("Tu repaso está disponible.")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("mochi_evaluator").assertExists()
        assertEquals(20001L, prefs.getLong("$scope:due", 0L))
        assertEquals(1, prefs.getInt("$scope:level", 0))
        assertEquals(1, prefs.getInt("$scope:completed", 0))
    }

    @Test fun budgetCaseDoesNotChangeTheCompletedScore() {
        val attempts = mutableListOf<String>()
        val active = mutableStateOf(PracticeCourse.BUDGET)
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("budget-case", PedagogicalStrategy.CARGA_COGNITIVA, null, {}, active.value,
                    onRelatedPractice = { active.value = it },
                    onRecordEvidence = { course, _, score, total, id ->
                        assertEquals(PracticeCourse.BUDGET, course)
                        assertEquals(2, score)
                        assertEquals(2, total)
                        attempts.add(id)
                        if (attempts.size == 1) Result.failure(IllegalStateException("storage"))
                        else Result.success(Unit)
                    })
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("verified_math_start")
        for (choice in listOf(1, 2)) {
            click("verified_choice_$choice")
            click("verified_math_check")
            click("verified_math_next")
        }
        compose.onNodeWithTag("kale_case_solution").assertDoesNotExist()
        compose.onNodeWithTag("narration_control").assertTextContains("Escuchar resultado y caso", substring = true)
        click("kale_case_toggle")
        compose.onNodeWithTag("narration_control").assertTextContains("Escuchar caso y solución", substring = true)
        compose.onNodeWithTag("kale_case_solution").assertTextContains("Faltan 20", substring = true)
        click("kale_case_toggle")
        compose.onNodeWithTag("narration_control").assertTextContains("Escuchar resultado y caso", substring = true)
        compose.onNodeWithTag("kale_case_solution").assertDoesNotExist()
        compose.onNodeWithTag("kale_traditional_result").assertTextContains("2 de 2", substring = true)
        compose.onNodeWithTag("kale_related_practice").assertIsNotEnabled()
        click("kale_evidence_retry")
        compose.onNodeWithTag("kale_evidence_saved").assertExists()
        compose.onNodeWithTag("kale_related_practice").assertIsEnabled()
        compose.runOnIdle {
            assertEquals(2, attempts.size)
            assertTrue(attempts.first().isNotBlank())
            assertEquals(attempts.first(), attempts.last())
        }
        click("kale_related_practice")
        compose.runOnIdle { assertEquals(PracticeCourse.SAVINGS, active.value) }
        compose.onNodeWithTag("mochi_evaluator").assertDoesNotExist()
        compose.onNodeWithTag("verified_math_start").performScrollTo().assertIsDisplayed()
    }

    @Test fun newResultUpdatesMochiAdviceOnlyForTheCompletedCourse() {
        val active = mutableStateOf<PracticeCourse?>(PracticeCourse.PERCENTAGE)
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                active.value?.let { course ->
                    VerifiedMathPractice("course-advice", PedagogicalStrategy.CARGA_COGNITIVA,
                        null, { active.value = null }, course = course)
                }
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun finish(first: String, second: String) {
            click("verified_math_start")
            for (answer in listOf(first, second)) {
                compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput(answer)
                click("verified_math_check")
                click("verified_math_next")
            }
            compose.onNodeWithText("Terminar").performScrollTo().performClick()
            compose.onNodeWithTag("mochi_evaluator").assertDoesNotExist()
        }
        finish("15", "102")
        compose.runOnIdle { active.value = PracticeCourse.BUDGET }
        compose.onNodeWithTag("kale_next_method").assertDoesNotExist()
        click("verified_math_exit")
        compose.runOnIdle { active.value = PracticeCourse.PERCENTAGE }
        compose.onNodeWithTag("kale_next_method_reason").assertTextContains("Acertaste todos", substring = true)
        compose.onNodeWithTag("narration_control").assertTextContains("Escuchar recomendación", substring = true)
        finish("999", "999")
        compose.runOnIdle { active.value = PracticeCourse.PERCENTAGE }
        compose.onNodeWithTag("kale_next_method_reason").assertTextContains("Afianza la base", substring = true)
        click("kale_next_method")
        compose.onNodeWithTag("kale_method_picker").assertTextContains("Aprendizaje por dominio")
    }

    @Test fun returningLearnerCanRestoreCompletedMethodWithoutOverridingNewSuggestion() {
        val owner = mutableStateOf<String?>("returning-learner")
        val strategy = mutableStateOf(PedagogicalStrategy.CARGA_COGNITIVA)
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                owner.value?.let { id ->
                    VerifiedMathPractice(id, strategy.value, null, { owner.value = null })
                }
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("verified_math_start")
        for (answer in listOf("15", "102")) {
            compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput(answer)
            click("verified_math_check")
            click("verified_math_next")
        }
        compose.onNodeWithText("Terminar").performScrollTo().performClick()
        compose.onNodeWithTag("mochi_evaluator").assertDoesNotExist()
        compose.runOnIdle {
            strategy.value = PedagogicalStrategy.APRENDIZAJE_DOMINIO
            owner.value = "another-learner"
        }
        compose.onNodeWithTag("kale_previous_method").assertDoesNotExist()
        compose.onNodeWithTag("kale_next_method").assertDoesNotExist()
        click("verified_math_exit")
        compose.onNodeWithTag("kale_method_picker").assertDoesNotExist()
        compose.runOnIdle { owner.value = "returning-learner" }
        compose.onNodeWithTag("kale_method_picker").assertTextContains("Aprendizaje por dominio")
        click("kale_next_method")
        compose.onNodeWithTag("kale_method_picker").assertTextContains("Repetición espaciada")
        compose.onNodeWithTag("kale_next_method").assertDoesNotExist()
        click("kale_previous_method")
        compose.onNodeWithTag("kale_method_picker").assertTextContains("Microaprendizaje")
        compose.onNodeWithTag("kale_previous_method").assertDoesNotExist()
    }

    @Test fun shortPracticeEndsAfterTwoChallengesWithoutPauseOrOpenResponse() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("brief-finish", PedagogicalStrategy.CARGA_COGNITIVA, null, {},
                    practiceGame = MochiArcade.Game.PATTERN)
            }
        }
        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        for (answer in listOf("15", "102")) {
            compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput(answer)
            compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
            compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        }
        compose.onNodeWithText(KaleTeacherCue.FINISHED.message).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_teacher_pause").assertDoesNotExist()
        compose.onNodeWithTag("verified_open_answer").assertDoesNotExist()
        compose.onNodeWithTag("mochi_evaluator").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_practice_game").performScrollTo().performClick()
        compose.onNodeWithText("Laboratorio de patrones").assertIsDisplayed()
        compose.onNodeWithTag("arcade_choice_2").performScrollTo().performClick()
        compose.onNodeWithTag("arcade_check").performScrollTo().performClick()
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        compose.onNodeWithTag("kale_practice_game").assertTextContains("Reanudar", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("Cada número es el doble del anterior.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("arcade_check").performScrollTo().performClick()
        compose.onNodeWithText("Reto 2 de 3").assertExists()
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        compose.onNodeWithTag("kale_traditional_result").assertTextContains("2 de 2", substring = true)
    }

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
        compose.onNodeWithText(KaleTeacherCue.THINK.message).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(KaleTeacherCue.FINISHED.message).assertDoesNotExist()
        compose.onNodeWithTag("kale_teacher_pause").performScrollTo().performClick()
        compose.onNodeWithTag("kale_teacher_resume").performScrollTo().performClick()
        compose.onNodeWithTag("verified_open_answer").performScrollTo()
            .performTextInput("El 25 por ciento de 80 es 20 y al restarlo quedan 60.")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithText(KaleTeacherCue.FINISHED.message).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_teacher_pause").assertDoesNotExist()
        compose.onNodeWithText("Resultado tradicional: 67% (2 de 3) · En progreso")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("mochi_evaluator").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Escuchar resultado y próximo paso", substring = true)
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_next_class").performScrollTo().assertIsDisplayed()
    }

    @Test fun scienceChoicesSaveProgressOnlyInTheCurrentProfileAndCourse() {
        val uid = "science-ui-test"
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("kiani_math_review", Context.MODE_PRIVATE)
        val scope = PracticeCourse.WATER.progressScope(uid)
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice(uid, PedagogicalStrategy.CONSTRUCTIVISMO, null, {}, PracticeCourse.WATER)
            }
        }
        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.onNodeWithTag("verified_choice_0").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithText("Respuesta correcta").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("verified_choice_2").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("verified_open_answer").performScrollTo()
            .performTextInput("El vapor se enfría en la superficie fría, se condensa y forma agua en gotas.")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithText("Resultado tradicional: 100% (3 de 3) · Dominio comprobado")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_adaptive_evaluation").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_next_class").performScrollTo().assertIsDisplayed()
        assertEquals(1, prefs.getInt("$scope:completed", 0))
        assertEquals(3, prefs.getInt("$scope:best", 0))
        assertEquals(3, prefs.getInt("$scope:best:3", -1))
        assertEquals(0, prefs.getInt("${PracticeCourse.READING.progressScope(uid)}:completed", 0))
        assertEquals(0, prefs.getInt("${PracticeCourse.WATER.progressScope("different-user")}:completed", 0))
    }

    @Test fun entersNegativeSolutionsWithoutRelyingOnTheDecimalKeyboard() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("equation-ui-test", PedagogicalStrategy.CONSTRUCTIVISMO, null, {}, PracticeCourse.EQUATIONS)
            }
        }
        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("6")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("4")
        compose.onNodeWithText("Poner el signo menos").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithText("Respuesta correcta").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("verified_open_answer").performScrollTo()
            .performTextInput("Resto tres a ambos lados y mantengo la igualdad.")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithText("Resultado tradicional: 100% (3 de 3) · Dominio comprobado")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_adaptive_evaluation").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_next_class").performScrollTo().assertIsDisplayed()
    }
}
