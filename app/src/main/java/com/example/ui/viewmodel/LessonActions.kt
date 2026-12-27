package com.example.ui.viewmodel

import kotlinx.coroutines.flow.MutableStateFlow

private fun LessonSessionUiState.active(): Boolean =
    attemptId != null && !loading && !showingIntro && outcome == null && error == null &&
        lesson != null && currentActivityIndex in lesson.activities.indices

internal fun LessonSessionUiState.revealHint(flow: MutableStateFlow<LessonSessionUiState>): Boolean =
    active() && !showHint && flow.compareAndSet(this, copy(showHint = true, hintsUsedCount = hintsUsedCount + 1))

internal fun LessonSessionUiState.toggleExample(flow: MutableStateFlow<LessonSessionUiState>) {
    if (active()) flow.compareAndSet(this, copy(showAlternativeExample = !showAlternativeExample))
}

internal fun LessonSessionUiState.submitActivity(
    flow: MutableStateFlow<LessonSessionUiState>, correct: Boolean, score: Double, weak: String?
): LessonSessionUiState? {
    if (!active() || !score.isFinite()) return null
    val last = currentActivityIndex == requireNotNull(lesson).activities.lastIndex
    val next = copy(
        loading = last,
        currentActivityIndex = if (last) currentActivityIndex else currentActivityIndex + 1,
        correctCount = correctCount + if (correct) 1 else 0,
        earnedScorePoints = earnedScorePoints + score.coerceIn(0.0, 1.0),
        weakConcepts = if (!correct && weak != null) weakConcepts + weak else weakConcepts,
        showHint = false,
        showAlternativeExample = false
    )
    return if (flow.compareAndSet(this, next)) next else null
}
