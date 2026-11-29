package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TopicDiscoveryCard(userId: String, age: Long, existingTitles: List<String>,
                                generating: Boolean, onChoose: (String) -> Unit) {
    var chosen by rememberSaveable(userId) { mutableStateOf(arrayListOf<String>()) }
    var useHistory by rememberSaveable(userId) { mutableStateOf(false) }
    var settings by rememberSaveable(userId) { mutableStateOf(false) }
    var suggestionId by rememberSaveable(userId) { mutableStateOf<String?>(null) }
    val explicit = TopicDiscovery.Interest.entries.filter { it.name in chosen }.toSet()
    val preferences = explicit + if (useHistory) TopicDiscovery.interestsFromTitles(existingTitles) else emptySet()
    val suggestion = TopicDiscovery.topics.firstOrNull { it.id == suggestionId && age >= it.minimumAge }
    MentiCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Descubre algo útil", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text("Ideas para tu vida, tus estudios y tus proyectos. Tú eliges qué aprender.")
            suggestion?.let { item ->
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(item.interest.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(item.purpose, style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = { onChoose(item.title) }, shapes = ButtonDefaults.shapes(), enabled = !generating,
                            modifier = Modifier.fillMaxWidth().testTag("discovery_choose")) { Text("Añadir a mi ruta") }
                    }
                }
            }
            OutlinedButton(onClick = {
                suggestionId = TopicDiscovery.suggest(age, preferences, existingTitles, suggestionId)?.id
            }, modifier = Modifier.fillMaxWidth().testTag("discovery_random")) {
                Text(if (suggestion == null) "Sorpréndeme" else "Otra idea")
            }
            TextButton(onClick = { settings = !settings }, modifier = Modifier.testTag("discovery_interests")) {
                Text(if (settings) "Cerrar intereses" else "Personalizar mis intereses")
            }
            if (settings) {
                Text("Opcional. Puedes cambiar o borrar tus elecciones. Se guardan solo en el estado local de esta pantalla, sin rastreo externo.", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TopicDiscovery.Interest.entries.forEach { interest ->
                        FilterChip(selected = interest.name in chosen,
                            onClick = {
                                chosen = ArrayList(if (interest.name in chosen) chosen.filterNot { it == interest.name } else chosen + interest.name)
                            }, label = { Text(interest.label) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Sugerir según los temas de mi ruta", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = useHistory, onCheckedChange = { useHistory = it })
                }
                TextButton(onClick = { chosen = arrayListOf(); useHistory = false; suggestionId = null }) {
                    Text("Borrar preferencias")
                }
            }
        }
    }
}
