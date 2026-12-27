package com.example.ui.viewmodel

import com.example.data.model.AdaptiveMinigame
import com.example.data.model.MinigameRound
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.Executors
import java.util.concurrent.CyclicBarrier

class RoundSubmissionTest {
    private val round = MinigameRound("2+2", "", listOf("3", "4"), "4", "", "")
    private val game = AdaptiveMinigame("Sumas", "math", "Cálculo", "", "", "", listOf(round, round))

    @Test fun repeatedTapCannotAnswerTheNextRoundOrAnotherSession() {
        val flow = MutableStateFlow(MinigameUiState(game = game))
        val tap = RoundSubmission(flow.value, false)
        assertNotNull(tap.claim(flow))
        assertNull(tap.copy(won = true).claim(flow))
        assertEquals(1, flow.value.currentRoundIndex)
        assertEquals(0, flow.value.correctRounds)
        assertFalse(flow.value.loading)
        flow.value = MinigameUiState(game = game)
        assertNull(tap.claim(flow))
    }

    @Test fun simultaneousFinishesClaimOnlyOneRewardWrite() {
        val flow = MutableStateFlow(MinigameUiState(game = game, currentRoundIndex = 1))
        val tap = RoundSubmission(flow.value, true)
        val barrier = CyclicBarrier(4)
        val pool = Executors.newFixedThreadPool(4)
        try {
            val results = List(4) { pool.submit<Boolean> { barrier.await(); tap.claim(flow) != null } }
            assertEquals(1, results.count { it.get() })
            assertEquals(1, flow.value.correctRounds)
            assertTrue(flow.value.loading)
            assertNull(RoundSubmission(flow.value, true).claim(flow))
            flow.value = flow.value.copy(loading = false, error = "Error")
            assertNull(RoundSubmission(flow.value, true).claim(flow))
        } finally {
            pool.shutdownNow()
        }
    }
}
