package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.KianiKnowledgeBase
import com.example.data.ai.KnowledgePractice

/** Formative practice only: no official grades, reward writes, timers or political profiling. */
@Composable
internal fun KnowledgeRoutesPanel() {
    var active by remember { mutableStateOf<KnowledgePractice.Route?>(null) }
    var step by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(-1) }
    var checked by remember { mutableStateOf(false) }
    var answers by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val route = active
    fun reset() { step = 0; selected = -1; checked = false; answers = emptyMap() }
    if (route == null) {
        Text("Rutas de aprendizaje", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Lee, practica y repasa. Las actividades son formativas y no afectan tus notas ni Koins.")
        KnowledgePractice.routes.forEach { item ->
            OutlinedButton(onClick = { reset(); active = item },
                modifier = Modifier.fillMaxWidth().testTag("route_${item.id}")) {
                Text("${item.title} · ${item.steps.size} retos")
            }
        }
    } else {
        TextButton(onClick = { active = null; reset() }) { Text("Volver a rutas") }
        Text(route.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (step >= route.steps.size) {
            val result = KnowledgePractice.evaluate(route, answers)
            if (result == null) {
                Text("No se pudo completar la práctica. Inténtalo nuevamente.")
            } else {
                Text("${result.correct} de ${result.total} respuestas correctas", style = MaterialTheme.typography.headlineSmall)
                Text(if (result.reviewIds.isEmpty()) "¡Completaste todos los retos!" else "Estos conceptos merecen otro repaso:")
                result.reviewIds.forEach { id ->
                    KianiKnowledgeBase.concepts.firstOrNull { it.id == id }?.let { concept ->
                        Text(concept.title, fontWeight = FontWeight.Bold)
                        Text(concept.explanation)
                    }
                }
            }
            Button(onClick = { reset() }, modifier = Modifier.fillMaxWidth()) { Text("Volver a practicar") }
        } else {
            val id = route.steps[step]
            val concept = KianiKnowledgeBase.concepts.firstOrNull { it.id == id }
            val exercise = KnowledgePractice.exercise(id)
            if (concept == null || exercise == null) {
                Text("Este contenido no está disponible.")
            } else {
                LinearProgressIndicator(progress = { step.toFloat() / route.steps.size }, modifier = Modifier.fillMaxWidth())
                Text("Reto ${step + 1} de ${route.steps.size}")
                Text(concept.title, fontWeight = FontWeight.Bold)
                Text(concept.explanation)
                Text("Ejemplo: ${concept.example}")
                Text(concept.source, style = MaterialTheme.typography.bodySmall)
                Text(exercise.prompt, style = MaterialTheme.typography.titleMedium)
                exercise.options.forEachIndexed { i, option ->
                    OutlinedButton(onClick = { selected = i }, enabled = !checked,
                        modifier = Modifier.fillMaxWidth().testTag("route_option_$i")) {
                        RadioButton(selected = selected == i, onClick = null)
                        Text(option, modifier = Modifier.weight(1f))
                    }
                }
                if (checked) {
                    Text(if (exercise.isCorrect(selected)) "¡Correcto!" else "Revisemos la idea")
                    Text(exercise.feedback)
                }
                Button(onClick = {
                    if (checked) { step++; selected = -1; checked = false }
                    else { answers = answers + (id to selected); checked = true }
                }, enabled = checked || selected in exercise.options.indices,
                    modifier = Modifier.fillMaxWidth().testTag("route_next")) {
                    Text(if (checked) "Continuar" else "Comprobar")
                }
            }
        }
    }
}
