package com.example.ui.components

/** Time is active play only; a monotonic clock is supplied by the UI. */
internal object ArtChallengeRules {
    val secondsByStage = listOf(120, 105, 90, 75)
    fun stage(completed: Int): Int = completed.coerceIn(0, secondsByStage.lastIndex)
    fun limitMs(completed: Int): Long = secondsByStage[stage(completed)] * 1000L
    fun elapsedMs(accumulatedMs: Long, resumedAtMs: Long?, nowMs: Long, limitMs: Long): Long =
        (accumulatedMs.coerceIn(0, limitMs) + (resumedAtMs?.let { (nowMs-it).coerceIn(0, limitMs) } ?: 0L))
            .coerceAtMost(limitMs)
    fun remainingSeconds(elapsedMs: Long, limitMs: Long): Int =
        ((limitMs - elapsedMs.coerceIn(0, limitMs) + 999L) / 1000L).toInt()
    fun passed(hasDrawing: Boolean, criteria: Int, elapsedMs: Long, limitMs: Long): Boolean =
        hasDrawing && criteria == 3 && elapsedMs in 1 until limitMs
    fun best(previousMs: Long?, newMs: Long): Long = minOf(previousMs ?: newMs, newMs)
}
