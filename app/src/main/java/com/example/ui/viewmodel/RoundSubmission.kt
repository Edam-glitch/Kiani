package com.example.ui.viewmodel

import com.example.data.model.AdaptiveMinigame
import com.example.data.model.LearningTopic
import com.example.data.model.MinigameRound
import com.example.ui.components.OfflineLearningLibrary
import com.example.data.repository.AssessmentOutcome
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
            missedIndices = if (won) shown.missedIndices else shown.missedIndices + shown.currentRoundIndex,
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

internal suspend fun MinigameUiState.finishGameSave(
    record: suspend (String, AdaptiveMinigame, Int) -> AssessmentOutcome,
    refresh: suspend () -> Unit
): MinigameUiState = savePractice(savedOutcome, {
    record(requireNotNull(sessionId), requireNotNull(game), correctRounds)
}, refresh) { result, failure ->
    copy(loading = false, error = failure,
        outcome = result.takeIf { failure == null },
        savedOutcome = result.takeIf { failure != null })
}

internal fun OfflineLearningLibrary.Lesson.privateGame(topic: LearningTopic): MinigameUiState {
    require(card.id == topic.id)
    val rounds = questions.map { question ->
        MinigameRound(question.prompt, "Piensa a tu ritmo", question.choices,
            question.choices[question.correctIndex], question.explanation,
            listOfNotNull(question.explanation, question.reviewHint).filter { it.isNotBlank() }
                .distinct().joinToString("\n\n"),
            passage = question.passage?.takeIf { it.isNotBlank() })
    }
    return MinigameUiState(roundReviewHints = questions.map { it.reviewHint },
        game = AdaptiveMinigame("Reto con Mochi", topic.id, topic.title,
        topic.recommendedApproach, "Práctica local", "Resuelve las preguntas del tema.", rounds))
}
