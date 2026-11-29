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

    fun encode(board: List<List<Int>>): String = board.joinToString("|") { tube -> tube.joinToString("") }

    fun decode(level: Int, encoded: String): List<List<Int>>? {
        if (level !in 0..2 || encoded.length > 30) return null
        val initial = board(level)
        val parts = encoded.split("|")
        if (parts.size != initial.size || parts.any { it.length > CAPACITY || it.any { c -> c !in '0'..'3' } }) return null
        val decoded = parts.map { tube -> tube.map { it - '0' } }
        return decoded.takeIf { it.flatten().sorted() == initial.flatten().sorted() }
    }

    fun solved(board: List<List<Int>>): Boolean = board.isNotEmpty() && board.any { it.isNotEmpty() } &&
        board.all { it.isEmpty() || (it.size == CAPACITY && it.distinct().size == 1) }
}
