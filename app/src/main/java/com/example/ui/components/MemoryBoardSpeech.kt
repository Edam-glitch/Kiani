package com.example.ui.components

internal fun memoryBoardSpeech(
    deck: List<Int>, names: List<String>, first: Int, second: Int, matched: Set<Int>
): String = buildList {
    add("${matched.size / 2} de ${deck.size / 2} parejas.")
    deck.indices.filter { it in matched || it == first || it == second }.forEach { index ->
        val status = if (index in matched) ", pareja encontrada" else ""
        add("Ficha ${index + 1}, ${names[deck[index]]}$status.")
    }
    add(when {
        matched.size == deck.size -> "¡Encontraste todas las parejas!"
        second >= 0 -> "No coinciden. Pulsa Ocultar fichas para continuar."
        first >= 0 -> "Elige otra ficha."
        else -> "Descubre dos fichas para buscar una pareja."
    })
}.joinToString(" ")
