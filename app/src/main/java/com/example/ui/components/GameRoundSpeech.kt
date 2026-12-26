package com.example.ui.components

internal fun gameRoundSpeech(
    context: String,
    number: Int,
    total: Int,
    instruction: String,
    ordered: Boolean,
    cards: Map<String, String>,
    picked: List<String>,
    feedback: String
): String = buildList {
    add(context)
    add("Ronda $number de $total")
    add(instruction)
    add(if (ordered) "Elige las cartas en orden. Toca una carta elegida para quitarla" else "Elige una carta")
    addAll(cards.values)
    val selection = picked.mapNotNull(cards::get)
    if (selection.isNotEmpty()) {
        add(if (ordered) "Tu orden" else "Tu elección")
        selection.forEachIndexed { index, text ->
            add(if (ordered) "Posición ${index + 1}. $text" else text)
        }
    }
    add(feedback)
}.filter { it.isNotBlank() }.joinToString(" ") { if (it.last() in ".!?") it else "$it." }
