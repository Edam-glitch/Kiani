package com.example.ui.screens

import androidx.compose.ui.test.*
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.KianiDatabase
import com.example.data.local.KianiEducationRepository
import com.example.data.model.EvaluationType
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.ui.components.OfflineLearningLibrary
import com.example.data.model.LearningTopic
import com.example.data.model.AdaptiveMinigame
import com.example.data.model.MinigameRound
import com.example.ui.viewmodel.*
import com.example.data.repository.AssessmentOutcome
import com.example.data.model.MasteryStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class MinigamePauseUiTest {
    @get:Rule val compose = createComposeRule()
    private val advances = mutableListOf<Boolean>()
    private var exits = 0

    @Test fun readingRoundsKeepTheirPassageAcrossPauseAndClearItOnIndependentQuestions() {
        val lesson = requireNotNull(OfflineLearningLibrary.open("main-idea"))
        val topic = LearningTopic(id = lesson.card.id, title = lesson.card.title)
        val state = androidx.compose.runtime.mutableStateOf(lesson.privateGame(topic))
        compose.setContent {
            MinigameScreen(state.value, null, 3.0, false, { won ->
                state.value = requireNotNull(RoundSubmission(state.value, won).claim(MutableStateFlow(state.value)))
            }, {})
        }
        fun checkPassage() {
            val text = requireNotNull(lesson.questions[state.value.currentRoundIndex].passage)
            compose.onNodeWithTag("minigame_passage").performScrollTo().assertTextEquals(text).assertIsDisplayed()
        }
        checkPassage()
        compose.onNodeWithText("Pausar").performClick()
        compose.onNodeWithText("Reanudar partida").performClick()
        repeat(2) { index ->
            checkPassage()
            val choice = lesson.questions[index].correctIndex
            compose.onNodeWithTag("minigame_option_$choice").performScrollTo().performClick()
            compose.onNodeWithTag("minigame_next_button").performScrollTo().performClick()
        }
        compose.onNodeWithTag("minigame_passage").assertDoesNotExist()
        compose.onNodeWithText(lesson.questions.last().prompt).performScrollTo().assertIsDisplayed()
        assertEquals(2, state.value.correctRounds)
    }

    @Test fun rollbackThenRetryCreditsExactlyOneGame() {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), KianiDatabase::class.java
        ).build()
        try {
            val repo = KianiEducationRepository(db)
            val id = runBlocking {
                repo.register("Estudiante", "autodidacta").also { repo.addTopics(it, "Matematicas") }
            }
            val round = MinigameRound("1/2", "", listOf("0", "0,5"), "0,5", "", "")
            val game = AdaptiveMinigame("Mitades", "fractions", "Fracciones", "", "", "", List(3) { round })
            val flow = MutableStateFlow(MinigameUiState(game = game))
            repeat(3) { requireNotNull(RoundSubmission(flow.value, true).claim(flow)) }
            val pending = flow.value
            suspend fun write(key: String, content: AdaptiveMinigame, score: Int) =
                repo.recordPractice(id, key, content.topicId, EvaluationType.MINIJUEGO, score, content.rounds.size)
            var staged = false
            val failed = runBlocking {
                pending.finishGameSave({ key, content, score ->
                    db.withTransaction {
                        staged = write(key, content, score).coinsEarned == 75L
                        error("Interrupción antes de confirmar")
                    }
                }, {})
            }
            assertEquals(true, staged)
            runBlocking {
                assertEquals(0L, repo.offlineWallet(id).balance)
                assertEquals(0, repo.learning(id).second.size)
            }
            flow.value = failed
            compose.setContent {
                MinigameScreen(failed, null, 3.0, false, { advances.add(it) }, { exits++ },
                    onRetrySave = { failed.retryGameSave(flow) })
            }
            compose.onNodeWithText("Reintentar guardado").performClick()
            compose.waitForIdle()
            assertEquals(pending, flow.value)
            runBlocking {
                val done = flow.value.finishGameSave(::write, { repo.dashboard(id) })
                assertEquals(75L, requireNotNull(done.outcome).coinsEarned)
                assertEquals(0L, write(requireNotNull(pending.sessionId), game, 3).coinsEarned)
                assertEquals(75L, repo.offlineWallet(id).balance)
                val (topics, results) = repo.learning(id)
                assertEquals(1L, topics.single { it.id == "fractions" }.attemptsCount)
                assertEquals(5.0, results.single().grade, 0.0)
            }
        } finally { db.close() }
    }

    @Test fun retryRefreshPreservesFinalRoundAndReward() {
        val round = MinigameRound("2+2", "", listOf("3", "4"), "4", "", "")
        val game = AdaptiveMinigame("Sumas", "math", "Cálculo", "", "", "", listOf(round))
        val flow = MutableStateFlow(MinigameUiState(game = game))
        val pending = requireNotNull(RoundSubmission(flow.value, true).claim(flow))
        val reward = AssessmentOutcome(5.0, true, 25L, 10L, emptyList(), MasteryStatus.COMPRENDIDO, 1, 1L, null)
        var writes = 0
        val failed = runBlocking {
            savePractice(null, { writes++; reward }, { error("lectura") }) { result, failure ->
                pending.copy(loading = false, savedOutcome = result, error = failure)
            }
        }
        flow.value = failed
        compose.setContent {
            MinigameScreen(failed, null, 3.0, false, { advances.add(it) }, { exits++ },
                onRetrySave = { failed.retryGameSave(flow) })
        }
        compose.onNodeWithText("Actualizar progreso").performClick()
        compose.waitForIdle()
        assertEquals(true, flow.value.loading)
        assertEquals(null, failed.retryGameSave(flow))
        assertEquals(1, flow.value.correctRounds)
        val result = runBlocking {
            savePractice(flow.value.savedOutcome, { writes++; reward }, {}) { value, _ -> value }
        }
        assertEquals(reward, result)
        assertEquals(1, writes)
        assertEquals(0, advances.size)
    }

    private fun open(): StateRestorationTester {
        val round = MinigameRound("¿Cuánto es dos más dos?", "Piensa", listOf("3", "4"), "4", "Bien", "Revisa la suma")
        val game = AdaptiveMinigame("Sumas", "math", "Cálculo", "Práctica", "Reto", "Vamos", listOf(round))
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MinigameScreen(MinigameUiState(game = game), null, 3.0, false, { advances.add(it) }, { exits++ })
        }
        return restoration
    }

    @Test fun pauseRestoresFeedbackWithoutAwardingOrChangingTheAnswer() {
        val restoration = open()
        compose.onNodeWithTag("minigame_option_0").performScrollTo().performClick()
        compose.onNodeWithText("Pausar").performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("minigame_next_button").assertDoesNotExist()
        compose.onNodeWithText("Reanudar partida").performClick()
        compose.onNodeWithText("Revisa la suma").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("minigame_option_1").performScrollTo().performClick()
        compose.onNodeWithTag("minigame_next_button").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(listOf(false), advances)
            assertEquals(0, exits)
        }
    }

    @Test fun leavingBeforeAnswerDoesNotSubmitARound() {
        open()
        compose.onNodeWithText("Pausar").performClick()
        compose.onNodeWithTag("minigame_option_0").assertDoesNotExist()
        compose.onNodeWithText("Salir del minijuego").performClick()
        compose.runOnIdle {
            assertEquals(1, exits)
            assertEquals(emptyList<Boolean>(), advances)
        }
    }
}
