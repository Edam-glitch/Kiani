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
internal fun ArepaExample(speed: MutableState<Float>) {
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
    NarrationControl(text = explanation, speedState = speed, label = "Escuchar fracción",
        transcriptLabel = "Leer fracción", tagPrefix = "arepa", alwaysOfferTranscript = true)
}
