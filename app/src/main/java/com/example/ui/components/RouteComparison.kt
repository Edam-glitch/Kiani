package com.example.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

private fun arrival(cost: Int, minutesAfterEight: Int, delay: Int): String {
    val minutes = minutesAfterEight + delay
    val time = "${8 + minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}"
    val margin = 60 - minutes
    val status = when {
        margin > 0 -> "Llegas $margin minutos antes."
        margin == 0 -> "Llegas a las nueve en punto y debías llegar antes."
        else -> "Llegas ${-margin} minutos tarde."
    }
    return "Ruta de $cost. Saldo de 8 − $cost = ${8 - cost}. Llegada a las $time. $status"
}

@Composable
internal fun RouteComparison(speed: MutableState<Float>, group: NarrationGroup, guided: Boolean = false) {
    var delay by rememberSaveable { mutableIntStateOf(0) }
    Text("¿Qué pasa si ambas rutas se retrasan?", style = MaterialTheme.typography.titleMedium)
    listOf(0, 10, 20, 30).forEach { minutes ->
        FilterChip(selected = delay == minutes, onClick = { delay = minutes },
            label = { Text(if (minutes == 0) "Sin retraso" else "Retraso de $minutes minutos") })
    }
    var transfer by rememberSaveable { mutableStateOf(false) }
    if (guided) {
        FilterChip(selected = transfer, onClick = { transfer = !transfer },
            label = { Text("Añadir transbordo de 3 a la primera ruta sin cambiar la hora") })
    }
    val first = arrival(if (transfer) 9 else 6, 30, delay)
    val second = arrival(7, 50, delay)
    val conclusion = when {
        transfer && delay < 10 -> "Solo la segunda sirve. La primera supera el presupuesto en 1."
        transfer -> "Ninguna sirve. La primera supera el presupuesto y la segunda llega a las nueve o después."
        delay < 10 -> "Ambas sirven. La primera deja más tiempo y dinero."
        delay < 30 -> "Solo la primera llega antes de las nueve."
        else -> "Ninguna sirve. Busca una salida más temprana."
    }
    Text("$first\n\n$second\n\n$conclusion", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    NarrationControl(text = "Retraso de $delay minutos. $first $second $conclusion"
        .replace(" − ", " menos ").replace(" = ", " igual a "),
        speedState = speed, label = "Escuchar rutas", transcriptLabel = "Leer rutas",
        tagPrefix = "routes", group = group, alwaysOfferTranscript = true)
}
