package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

private val organisms = linkedMapOf("plant" to "Planta", "larva" to "Oruga", "bird" to "Ave")
private val transfers = listOf(
    DiagramLink("plant", "larva", "La oruga obtiene energía al comer las hojas de la planta"),
    DiagramLink("larva", "bird", "El ave obtiene energía al comer la oruga")
)

@Composable
internal fun GardenChain(speed: MutableState<Float>, reviewStep: Int? = null, group: NarrationGroup? = null) {
    var selected by rememberSaveable(reviewStep) {
        mutableStateOf(when (reviewStep) {
            1 -> "larva"
            2 -> "bird"
            else -> "plant"
        })
    }
    val role = when (selected) {
        "plant" -> "Productora. Usa la luz solar para fabricar azúcares por fotosíntesis"
        "larva" -> "Consumidora primaria. Se alimenta de la productora"
        else -> "Consumidora secundaria. Se alimenta de la consumidora primaria"
    }
    val presentation = VisualStudyPresentation(
        organisms, transfers, selected, instructions = emptyList(), factor = null, details = if (reviewStep == 2) listOf(role,
            "En cada transferencia parte de la energía se disipa como calor") else listOf(role)
    )
    Text("¿Cómo pasa la energía de un organismo a otro?", style = MaterialTheme.typography.titleMedium)
    Text("Elige un organismo. Las flechas apuntan hacia quien recibe energía.")
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        organisms.forEach { (id, name) ->
            FilterChip(selected = selected == id, onClick = { selected = id }, label = { Text(if (reviewStep == null) name else "Explorar $name") })
            if (presentation.connections.any { it.from == id }) {
                Text("↓", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
    Text(presentation.speech, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    NarrationControl(text = presentation.speech, speedState = speed, label = "Escuchar cadena",
        transcriptLabel = "Leer cadena", tagPrefix = "garden", group = group, alwaysOfferTranscript = true)
}
