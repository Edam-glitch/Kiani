package com.example.ui.viewmodel

import kotlinx.coroutines.flow.MutableStateFlow

/** Bind the tap to the session and round that rendered its button. */
data class RoundSubmission(val shown: MinigameUiState, val won: Boolean) {
    internal fun claim(flow: MutableStateFlow<MinigameUiState>): MinigameUiState? {
        val rounds = shown.game?.rounds ?: return null
        if (shown.loading || shown.outcome != null || shown.error != null ||
            shown.currentRoundIndex !in rounds.indices) return null
        val last = shown.currentRoundIndex == rounds.lastIndex
        val next = shown.copy(
            loading = last,
            currentRoundIndex = if (last) rounds.lastIndex else shown.currentRoundIndex + 1,
            correctRounds = shown.correctRounds + if (won) 1 else 0
        )
        return if (flow.compareAndSet(shown, next)) next else null
    }
}

internal fun MinigameUiState.retryGameSave(flow: MutableStateFlow<MinigameUiState>): MinigameUiState? {
    val rounds = game?.rounds ?: return null
    if (loading || error == null || outcome != null || sessionId == null ||
        rounds.isEmpty() || currentRoundIndex != rounds.lastIndex) return null
    return copy(loading = true, error = null).takeIf { flow.compareAndSet(this, it) }
}
