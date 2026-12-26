package com.example.ui.components

internal fun expeditionSpeech(stage: Int, run: MochiExpeditionRules.Run): String {
    val map = MochiExpeditionRules.maps[stage]
    val width = MochiExpeditionRules.SIZE
    val position = run.position
    val remaining = map.stars - run.collected
    fun location(tile: Int) = "fila ${tile / width + 1}, columna ${tile % width + 1}"
    return buildList {
        add("Exploración ${stage + 1}. Mochi está en ${location(position)}.")
        add("Vidas: ${run.lives}. Estrellas recogidas: ${run.collected.size} de ${map.stars.size}.")
        if (run.lives == 0) {
            add("Puedes recuperar tus vidas con un reto de aprendizaje o reiniciar gratis.")
            return@buildList
        }
        if (MochiExpeditionRules.won(map, run)) {
            add(if (stage == MochiExpeditionRules.maps.lastIndex) "¡Expedición completada!" else "¡Encontraste el portal! Puedes explorar el siguiente mapa.")
            return@buildList
        }
        remaining.forEach { add("Estrella en ${location(it)}.") }
        add("Portal en ${location(MochiExpeditionRules.EXIT)}.")
        for ((direction, delta) in listOf("Arriba" to -width, "Abajo" to width, "Izquierda" to -1, "Derecha" to 1)) {
            val tile = position + delta
            if (!MochiExpeditionRules.adjacent(position, tile)) continue
            val description = when (tile) {
                in map.hazards -> "obstáculo, pierdes un corazón"
                in remaining -> "estrella"
                MochiExpeditionRules.EXIT -> if (remaining.isEmpty()) "portal listo" else "portal, faltan estrellas"
                else -> "camino"
            }
            add("$direction: $description.")
        }
    }.joinToString(" ")
}
