package com.example.ui.components

private val pigments = listOf("Violeta", "Naranja", "Turquesa", "Rosa")

internal fun tubeDescription(index: Int, tube: List<Int>): String {
    val contents = when (tube.size) {
        0 -> "vacío"
        1 -> pigments[tube.single()]
        else -> "de arriba abajo, " + tube.asReversed().joinToString(", ") { pigments[it] }
    }
    return "Tubo ${index + 1}, $contents"
}

internal fun ColorRun.boardSpeech(selected: Int, notice: String): String = buildList {
    add("Nivel ${level + 1} de 3. $moves movimientos.")
    board.forEachIndexed { index, tube -> add(tubeDescription(index, tube) + ".") }
    if (notice.isNotBlank()) add(notice)
    when {
        ColorSortRules.solved(board) -> add(if (level == 2) "¡Taller completado!" else "¡Pigmentos organizados! Puedes pasar al siguiente nivel.")
        selected in board.indices -> add("Tubo ${selected + 1} seleccionado. Elige un destino vacío o con espacio y el mismo color encima.")
        else -> add("Elige un tubo con pigmento. Completa cada tubo con un solo color.")
    }
}.joinToString(" ")
