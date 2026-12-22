package com.example.ui.components

/** Session-only arcade lives. Never changes student grades, currency or Mochi wellbeing. */
internal object MochiExpeditionRules {
    const val SIZE = 5
    const val MAX_LIVES = 3
    const val EXIT = 24
    data class Map(val stars: Set<Int>, val hazards: Set<Int>)
    data class Run(val position: Int = 0, val collected: Set<Int> = emptySet(), val lives: Int = MAX_LIVES)

    val maps = listOf(
        Map(setOf(2, 12, 22), setOf(6, 8, 16)),
        Map(setOf(4, 11, 20), setOf(6, 7, 13, 18)),
        Map(setOf(3, 10, 19), setOf(6, 8, 12, 16, 21))
    )
    fun adjacent(from: Int, to: Int): Boolean = from in 0 until SIZE*SIZE && to in 0 until SIZE*SIZE &&
        kotlin.math.abs(from / SIZE - to / SIZE) + kotlin.math.abs(from % SIZE - to % SIZE) == 1

    data class Checkpoint(val stage: Int, val run: Run, val review: Boolean, val answer: Int) {
        fun encode() = intArrayOf(stage, run.position, run.lives, if (review) 1 else 0, answer,
            *run.collected.toIntArray())
    }

    fun decode(data: IntArray): Checkpoint? {
        if (data.size !in 5..8) return null
        val (stage, position, lives, reviewing, answer) = data
        val map = maps.getOrNull(stage) ?: return null
        val stars = data.drop(5).toSet()
        if (position !in 0..EXIT || position in map.hazards || lives !in 0..MAX_LIVES ||
            stars.size != data.size - 5 || !map.stars.containsAll(stars) ||
            reviewing !in 0..1 || (reviewing == 1 && lives != 0) ||
            answer !in -1..3 || (reviewing == 0 && answer != -1)) return null
        return Checkpoint(stage, Run(position, stars, lives), reviewing == 1, answer)
    }

    fun hasProgress(stage: Int, run: Run): Boolean = stage > 0 || run != Run()

    fun won(map: Map, run: Run) = run.lives > 0 && run.position == EXIT && run.collected.containsAll(map.stars)

    fun step(map: Map, run: Run, to: Int): Run {
        if (run.lives <= 0 || won(map, run) || !adjacent(run.position, to)) return run
        if (to in map.hazards) return run.copy(lives = run.lives - 1)
        return run.copy(position = to, collected = if (to in map.stars) run.collected + to else run.collected)
    }
    fun restore(run: Run): Run = run.copy(lives = MAX_LIVES)
}
