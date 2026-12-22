package com.example.ui.components

/** Finite puzzle, with undo and restart. Each tube stores bottom to top. */
internal object ColorSortRules {
    const val CAPACITY = 4
    fun board(level: Int): List<List<Int>> = when (level.coerceIn(0, 2)) {
        0 -> listOf(listOf(0,1,0,1), listOf(1,0,1,0), emptyList(), emptyList())
        1 -> listOf(listOf(0,1,2,0), listOf(1,2,0,1), listOf(2,0,1,2), emptyList(), emptyList())
        else -> listOf(listOf(0,1,2,3), listOf(1,2,3,0), listOf(2,3,0,1), listOf(3,0,1,2), emptyList(), emptyList())
    }

    fun move(board: List<List<Int>>, from: Int, to: Int): List<List<Int>>? {
        if (from !in board.indices || to !in board.indices || from == to) return null
        val source = board[from]
        val target = board[to]
        val color = source.lastOrNull() ?: return null
        if (target.size >= CAPACITY || (target.isNotEmpty() && target.last() != color)) return null
        val count = minOf(source.asReversed().takeWhile { it == color }.size, CAPACITY - target.size)
        return board.mapIndexed { i, tube ->
            when(i) {
                from -> tube.dropLast(count)
                to -> tube + List(count) { color }
                else -> tube
            }
        }
    }

    fun solved(board: List<List<Int>>): Boolean = board.isNotEmpty() && board.any { it.isNotEmpty() } &&
        board.all { it.isEmpty() || (it.size == CAPACITY && it.distinct().size == 1) }
}

internal data class ColorRun(
    val level: Int = 0,
    val moves: Int = 0,
    val board: List<List<Int>> = ColorSortRules.board(level),
    val history: List<List<List<Int>>> = emptyList()
) {
    val started get() = level > 0 || moves > 0

    fun pour(from: Int, to: Int): ColorRun? {
        if (ColorSortRules.solved(board)) return null
        val next = ColorSortRules.move(board, from, to) ?: return null
        return ColorRun(level, moves + 1, next, (history + listOf(board)).takeLast(30))
    }

    fun undo() = if (history.isEmpty()) this else ColorRun(level, moves - 1, history.last(), history.dropLast(1))

    fun save() = (history + listOf(board)).joinToString(";", "$level:$moves:") { frame ->
        frame.joinToString("/") { it.joinToString("") }
    }

    companion object {
        fun restore(raw: String): ColorRun? {
            if (raw.length > 1024) return null
            val parts = raw.split(':')
            if (parts.size != 3) return null
            val level = parts[0].toIntOrNull() ?: return null
            val moves = parts[1].toIntOrNull() ?: return null
            if (level !in 0..2 || moves !in 0 until Int.MAX_VALUE) return null
            val initial = ColorSortRules.board(level)
            val pigments = initial.flatten().sorted()
            val frames = parts[2].split(';').map { frame ->
                val tubes = frame.split('/').map { tube ->
                    if (tube.length > ColorSortRules.CAPACITY) return null
                    tube.map { it - '0' }
                }
                if (tubes.size != initial.size || tubes.flatten().sorted() != pigments) return null
                tubes
            }
            if (frames.size - 1 > minOf(30, moves)) return null
            if (moves == frames.lastIndex && frames.first() != initial) return null
            for ((before, after) in frames.zipWithNext()) {
                val from = before.indices.singleOrNull { before[it].size > after[it].size } ?: return null
                val to = before.indices.singleOrNull { before[it].size < after[it].size } ?: return null
                if (ColorSortRules.solved(before) || ColorSortRules.move(before, from, to) != after) return null
            }
            return ColorRun(level, moves, frames.last(), frames.dropLast(1))
        }
    }
}
