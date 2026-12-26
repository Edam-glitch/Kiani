package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.example.ui.screens.DiagnosticBankLab
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import com.example.data.preferences.AccessibilitySettings
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.PracticeCourse
import com.example.ui.theme.MentiTheme
import com.example.data.local.KianiEducationRepository
import com.example.data.repository.VerifiedPracticeEvidence
import com.example.ui.pedagogy.profile.ProfileRoomFixture
import com.example.ui.pedagogy.profile.exampleOwner
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExpeditionPauseUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun readingBreakKeepsMemoryTileAndSavedAttemptAcrossReview() = checkReadingRetry(false)

    @Test fun automaticReadingRetrySavesTransferAndStartsFreshGame() = checkReadingRetry(true)

    private fun checkReadingRetry(automatic: Boolean) {
        ProfileRoomFixture().use { fx ->
            val account = exampleOwner.account
            runBlocking { fx.useOwner(exampleOwner) }
            val repo = KianiEducationRepository(fx.db.protectEducationWith(fx.vault))
            val game = MochiArcade.practiceGame(PracticeCourse.READING, 1, 1)
            assertEquals(MochiArcade.Game.MEMORY, game)
            val attempts = mutableListOf<VerifiedPracticeEvidence>()
            val restoration = StateRestorationTester(compose)
            restoration.setContent {
                MentiTheme(accessibility = AccessibilitySettings()) {
                    VerifiedMathPractice(account, PedagogicalStrategy.CARGA_COGNITIVA,
                        null, {}, PracticeCourse.READING, practiceGame = game,
                        onRecordEvidence = { course, method, correct, total, id ->
                            val evidence = VerifiedPracticeEvidence(course, method, correct, total, id)
                            repo.recordVerified(account, evidence)
                            attempts.add(evidence)
                            Result.success(Unit)
                        })
                }
            }
            fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
            click("verified_math_start")
            repeat(2) {
                click("verified_choice_0")
                click("verified_math_check")
                click("verified_math_next")
            }
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("kale_evidence_saved").fetchSemanticsNodes().isNotEmpty() }
            click("kale_practice_game")
            click("memory_tile_0")
            compose.onNodeWithText("Pausar").performScrollTo().performClick()
            click("kale_result_review_main-idea")
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithTag("lesson_return").performClick()
            compose.onNodeWithTag("kale_practice_game").assertTextContains("Reanudar", substring = true)
            click("kale_practice_game")
            compose.onNodeWithTag("memory_tile_0").assertIsNotEnabled()
            compose.onNodeWithText("Pausar").performScrollTo().performClick()
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("kale_evidence_saved").fetchSemanticsNodes().isNotEmpty() }
            compose.runOnIdle { assertEquals(1, attempts.size) }
            click("kale_adaptive_retry")
            if (!automatic) {
                click("kale_pace_picker")
                compose.onNodeWithText("Breve").performClick()
            }
            click("verified_math_start")
            for (choice in listOf(1, 2)) {
                click("verified_choice_$choice")
                click("verified_math_check")
                click("verified_math_next")
            }
            if (automatic) {
                compose.runOnIdle { assertEquals(1, attempts.size) }
                compose.onNodeWithTag("reading_transfer_guide").assertExists()
                compose.onNodeWithTag("verified_open_answer").performScrollTo().performTextInput(
                    "Una inferencia usa pistas del texto y una suposición añade algo sin respaldo."
                )
                click("verified_math_check")
                click("verified_math_next")
            }
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("kale_evidence_saved").fetchSemanticsNodes().isNotEmpty() }
            click("kale_practice_game")
            repeat(12) { compose.onNodeWithTag("memory_tile_$it").assertIsEnabled() }
            compose.onNodeWithText("Pausar").performScrollTo().performClick()
            compose.runOnIdle { assertEquals(2, attempts.map { it.documentId }.distinct().size) }
            fx.reopen()
            val reopened = KianiEducationRepository(fx.db.protectEducationWith(fx.vault))
            val history = runBlocking { reopened.learning(account).second }
            val expectedTotal = if (automatic) 3L else 2L
            assertEquals(listOf(expectedTotal, 2L), history.map { it.totalCount })
            assertEquals(expectedTotal, history.first().correctCount)
            assertEquals(attempts.reversed().map { it.documentId }, history.map { it.id })
            assertEquals(attempts.reversed().map { it.correct.toLong() }, history.map { it.correctCount })
        }
    }

    @Test fun scienceResultKeepsPausedGameAcrossLessonWithoutSavingAnotherAttempt() {
        checkScienceBreak(5)
    }

    @Test fun workshopResumesAfterMangaAndLessonWithOneAttempt() {
        checkScienceBreak(2)
    }

    private fun checkScienceBreak(lessons: Long) {
        val game = requireNotNull(MochiArcade.practiceGame(PracticeCourse.WATER, lessons, 1))
        val attempts = mutableListOf<String>()
        val manga = mutableStateOf(false)
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                val holder = rememberSaveableStateHolder()
                if (manga.value) {
                    DiagnosticBankLab(onClose = { manga.value = false }, profileId = "expedition-review",
                        openWaterComic = true, persistReading = false)
                } else holder.SaveableStateProvider("science") {
                    VerifiedMathPractice("expedition-review", PedagogicalStrategy.CARGA_COGNITIVA,
                        null, {}, PracticeCourse.WATER, practiceGame = game,
                        onOpenManga = { manga.value = true },
                        onRecordEvidence = { _, _, _, _, id -> attempts.add(id); Result.success(Unit) })
                }
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("verified_math_start")
        for (choice in listOf(1, 0)) {
            click("verified_choice_$choice")
            click("verified_math_check")
            click("verified_math_next")
        }
        compose.onNodeWithTag("kale_evidence_saved").assertExists()
        click("kale_practice_game")
        if (game == MochiArcade.Game.COLOR_SORT) {
            click("sort_tube_0")
            click("sort_tube_2")
        } else {
            click("expedition_tile_1")
            click("expedition_tile_6")
        }
        compose.onNodeWithText("Pausar").performClick()
        click("kale_review_manga")
        compose.onNodeWithTag("manga_next").assertExists()
        compose.onNodeWithText("Volver").performClick()
        restoration.emulateSavedInstanceStateRestore()
        click("kale_result_review_ecosystem")
        compose.onNodeWithTag("lesson_recall").assertTextContains("energía", substring = true)
        compose.onNodeWithTag("lesson_hint").assertDoesNotExist()
        click("lesson_toggle_hint")
        compose.onNodeWithTag("lesson_hint").assertTextContains("planta", substring = true)
        click("lesson_toggle_hint")
        compose.onNodeWithTag("lesson_hint").assertDoesNotExist()
        compose.onNodeWithTag("lesson_swap_order").assertDoesNotExist()
        compose.onNodeWithText("Un ejemplo cercano").assertDoesNotExist()
        compose.onNodeWithTag("offline_next").performClick()
        compose.onNodeWithTag("lesson_recall").assertDoesNotExist()
        compose.onNodeWithText("Un ejemplo cercano").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("lesson_swap_order").assertExists()
        compose.onNodeWithTag("lesson_return").performClick()
        compose.onNodeWithTag("kale_practice_game").assertTextContains("Reanudar", substring = true)
        click("kale_practice_game")
        if (game == MochiArcade.Game.COLOR_SORT) {
            compose.onNodeWithContentDescription("Tubo 3, Naranja").assertExists()
            compose.onNodeWithText("Deshacer").performScrollTo().performClick()
            compose.onNodeWithContentDescription("Tubo 3, vacío").assertExists()
        } else {
            compose.onNodeWithTag("expedition_lives").assertTextContains("♥ ♥ ♡", substring = true)
            compose.onNodeWithTag("expedition_tile_2").assertIsEnabled()
        }
        compose.onNodeWithText("Pausar").performClick()
        compose.onNodeWithTag("kale_traditional_result").assertTextContains("1 de 2", substring = true)
        compose.runOnIdle { assertEquals(1, attempts.size) }
    }

    @Test fun arcadeRestoresOnlyTheActiveProfilesExpeditionAfterChangingRooms() {
        val owner = mutableStateOf("ana")
        val inRoom = mutableStateOf(true)
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            val sessions = rememberSaveableStateHolder()
            if (inRoom.value) Column(Modifier.verticalScroll(rememberScrollState())) {
                MochiArcadeSection(5L, 4L, owner.value, sessions)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("arcade_expedition")
        click("expedition_tile_1")
        click("expedition_tile_6")
        compose.onNodeWithText("Pausar").performClick()
        compose.runOnIdle { inRoom.value = false }
        restoration.emulateSavedInstanceStateRestore()
        compose.runOnIdle { owner.value = "luz"; inRoom.value = true }
        click("arcade_expedition")
        compose.onNodeWithTag("expedition_lives").assertTextContains("♥ ♥ ♥", substring = true)
        compose.runOnIdle { owner.value = "ana" }
        compose.onNodeWithTag("expedition_lives").assertDoesNotExist()
        compose.onNodeWithTag("arcade_expedition").assertTextContains("Reanudar", substring = true)
        click("arcade_expedition")
        compose.onNodeWithTag("expedition_lives").assertTextContains("♥ ♥ ♡", substring = true)
        compose.onNodeWithTag("expedition_tile_2").assertIsEnabled()
    }

    @Test fun pausedReviewResumesAndCorrectAnswerRestoresLives() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                MochiArcadeSection(5L, 4L, "student")
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun choose(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()
        click("arcade_expedition")
        click("narration_speed")
        for (tile in listOf(1, 2, 1, 6, 6, 6)) click("expedition_tile_$tile")
        choose("Aprender y recuperar vidas")
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
        choose("Ave")
        compose.onNodeWithText("Recuperar 3 vidas").assertDoesNotExist()
        choose("Pausar")
        restoration.emulateSavedInstanceStateRestore()
        click("arcade_expedition")
        compose.onNodeWithText("Revisa la explicación y vuelve a elegir.").performScrollTo().assertIsDisplayed()
        choose("Planta")
        choose("Recuperar 3 vidas")
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
        compose.onNodeWithTag("expedition_lives").assertTextContains("♥ ♥ ♥", substring = true)
        compose.onNodeWithTag("expedition_tile_2").assertIsEnabled()
    }

    @Test fun workshopRestoresUndoOnlyForTheOriginalProfile() {
        val owner = mutableStateOf("ana")
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                MochiArcadeSection(5L, 4L, owner.value)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("arcade_color_sort")
        click("sort_tube_0")
        click("sort_tube_2")
        click("narration_speed")
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.runOnIdle { owner.value = "luz" }
        click("arcade_color_sort")
        compose.onNodeWithText("Deshacer").assertIsNotEnabled()
        compose.runOnIdle { owner.value = "ana" }
        compose.onNodeWithTag("arcade_color_sort").assertTextContains("Reanudar", substring = true)
        click("arcade_color_sort")
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
        compose.onNodeWithText("Deshacer").performScrollTo().performClick()
        compose.onNodeWithText("Deshacer").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Tubo 3, vacío").assertExists()
    }

    @Test fun memoryKeepsRevealedTileAcrossRoomChangeAndRecreation() {
        val inRoom = mutableStateOf(true)
        val owner = mutableStateOf("ana")
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            val sessions = rememberSaveableStateHolder()
            if (inRoom.value) Column(Modifier.verticalScroll(rememberScrollState())) {
                MochiArcadeSection(0L, 1L, owner.value, sessions)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("arcade_memory")
        click("narration_speed")
        click("memory_tile_0")
        compose.onNodeWithText("Pausar").performClick()
        compose.runOnIdle { inRoom.value = false }
        restoration.emulateSavedInstanceStateRestore()
        compose.runOnIdle { owner.value = "luz"; inRoom.value = true }
        click("arcade_memory")
        compose.onNodeWithTag("memory_tile_0").assertIsEnabled()
        compose.onNodeWithTag("narration_speed").assertTextContains("Normal")
        compose.runOnIdle { owner.value = "ana" }
        compose.onNodeWithTag("arcade_memory").assertTextContains("Reanudar", substring = true)
        click("arcade_memory")
        compose.onNodeWithTag("memory_tile_0").assertIsNotEnabled()
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
        compose.onNodeWithTag("memory_tile_1").assertIsEnabled()
    }

    @Test fun logicAndPatternsRestoreSeparateProgress() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                MochiArcadeSection(8L, 5L, "ana")
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun pause() = compose.onNodeWithText("Pausar").performScrollTo().performClick()
        click("arcade_logic")
        click("narration_speed")
        click("arcade_choice_0")
        click("arcade_check")
        pause()
        click("arcade_pattern")
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
        click("narration_speed")
        compose.onNodeWithTag("arcade_check").assertIsNotEnabled()
        click("arcade_choice_1")
        pause()
        restoration.emulateSavedInstanceStateRestore()
        click("arcade_logic")
        compose.onNodeWithTag("narration_speed").assertTextContains("0,8×")
        compose.onNodeWithText(MochiArcade.challenges(MochiArcade.Game.LOGIC).first().explanation).assertExists()
        click("arcade_check")
        compose.onNodeWithText("Reto 2 de 3").assertExists()
        pause()
        click("arcade_pattern")
        compose.onNodeWithTag("arcade_check").assertIsEnabled().assertTextContains("Comprobar")
    }
}
