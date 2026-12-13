package com.example.ui.pedagogy.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.pedagogy.profile.ProfileEvent.Command.*

@Composable
internal fun ResultContent(report: StudentReport, reduced: Boolean, send: (ProfileEvent) -> Unit) {
    Title("Tu perfil educativo")
    Speech(Guide.CELEBRATE, report.summary, reduced)
    Text("Este perfil refleja tu último recorrido. Puede cambiar contigo.",
        style = MaterialTheme.typography.bodyLarge)
    Text("Abre una sección o explora las ideas de práctica más abajo.",
        style = MaterialTheme.typography.bodyMedium)
    var open by remember(report) { mutableIntStateOf(-1) }
    BackHandler(enabled = open != -1) { open = -1 }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        report.sections.forEachIndexed { index, section ->
            Details(section.title, "section-$index", open == index, { open = if (open == index) -1 else index }) {
                section.lines.forEach { Text(it) }
            }
        }
    }
    if (report.ideas.isNotEmpty()) {
        Text("Ideas para practicar", Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Ideas(report.ideas)
    }
    if (report.practice.isNotEmpty()) {
        Details("Repasar con ejemplos", "practice", open == -2, { open = if (open == -2) -1 else -2 }) {
            var number by remember { mutableIntStateOf(0) }
            val example = report.practice[number]
            Text("El recorrido terminó. Este repaso no cambia tu perfil.")
            Column(Modifier.testTag("explanation").semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(example.question, style = MaterialTheme.typography.titleMedium)
                Text("Respuesta correcta · ${example.solution}", fontWeight = FontWeight.Bold)
                Text(example.explanation)
            }
            if (report.practice.size > 1) {
                Secondary("Ver otro ejemplo", "another") { number = (number + 1) % report.practice.size }
            }
        }
    }
    report.changes?.let { changes ->
        Details("Comparar mis recorridos", "compare", open == report.sections.size,
            { open = if (open == report.sections.size) -1 else report.sections.size }) {
            Text("Compara tus propios ejemplos. Una sola respuesta no demuestra progreso.")
            changes.forEach { Text(it) }
        }
    }
    Primary("Ir a Inicio", "exit") { send(EXIT) }
    if (report.canRepeat) {
        Text("Repetir es opcional. Tu perfil actual se conserva hasta que confirmes el siguiente.",
            style = MaterialTheme.typography.bodyMedium)
        Secondary("Hacer otro recorrido", "repeat") { send(REPEAT) }
    }
}

@Composable
private fun Ideas(ideas: List<StudyIdea>) {
    var index by remember { mutableIntStateOf(0) }
    var why by remember(index) { mutableStateOf(false) }
    val idea = ideas[index]
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Idea ${index + 1} de ${ideas.size}", style = MaterialTheme.typography.labelLarge)
            Text(idea.activity, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleMedium)
            TextButton({ why = !why }, Modifier.heightIn(min = 48.dp).testTag("why")
                .semantics { stateDescription = if (why) "Abierto" else "Cerrado" },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer)) {
                Text(if (why) "Ocultar motivo" else "¿Por qué esta idea?")
            }
            if (why) {
                Text(idea.reason, Modifier.testTag("reason").semantics { liveRegion = LiveRegionMode.Polite })
                Text(idea.source, style = MaterialTheme.typography.bodySmall)
            }
            if (ideas.size > 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton({ index = (index - 1).coerceAtLeast(0) }, Modifier.size(48.dp).testTag("prev-idea"), enabled = index > 0) {
                    Icon(Icons.Rounded.ChevronLeft, "Idea anterior")
                }
                IconButton({ index = (index + 1).coerceAtMost(ideas.lastIndex) }, Modifier.size(48.dp).testTag("next-idea"), enabled = index < ideas.lastIndex) {
                    Icon(Icons.Rounded.ChevronRight, "Idea siguiente")
                }
            }
        }
    }
}

@Composable
private fun Details(
    label: String,
    tag: String,
    expanded: Boolean,
    toggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface) {
        Column {
            Row(Modifier.fillMaxWidth().testTag(tag).clickable(role = Role.Button, onClick = toggle)
                .semantics { stateDescription = if (expanded) "Abierto" else "Cerrado" }
                .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
            }
            if (expanded) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        }
    }
}
