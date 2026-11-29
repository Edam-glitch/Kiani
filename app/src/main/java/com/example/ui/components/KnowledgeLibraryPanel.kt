package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.KianiKnowledgeBase
import com.example.data.ai.KnowledgeProgress

/** Discovery only: no grades, reward writes, account requirement or model loading. */
@Composable
internal fun KnowledgeLibraryPanel(ownerId: String? = null, preferredApproach: String? = null, subjectApproaches: Map<String, String> = emptyMap(), onGuestEvidence: ((KnowledgeProgress) -> Boolean)? = null) {
    val audioContext = LocalContext.current
    var showRoutes by remember(ownerId) { mutableStateOf(false) }
    if (showRoutes) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = { showRoutes = false }) { Text("Volver a biblioteca") }
            KnowledgeRoutesPanel(ownerId = ownerId, preferredApproach = preferredApproach, subjectApproaches = subjectApproaches, onGuestEvidence = onGuestEvidence)
        }
        return
    }
    var query by remember { mutableStateOf("") }
    var level by remember { mutableStateOf<KianiKnowledgeBase.Level?>(null) }
    var subject by remember { mutableStateOf<String?>(null) }
    var limit by remember(query, level, subject) { mutableIntStateOf(8) }
    val subjects = remember { KianiKnowledgeBase.concepts.map { it.subject }.distinct().sorted() }
    val results = remember(query, level, subject) { KianiKnowledgeBase.search(query, subject, level) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.secondaryContainer) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(32.dp))
                    Text("Biblioteca de conocimientos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Text("Conceptos y ejemplos sin conexión. Contenido inicial, pendiente de revisión docente.", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { KianiUiAudio.play(audioContext, "confirm"); showRoutes = true }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().testTag("knowledge_routes")) { Text("Explorar rutas y ejercicios") }
            }
        }
        OutlinedTextField(value = query, onValueChange = { query = it.take(200) },
            label = { Text("Buscar concepto") }, singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("knowledge_search"))
        Text("Nivel académico", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = level == null, onClick = { level = null }, label = { Text("Todos") })
            KianiKnowledgeBase.Level.entries.forEach { item ->
                FilterChip(selected = level == item, onClick = { level = item }, label = { Text(item.label) })
            }
        }
        Text("Materia", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = subject == null, onClick = { subject = null }, label = { Text("Todas") })
            subjects.forEach { item ->
                FilterChip(selected = subject == item, onClick = { subject = item }, label = { Text(item) })
            }
        }
        Text("${results.size} conceptos", style = MaterialTheme.typography.labelLarge)
        if (results.isEmpty()) Text("No encontramos ese concepto. Prueba otra palabra o cambia los filtros.")
        results.take(limit).forEach { concept ->
            key(concept.id) {
                var expanded by remember { mutableStateOf(false) }
                OutlinedCard(modifier = Modifier.fillMaxWidth().testTag("knowledge_${concept.id}")) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${concept.subject} · ${concept.level.label}", style = MaterialTheme.typography.labelMedium)
                        Text(concept.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = { KianiUiAudio.play(audioContext); expanded = !expanded }) { Text(if (expanded) "Cerrar concepto" else "Leer concepto") }
                        if (expanded) {
                            Text(concept.explanation)
                            Text("Ejemplo", fontWeight = FontWeight.Bold)
                            Text(concept.example)
                            Text(concept.source, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        if (results.size > limit) OutlinedButton(onClick = { limit += 8 }, modifier = Modifier.fillMaxWidth()) {
            Text("Mostrar más")
        }
    }
}
