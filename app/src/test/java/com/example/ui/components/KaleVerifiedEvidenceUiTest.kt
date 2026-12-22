package com.example.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTextInput
import com.example.data.preferences.AccessibilitySettings
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.ui.theme.MentiTheme
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class KaleVerifiedEvidenceUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun acceptedMasteryRetrySurvivesAnUpdatedProfileRecommendation() {
        var recommendation by mutableStateOf(PedagogicalStrategy.APRENDIZAJE_DOMINIO)
        var writes = 0
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice(
                    profileId = "mastery-retry",
                    recommendedStrategy = recommendation,
                    pet = null,
                    onExit = {},
                    onRecordEvidence = { _, method, correct, total, _ ->
                        writes++
                        assertEquals(KaleMethod.DOMINIO, method)
                        assertEquals(2, correct)
                        assertEquals(3, total)
                        recommendation = PedagogicalStrategy.RECUPERACION_ACTIVA
                        Result.success(Unit)
                    }
                )
            }
        }
        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        fun submit(tag: String, answer: String) {
            compose.onNodeWithTag(tag).performScrollTo().performTextInput(answer)
            compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
            compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        }
        submit("verified_math_answer", "15")
        submit("verified_math_answer", "102")
        submit("verified_open_answer", "Solo conozco el precio inicial.")
        compose.onNodeWithTag("kale_evidence_saved").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_next_class").performScrollTo().assertTextContains("aprendizaje por dominio", substring = true)
        compose.onNodeWithTag("kale_toggle_corrections").performScrollTo().performClick()
        compose.onNodeWithTag("narration_control").assertTextContains("Escuchar correcciones", substring = true)
        compose.onNodeWithTag("narration_speed").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
        compose.onNodeWithTag("narration_control").assertTextContains("Escuchar correcciones", substring = true)
        compose.onNodeWithTag("kale_correction_1").assertDoesNotExist()
        compose.onNodeWithTag("kale_correction_2").assertDoesNotExist()
        compose.onNodeWithTag("kale_correction_3").performScrollTo().assertTextContains("Reto 3", substring = true)
        compose.onNodeWithTag("kale_toggle_corrections").performScrollTo().performClick()
        compose.onNodeWithTag("kale_correction_3").assertDoesNotExist()
        compose.onNodeWithTag("narration_control").assertTextContains("Escuchar resultado y próximo paso", substring = true)
        compose.runOnIdle { assertEquals(1, writes) }
        compose.onNodeWithTag("kale_adaptive_retry").performScrollTo().performClick()
        compose.onNodeWithTag("kale_method_picker").performScrollTo().assertTextContains("Aprendizaje por dominio")
    }

    @Test fun completedPracticeStoresOneEvidenceAndShowsSavedState() {
        val calls = AtomicInteger()
        var firstAttempt = ""
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice(
                    profileId = "verified-evidence-ui",
                    recommendedStrategy = PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    pet = null,
                    onExit = {},
                    onRecordEvidence = { _, _, correct, total, attemptId ->
                        assertEquals(3, correct)
                        assertEquals(3, total)
                        UUID.fromString(attemptId)
                        if (firstAttempt.isBlank()) firstAttempt = attemptId
                        assertEquals(firstAttempt, attemptId)
                        calls.incrementAndGet()
                        Result.success(Unit)
                    }
                )
            }
        }

        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("15")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("102")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("verified_open_answer").performScrollTo()
            .performTextInput("test@example.org")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_check").assertIsNotEnabled()
        compose.onNodeWithTag("verified_math_next").assertDoesNotExist()
        assertEquals(0, calls.get())
        val longDraft = "El 25% de 80 es 20 y quedan 60.".padEnd(240, '.') + "Final"
        compose.onNodeWithTag("verified_open_answer").performScrollTo()
            .performTextInput(longDraft)
        compose.onNodeWithTag("verified_open_answer").assertTextContains("Final", substring = true)
        compose.onNodeWithTag("verified_math_check").assertIsNotEnabled()
        assertEquals(0, calls.get())
        compose.onNodeWithTag("verified_open_answer").performScrollTo()
            .performTextReplacement("El 25 por ciento de 80 es 20 y al restarlo quedan 60.")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()

        compose.waitUntil(5_000) { calls.get() == 1 }
        compose.onNodeWithTag("kale_evidence_saved").performScrollTo().assertIsDisplayed()
        assertTrue(firstAttempt.isNotBlank())
    }

    @Test fun recommendationArrivingMidAttemptIsDeferredAndEvidenceKeepsUsedMethod() {
        val calls = AtomicInteger()
        var recommendation by mutableStateOf(PedagogicalStrategy.RECUPERACION_ACTIVA)
        var recordedMethod: KaleMethod? = null
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice(
                    profileId = "verified-evidence-frozen-method",
                    recommendedStrategy = recommendation,
                    pet = null,
                    onExit = {},
                    onRecordEvidence = { _, method, correct, total, _ ->
                        recordedMethod = method
                        assertEquals(1, correct)
                        assertEquals(3, total)
                        calls.incrementAndGet()
                        Result.success(Unit)
                    }
                )
            }
        }

        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.runOnIdle { recommendation = PedagogicalStrategy.APRENDIZAJE_DOMINIO }

        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("14")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("9")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("verified_open_answer").performScrollTo()
            .performTextInput("El 25 por ciento de 80 es 20 y al restarlo quedan 60.")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()

        compose.waitUntil(5_000) { calls.get() == 1 }
        compose.runOnIdle {
            assertEquals(KaleMethod.RECUPERACION, recordedMethod)
        }

        compose.onNodeWithTag("kale_adaptive_retry").performScrollTo().performClick()
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Aprendizaje por dominio")
        assertEquals(1, calls.get())
    }


    @Test fun failedSaveRetryKeepsAttemptIdAndMethodUntilEvidenceIsStored() {
        val calls = AtomicInteger()
        val attempts = mutableListOf<String>()
        val methods = mutableListOf<KaleMethod>()
        var recommendation by mutableStateOf(PedagogicalStrategy.RECUPERACION_ACTIVA)
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice(
                    profileId = "verified-evidence-save-retry",
                    recommendedStrategy = recommendation,
                    pet = null,
                    onExit = {},
                    onRecordEvidence = { _, method, correct, total, attemptId ->
                        methods += method
                        attempts += attemptId
                        assertEquals(1, correct)
                        assertEquals(3, total)
                        UUID.fromString(attemptId)
                        if (calls.incrementAndGet() == 1) {
                            Result.failure(PracticeStorageFull(android.database.sqlite.SQLiteFullException()))
                        } else {
                            Result.success(Unit)
                        }
                    }
                )
            }
        }

        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.runOnIdle { recommendation = PedagogicalStrategy.APRENDIZAJE_DOMINIO }

        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("14")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("9")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("verified_open_answer").performScrollTo()
            .performTextInput("El 25 por ciento de 80 es 20 y al restarlo quedan 60.")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()

        compose.waitUntil(5_000) { calls.get() == 1 }
        compose.onNodeWithTag("kale_evidence_storage").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("kale_evidence_connection").assertDoesNotExist()
        compose.onNodeWithTag("kale_evidence_retry").performScrollTo().assertIsDisplayed().performClick()
        compose.waitUntil(5_000) { calls.get() >= 2 }
        compose.onNodeWithTag("kale_evidence_saved").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(listOf(KaleMethod.RECUPERACION, KaleMethod.RECUPERACION), methods)
            assertEquals(1, attempts.distinct().size)
        }

        compose.onNodeWithTag("kale_adaptive_retry").performScrollTo().performClick()
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Aprendizaje por dominio")
        assertEquals(2, calls.get())
    }


    @Test fun processRecreationRetriesSameEvidenceWithoutChangingMethod() = restoreEvidence(false)

    @Test fun recreationDuringWriteReusesAttemptAndDoesNotReplaySavedEvidence() = restoreEvidence(true)

    @Test fun systemBackRequiresExplicitExitAfterFailure() = restoreEvidence(false, exitEarly = true)

    private fun restoreEvidence(interrupted: Boolean, exitEarly: Boolean = false) {
        var exits = 0
        val calls = AtomicInteger()
        val attempts = mutableListOf<String>()
        val methods = mutableListOf<KaleMethod>()
        var recommendation by mutableStateOf(PedagogicalStrategy.RECUPERACION_ACTIVA)
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice(
                    profileId = "verified-evidence-process-restore-$interrupted-$exitEarly",
                    recommendedStrategy = recommendation,
                    pet = null,
                    onExit = { exits++ },
                    onRecordEvidence = { _, method, correct, total, attemptId ->
                        methods += method
                        attempts += attemptId
                        assertEquals(1, correct)
                        assertEquals(3, total)
                        UUID.fromString(attemptId)
                        if (calls.incrementAndGet() == 1) {
                            if (interrupted) kotlinx.coroutines.awaitCancellation()
                            Result.failure(IllegalStateException("offline"))
                        } else {
                            Result.success(Unit)
                        }
                    }
                )
            }
        }

        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.runOnIdle { recommendation = PedagogicalStrategy.APRENDIZAJE_DOMINIO }
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("14")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("9")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()
        compose.onNodeWithTag("verified_open_answer").performScrollTo()
            .performTextInput("El 25 por ciento de 80 es 20 y al restarlo quedan 60.")
        compose.onNodeWithTag("verified_math_check").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_next").performScrollTo().performClick()

        compose.waitUntil(5_000) { calls.get() == 1 }
        compose.onNodeWithTag("kale_adaptive_retry").performScrollTo().assertIsNotEnabled()
        if (exitEarly) {
            compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            compose.runOnIdle { assertEquals(0, exits) }
            compose.onNodeWithText("Salir de todos modos").assertIsDisplayed()
                .performSemanticsAction(SemanticsActions.OnClick)
            compose.runOnIdle { assertEquals(1, exits) }
            return
        }
        compose.onNodeWithTag("verified_math_exit").performScrollTo().performClick()
        compose.onNodeWithText("Seguir aquí").performClick()
        compose.onNodeWithText("Terminar").performScrollTo().performClick()
        compose.onNodeWithText("Salir de todos modos").assertIsDisplayed()
        compose.onNodeWithText("Seguir aquí").performClick()
        if (!interrupted) compose.onNodeWithTag("kale_evidence_retry").performScrollTo().assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()

        compose.waitUntil(5_000) { calls.get() >= 2 }
        compose.onNodeWithTag("kale_evidence_saved").performScrollTo().assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("kale_evidence_saved").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(2, calls.get())
            assertEquals(1, attempts.distinct().size)
            assertEquals(listOf(KaleMethod.RECUPERACION, KaleMethod.RECUPERACION), methods)
        }
        compose.onNodeWithTag("kale_adaptive_retry").performScrollTo().performClick()
        compose.onNodeWithTag("kale_method_picker").performScrollTo()
            .assertTextContains("Aprendizaje por dominio")
    }

    @Test fun patternFeedbackSurvivesFractionsReviewButNotANewAttempt() {
        val attempts = mutableListOf<String>()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                VerifiedMathPractice("pattern-review", PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {},
                    practiceGame = MochiArcade.Game.PATTERN,
                    onRecordEvidence = { _, _, _, _, id -> attempts.add(id); Result.success(Unit) })
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun finishPractice() {
            click("verified_math_start")
            for ((tag, answer) in listOf("verified_math_answer" to "15", "verified_math_answer" to "102",
                "verified_open_answer" to "Solo conozco el precio inicial.")) {
                compose.onNodeWithTag(tag).performScrollTo().performTextInput(answer)
                click("verified_math_check")
                click("verified_math_next")
            }
            compose.onNodeWithTag("kale_evidence_saved").assertExists()
        }
        finishPractice()
        click("kale_practice_game")
        click("arcade_choice_2")
        click("arcade_check")
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        click("kale_result_review_fractions")
        compose.onNodeWithText("Ver primero el concepto").performScrollTo().assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithTag("kale_practice_game").assertTextContains("explicación del reto 1", substring = true)
        click("kale_practice_game")
        compose.onNodeWithText("Cada número es el doble del anterior.").assertExists()
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, attempts.size) }
        click("kale_adaptive_retry")
        finishPractice()
        click("kale_practice_game")
        compose.onNodeWithTag("arcade_check").assertIsNotEnabled()
        compose.runOnIdle {
            assertEquals(2, attempts.size)
            assertEquals(2, attempts.distinct().size)
        }
    }
}
