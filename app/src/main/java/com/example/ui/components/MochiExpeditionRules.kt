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
        Map(setOf(3, 10, 19), setOf(6, 8, 12, 16, 21)),
        Map(setOf(5, 14, 23), setOf(2, 6, 11, 13, 17)),
        Map(setOf(1, 15, 22), setOf(7, 8, 11, 16, 19)),
        Map(setOf(4, 10, 21), setOf(3, 6, 8, 12, 17))
    )
    fun adjacent(from: Int, to: Int): Boolean = from in 0 until SIZE*SIZE && to in 0 until SIZE*SIZE &&
        kotlin.math.abs(from / SIZE - to / SIZE) + kotlin.math.abs(from % SIZE - to % SIZE) == 1

    fun won(map: Map, run: Run) = run.lives > 0 && run.position == EXIT && run.collected.containsAll(map.stars)

    fun step(map: Map, run: Run, to: Int): Run {
        if (run.lives <= 0 || won(map, run) || !adjacent(run.position, to)) return run
        if (to in map.hazards) return run.copy(lives = run.lives - 1)
        return run.copy(position = to, collected = if (to in map.stars) run.collected + to else run.collected)
    }
    fun encode(run: Run): IntArray = intArrayOf(run.position, run.lives) + run.collected.sorted().toIntArray()

    fun decode(map: Map, data: IntArray): Run? {
        if (data.size !in 2..(2 + map.stars.size)) return null
        val position = data[0]
        val lives = data[1]
        val stars = data.drop(2).toSet()
        if (position !in 0 until SIZE*SIZE || position in map.hazards ||
            lives !in 0..MAX_LIVES || stars.size != data.size - 2 || !map.stars.containsAll(stars)) return null
        return Run(position, stars, lives)
    }

    fun restore(run: Run): Run = run.copy(lives = MAX_LIVES)
}
