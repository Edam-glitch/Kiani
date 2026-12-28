package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun ArepaExample(speed: MutableState<Float>, group: NarrationGroup? = null) {
    var quarters by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val explanation = if (quarters)
        "Dos de cuatro partes están marcadas. Dos cuartos equivalen a una mitad."
    else "Una de dos partes está marcada. Es la mitad de la arepa."
    Text("¿Cambia la cantidad al cortar cada mitad en dos?", style = MaterialTheme.typography.titleSmall)
    Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Canvas(Modifier.size(148.dp).padding(3.dp)) {
            val line = 2.dp.toPx()
            drawCircle(colors.surface)
            drawArc(colors.primary, -90f, 180f, useCenter = true)
            drawCircle(colors.onSurface, style = Stroke(line))
            drawLine(colors.onSurface, Offset(center.x, 0f), Offset(center.x, size.height), line)
            if (quarters) {
                drawLine(colors.onSurface, Offset(0f, center.y), center, line)
                drawLine(colors.onPrimary, center, Offset(size.width, center.y), line)
            }
        }
    }
    Text(if (quarters) "2/4 = 1/2" else "1/2", style = MaterialTheme.typography.titleLarge)
    Text(explanation, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    OutlinedButton(onClick = { quarters = !quarters }) {
        Text(if (quarters) "Volver a dos mitades" else "Dividir en cuatro partes")
    }
    NarrationControl(text = explanation, group = group, speedState = speed, label = "Escuchar fracción",
        transcriptLabel = "Leer fracción", tagPrefix = "arepa", alwaysOfferTranscript = true)
}

internal const val STACKED_SHEETS_DESCRIPTION =
    "Las zonas marcadas coinciden. Dos cuartos cubren la misma superficie que un medio."

internal enum class FractionComparison(
    val marked: Int, val parts: Int, val factor: Int, val separate: String, val together: String
) {
    QUARTERS(1, 2, 2,
        "En dos hojas iguales se marca una de dos partes y dos de cuatro partes, desde el mismo borde.",
        STACKED_SHEETS_DESCRIPTION),
    NINTHS(2, 3, 3,
        "En dos hojas iguales se marcan dos de tres partes y seis de nueve partes desde el mismo borde.",
        "Las zonas marcadas coinciden. Al dividir cada tercio en tres, dos tercios ocupan seis novenos."),
    SIXTHS(1, 2, 3,
        "En dos hojas iguales se marca una mitad y tres de seis partes desde el mismo borde.",
        "Las zonas marcadas coinciden. Tres sextos cubren la misma superficie que un medio.");

    fun description(stacked: Boolean) = if (stacked) together else separate
}

@Composable
internal fun FractionSheets(
    stacked: Boolean, comparison: FractionComparison = FractionComparison.QUARTERS, onToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val description = comparison.description(stacked)
        val scales = if (stacked) listOf(comparison.factor) else listOf(1, comparison.factor)
        for ((index, scale) in scales.withIndex()) {
            val parts = comparison.parts * scale
            val marked = comparison.marked * scale
            Text(if (stacked) "Hojas superpuestas" else "Hoja ${index + 1} · $marked/$parts",
                style = MaterialTheme.typography.labelLarge)
            Canvas(Modifier.fillMaxWidth().height(54.dp).padding(2.dp)) {
                val line = 2.dp.toPx()
                val shaded = size.width * comparison.marked / comparison.parts
                drawRect(colors.surface)
                drawRect(colors.primary, size = androidx.compose.ui.geometry.Size(shaded, size.height))
                // Identical hatch spacing keeps the shaded area comparable without color.
                var x = 0f
                while (x < shaded) {
                    drawLine(colors.onPrimary, Offset(x, size.height),
                        Offset(minOf(x + size.height, shaded), maxOf(0f, size.height - (shaded - x))), line)
                    x += 12.dp.toPx()
                }
                for (i in 1 until parts) {
                    val edge = size.width * i / parts
                    drawLine(if (i < marked) colors.onPrimary else colors.onSurface,
                        Offset(edge, 0f), Offset(edge, size.height), if (stacked && i % scale == 0) 3 * line else line)
                }
                drawRect(colors.onSurface, style = Stroke(line))
            }
        }
        Text(description, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        OutlinedButton(onClick = onToggle) {
            Text(if (stacked) "Separar hojas" else "Superponer hojas")
        }
    }
}
