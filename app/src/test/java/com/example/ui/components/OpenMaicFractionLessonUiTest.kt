package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import com.example.domain.pedagogy.KaleProfileAdvice
import com.example.domain.pedagogy.KaleMediaMode
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.theme.MentiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class OpenMaicFractionLessonUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun arepaKeepsTheSameHalfAcrossCutsAndRestoration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("fractions", onExit = {}, modifier = Modifier.fillMaxSize())
            }
        }
        compose.onNodeWithText("1/2").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Dividir en cuatro partes").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("2/4 = 1/2").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Leer fracción").performScrollTo().performClick()
        compose.onNodeWithTag("arepa_script").assertTextContains(
            "Dos de cuatro partes están marcadas. Dos cuartos equivalen a una mitad.")
        compose.onNodeWithText("Cerrar").performClick()
        compose.onNodeWithText("Volver a dos mitades").performScrollTo().performClick()
        compose.onNodeWithText("1/2").performScrollTo().assertIsDisplayed()
    }

    @Test fun manualOrderSurvivesRestorationAndCanBeReversed() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("fractions", onExit = {}, modifier = Modifier.fillMaxSize(),
                    preferredMedia = KaleMediaMode.TEXT)
            }
        }
        fun top(label: String) = compose.onNodeWithText(label).getUnclippedBoundsInRoot().top
        compose.onNodeWithTag("lesson_swap_order").performClick()
        restoration.emulateSavedInstanceStateRestore()
        assertTrue(top("Un ejemplo cercano") < top("El concepto"))
        compose.onNodeWithTag("lesson_swap_order").performClick()
        assertTrue(top("El concepto") < top("Un ejemplo cercano"))
    }

    @Test fun unavailableAdviceDoesNotReuseAnotherCoursesExamplePreference() {
        val course = mutableStateOf("percent")
        compose.setContent {
            val media = rememberLessonMedia(course.value) { id ->
                if (id == "percent") KaleProfileAdvice(null, KaleMediaMode.EXAMPLE)
                else error("Profile unavailable")
            }
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader(if (course.value == "percent") "fractions" else "equations",
                    onExit = {}, modifier = Modifier.fillMaxSize(), preferredMedia = media)
            }
        }
        fun top(label: String) = compose.onNodeWithText(label).getUnclippedBoundsInRoot().top
        assertTrue(top("Un ejemplo cercano") < top("El concepto"))
        compose.runOnIdle { course.value = "equations" }
        assertTrue(top("El concepto") < top("Un ejemplo cercano"))
    }

    @Test fun fractionsAreOptionalAndReturnToTheSamePracticeWithoutGrading() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("fraction-review", com.example.domain.pedagogy.PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    null, { error("Unexpected exit") }, onRecordEvidence = { _, _, _, _, _ -> error("Unexpected grade") })
            }
        }
        compose.onNodeWithTag("kale_review_fractions").performScrollTo().performClick()
        compose.onNodeWithText("Fracciones equivalentes").assertIsDisplayed()
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithTag("offline_option_1").performScrollTo().performClick()
        compose.onNodeWithTag("lesson_toggle_concept").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("lesson_concept").performScrollTo().assertIsDisplayed()
        val first = requireNotNull(OfflineLearningLibrary.open("fractions")).questions.first()
        compose.onNodeWithText(first.explanation).assertDoesNotExist()
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithTag("lesson_concept").assertDoesNotExist()
        compose.onNodeWithText("¡Bien hecho!").assertIsDisplayed()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithTag("verified_math_start").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("mochi_evaluator").assertDoesNotExist()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("kale_review_fractions").performScrollTo().performClick()
        compose.onNodeWithText("¡Bien hecho!").assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("¡Bien hecho!").assertIsDisplayed()
        compose.onNodeWithTag("offline_next").performClick()
        for (index in listOf(3, 2)) {
            compose.onNodeWithTag("offline_option_$index").performScrollTo().performClick()
            compose.onNodeWithTag("offline_next").performClick()
            compose.onNodeWithTag("offline_next").performClick()
        }
        compose.onNodeWithText("3 de 3 respuestas correctas").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithTag("kale_review_fractions").performScrollTo().performClick()
        compose.onNodeWithText("Comenzar práctica").assertIsDisplayed()
    }

    @Test fun savingsRetryKeepsOnlyTheRemainingHintAcrossRestoration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("savings", onExit = {}, modifier = Modifier.fillMaxSize())
            }
        }
        val questions = OpenMaicVerifiedSavings.lesson().questions
        fun answer(index: Int, correct: Boolean) {
            val q = questions[index]
            val choice = if (correct) q.correctIndex else (q.correctIndex + 1) % q.choices.size
            compose.onNodeWithTag("offline_option_$choice").performScrollTo().performClick()
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        fun retry() = compose.onNodeWithTag("lesson_retry_missed").performScrollTo().performClick()
        compose.onNodeWithTag("offline_next").performClick()
        answer(0, false)
        answer(1, true)
        answer(2, false)
        compose.onNodeWithText("Reto 1. ${questions[0].reviewHint} Reto 3. ${questions[2].reviewHint}")
            .performScrollTo().assertIsDisplayed()
        retry()
        compose.onNodeWithTag("lesson_toggle_concept").performScrollTo().performClick()
        compose.onNodeWithText(requireNotNull(questions[0].reviewHint)).performScrollTo().assertIsDisplayed()
        answer(0, true)
        compose.onNodeWithTag("lesson_retry_hint").assertDoesNotExist()
        answer(2, false)
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Reto 3. ${questions[2].reviewHint}").performScrollTo().assertIsDisplayed()
        retry()
        answer(2, true)
        compose.onNodeWithTag("lesson_review_advice").assertDoesNotExist()
        compose.onNodeWithTag("lesson_retry_missed").assertDoesNotExist()
    }

    @Test fun fractionAudioStopsOnEachViewChangeAndTranscriptMatchesTheNewView() {
        val scripts = mutableListOf<String>()
        var stops = 0
        val factory: (android.content.Context) -> NarrationPlayer = {
            object : NarrationPlayer {
                override val preparing = false
                override var playing = false
                override val message: String? = null
                override fun play(text: String, speed: Float) {
                    scripts.add(text)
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
                    OfflineLessonReader("fractions", onExit = {}, modifier = Modifier.fillMaxSize())
                }
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.onNodeWithTag("offline_next").performClick()
        for (option in listOf(1, 3, 1)) {
            click("offline_option_$option")
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        click("lesson_retry_missed")
        click("lesson_toggle_concept")
        val sheets = FractionComparison.SIXTHS
        for ((index, stacked) in listOf(false, true, false).withIndex()) {
            compose.runOnIdle { assertTrue(stops == index && scripts.size == index) }
            compose.onNodeWithText("Leer concepto y comparación").performScrollTo().performClick()
            compose.onNodeWithTag("narration_script").assertTextContains(sheets.description(stacked), substring = true)
            compose.onNodeWithText("Cerrar").performClick()
            click("narration_control")
            compose.runOnIdle { assertTrue(scripts.last().endsWith(sheets.description(stacked))) }
            if (index < 2) {
                compose.onNodeWithText(if (stacked) "Separar hojas" else "Superponer hojas")
                    .performScrollTo().performClick()
            }
        }
        click("lesson_toggle_concept")
        compose.runOnIdle { assertTrue(stops == 3 && scripts.size == 3) }
        compose.onNodeWithText("Leer concepto y comparación").assertDoesNotExist()
    }

    @Test fun fractionRetryChangesStrategyWhenTheOtherTermIsMissed() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("fractions", onExit = {}, modifier = Modifier.fillMaxSize())
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun answer(option: Int) {
            click("offline_option_$option")
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        compose.onNodeWithTag("offline_next").performClick()
        answer(1)
        answer(0)
        answer(2)
        compose.onNodeWithTag("lesson_review_advice").assertTextContains("solo el denominador", substring = true)
        click("lesson_retry_missed")
        restoration.emulateSavedInstanceStateRestore()
        click("lesson_toggle_concept")
        compose.onNodeWithTag("lesson_retry_hint").assertTextContains("dos tercios marcados", substring = true)
        compose.onNodeWithText("Hoja 1 · 2/3").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Hoja 2 · 6/9").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Superponer hojas").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText(FractionComparison.NINTHS.together)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        compose.onNodeWithText("Separar hojas").performScrollTo().performClick()
        compose.onNodeWithText(FractionComparison.NINTHS.separate).assertExists()
        answer(2)
        compose.onNodeWithTag("lesson_review_advice").assertTextContains("solo el numerador", substring = true)
        click("lesson_retry_missed")
        click("lesson_toggle_concept")
        compose.onNodeWithTag("lesson_retry_hint").assertTextContains("también el denominador", substring = true)
        answer(3)
        compose.onNodeWithTag("lesson_retry_missed").assertDoesNotExist()
        compose.onNodeWithTag("lesson_review_advice").assertDoesNotExist()
    }

    @Test fun teacherGuidesOnlyMissedFractionsAndAllowsIndependentRetry() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("teacher-fractions", com.example.domain.pedagogy.PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    null, { error("Unexpected exit") }, onRecordEvidence = { _, _, _, _, _ -> error("Unexpected grade") })
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun answer(option: Int) {
            click("offline_option_$option")
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        click("kale_review_fractions")
        compose.onNodeWithTag("offline_next").performClick()
        answer(1)
        answer(0)
        answer(1)
        click("lesson_teacher_review")
        compose.onNodeWithText("Reto original 2").assertExists()
        compose.onNodeWithTag("lesson_retry_hint").assertTextContains("solo el denominador", substring = true)
        compose.onNodeWithText(FractionComparison.NINTHS.separate).assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("lesson_teacher_step").assertExists()
        answer(3)
        compose.onNodeWithText("Reto original 3").assertExists()
        compose.onNodeWithText(FractionComparison.SIXTHS.separate).assertExists()
        answer(0)
        click("lesson_retry_missed")
        compose.onNodeWithTag("lesson_teacher_step").assertDoesNotExist()
        compose.onNodeWithTag("lesson_concept").assertDoesNotExist()
        answer(2)
        compose.onNodeWithTag("lesson_teacher_review").assertDoesNotExist()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithTag("verified_math_start").assertExists()
        compose.onNodeWithTag("mochi_evaluator").assertDoesNotExist()
    }

    @Test fun restoredTranscriptTracksLatestSavingsErrorAndClearsAfterCorrection() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("savings", onExit = {}, modifier = Modifier.fillMaxSize())
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun answer(choice: Int) {
            click("offline_option_$choice")
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        fun transcript(expected: String, obsolete: String) {
            compose.onNodeWithText("Leer resultado y progreso").performScrollTo().performClick()
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithTag("narration_script").assertTextContains(expected, substring = true)
            compose.onNodeWithText(obsolete, substring = true).assertDoesNotExist()
            compose.onNodeWithText("Cerrar").performClick()
        }
        compose.onNodeWithTag("offline_next").performClick()
        answer(1)
        answer(1)
        answer(0)
        transcript("reto 1 con Mochi Profesor. Observa el ahorro inicial", "reto 3 con Mochi Profesor")
        click("lesson_teacher_review")
        answer(0)
        answer(1)
        transcript("reto 3 con Mochi Profesor. Prueba con 20 por semana para respetar", "Observa el ahorro inicial")
        click("lesson_teacher_review")
        compose.onNodeWithTag("lesson_teacher_step").assertTextContains("para respetar el nuevo límite", substring = true)
        answer(2)
        compose.onNodeWithTag("lesson_evaluator_recommendation").assertDoesNotExist()
        transcript("3 de 3", "Empieza por el reto")
    }

    @Test fun summaryRestoresOnlyMissedChallenges() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("fractions", onExit = {}, modifier = Modifier.fillMaxSize())
            }
        }
        compose.onNodeWithTag("offline_next").performClick()
        for (answer in listOf(0, 3, 0)) {
            compose.onNodeWithTag("offline_option_$answer").performScrollTo().performClick()
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("1 de 3 respuestas correctas").performScrollTo().assertIsDisplayed()
        val questions = OpenMaicVerifiedFractions.lesson().questions
        compose.onNodeWithText(questions[0].explanation).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(questions[1].explanation).assertDoesNotExist()
        compose.onNodeWithText(questions[2].explanation).performScrollTo().assertIsDisplayed()
        compose.onNode(hasTestTag("narration_speed") and hasAnyAncestor(hasTestTag("lesson_result_audio")))
            .performScrollTo().performClick()
        compose.onNodeWithTag("lesson_retry_missed").performScrollTo().performClick()
        for (index in listOf(0, 2)) {
            if (index == 2) restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithTag("lesson_result_audio").assertDoesNotExist()
            compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
            val question = questions[index]
            compose.onNodeWithText(question.prompt).performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("offline_option_${question.correctIndex}").performScrollTo().performClick()
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        compose.onNodeWithText("2 de 2 respuestas correctas").performScrollTo().assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Retos resueltos desde el inicio: 3 de 3. Retos corregidos en los repasos: 1, 3.")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("lesson_result_audio").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("lesson_retry_missed").assertDoesNotExist()
    }

    @Test fun incorrectAnswerBringsSpokenFeedbackIntoViewAndNextQuestionStartsAtTop() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("fractions", onExit = {}, modifier = Modifier.fillMaxSize())
            }
        }
        val questions = OpenMaicVerifiedFractions.lesson().questions
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithTag("offline_option_3").performScrollTo().performClick()
        compose.onNodeWithText(questions.first().explanation).assertDoesNotExist()
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithText("Revisemos el concepto").assertIsDisplayed()
        compose.onNodeWithText("Escuchar explicación", substring = true).assertIsDisplayed()
        compose.onNodeWithText(questions.first().explanation).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("offline_option_3").performScrollTo()
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithText(questions[1].prompt).assertIsDisplayed()
        compose.onNodeWithText("Escuchar explicación", substring = true).assertDoesNotExist()
    }

    @Test fun validatedGeneratedContentUsesExistingReaderAndNativeCorrectAnswers() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                Box(Modifier.fillMaxSize()) {
                    OfflineLessonReader(id = "fractions", onExit = {}, modifier = Modifier.fillMaxSize())
                }
            }
        }
        compose.onNodeWithText("Fracciones equivalentes").assertIsDisplayed()
        compose.onNodeWithTag("offline_next").performClick()
        for (correctIndex in listOf(1, 3, 2)) {
            compose.onNodeWithTag("offline_option_$correctIndex").performScrollTo().performClick()
            compose.onNodeWithTag("offline_next").performClick()
            compose.onNodeWithTag("offline_next").performClick()
        }
        compose.onNodeWithText("3 de 3 respuestas correctas").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Puedes repetir esta práctica las veces que quieras. No modifica tus notas ni tus Koins.")
            .performScrollTo().assertIsDisplayed()
    }
}
