package com.example.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

private val evidence = listOf(
    "Organizaron una jornada de limpieza" to "La jornada muestra que los vecinos se pusieron de acuerdo",
    "Recogieron residuos" to "Retirar los residuos ayudó a limpiar el barrio",
    "Cuidaron las zonas verdes" to "Cuidar las zonas verdes también mejoró el entorno"
)
private const val inference = "Compraron herramientas"

@Composable
internal fun ReadingEvidence(speed: MutableState<Float>, group: NarrationGroup? = null) {
    var selected by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var checked by rememberSaveable { mutableStateOf(false) }
    Text("¿Qué acciones respaldan la idea principal?", style = MaterialTheme.typography.titleMedium)
    Text("Marca todas las acciones de la lista que aparecen en el texto.")
    val options = remember { evidence.map { it.first }.toMutableList().apply { add(2, inference) } }
    options.forEach { action ->
        FilterChip(selected = action in selected, onClick = {
            checked = false
            selected = if (action in selected) selected - action else selected + action
        }, label = { Text(action) })
    }
    val matches = evidence.filter { it.first in selected }
    val feedback = when {
        inference in selected -> "El texto no dice que compraran herramientas. Distingue lo posible de lo que puedes citar."
        matches.size < evidence.size -> "Te falta una pista. Busca dónde se menciona «${evidence.first { it.first !in selected }.first}»."
        else -> "Los vecinos colaboraron para mejorar el barrio. " + matches.joinToString(". ") { it.second } + "."
    }
    val complete = checked && matches.size == evidence.size && inference !in selected
    OutlinedButton(enabled = selected.isNotEmpty(), onClick = {
        if (complete) selected = emptyList()
        checked = !complete
    }) { Text(if (complete) "Repetir lectura" else "Comprobar evidencias") }
    if (checked) {
        Text(feedback, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        NarrationControl(text = feedback, speedState = speed, label = "Escuchar comentario",
            transcriptLabel = "Leer comentario", tagPrefix = "evidence", group = group, alwaysOfferTranscript = true)
    }
}
