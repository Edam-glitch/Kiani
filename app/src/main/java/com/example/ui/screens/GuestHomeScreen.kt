package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PetStage
import com.example.data.model.VirtualPet
import com.example.data.preferences.GuestProgress
import com.example.ui.components.MochiArcadeSection
import com.example.ui.components.OfflineLearningLibrary
import com.example.ui.components.OfflineLessonReader
import com.example.ui.components.PetAvatarView

/** Separate guest space; does not instantiate authenticated repository, tutor or sync. */
@Composable
internal fun GuestHomeScreen(
    progress: GuestProgress,
    onChange: (GuestProgress) -> Unit,
    onExit: () -> Unit,
    onReset: () -> Unit,
    error: String?
) {
    var tab by rememberSaveable { mutableStateOf("learn") }
    var lesson by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var onlyPending by rememberSaveable { mutableStateOf(false) }
    BackHandler(lesson != null) { lesson = null }
    val pet = VirtualPet(name = "Mochi", hatched = true, stage = PetStage.BEBE.key,
        food = progress.food.toLong(), happiness = progress.happiness.toLong())
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Kiani · Invitado", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Tu espacio sin conexión", style = MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick = onExit, modifier = Modifier.testTag("guest_exit")) { Text("Salir") }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        val activeLesson = lesson
        if (activeLesson != null) {
            TextButton(onClick = { lesson = null }) { Text("Volver a clases") }
            OfflineLessonReader(id = activeLesson, onExit = { lesson = null }, modifier = Modifier.weight(1f),
                onCompleted = { onChange(progress.complete(it)) })
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == "learn", onClick = { tab = "learn" }, label = { Text("Aprender") })
                FilterChip(selected = tab == "pet", onClick = { tab = "pet" }, label = { Text("Mochi y juegos") })
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (tab == "learn") {
                    Text("${progress.completed.size} de ${OfflineLearningLibrary.cards.size} clases completadas",
                        style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(progress = { progress.completed.size.toFloat() / OfflineLearningLibrary.cards.size }, modifier = Modifier.fillMaxWidth())
                    val pending = OfflineLearningLibrary.cards.filterNot { it.id in progress.completed }
                    Button(onClick = { lesson = (pending.ifEmpty { OfflineLearningLibrary.cards }).random().id },
                        modifier = Modifier.fillMaxWidth().testTag("guest_discover")) { Text("Sorpréndeme · aprender algo útil") }
                    FilterChip(selected = onlyPending, onClick = { onlyPending = !onlyPending },
                        label = { Text("Solo pendientes") })
                    val visibleCards = if (onlyPending) pending else OfflineLearningLibrary.cards
                    if (visibleCards.isEmpty()) Text("¡Has completado todas las clases! Puedes repetirlas cuando quieras.")
                    visibleCards.forEach { card ->
                        ElevatedCard(onClick = { lesson = card.id }, modifier = Modifier.fillMaxWidth().testTag("guest_lesson_${card.id}")) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(card.area, style = MaterialTheme.typography.labelMedium)
                                Text(card.title, style = MaterialTheme.typography.titleLarge)
                                Text(card.summary)
                                Text(if (card.id in progress.completed) "Completada · repetir" else "Aprender sin conexión", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                } else {
                    PetAvatarView(pet = pet, size = 104.dp, animateFloat = false, modifier = Modifier.align(Alignment.CenterHorizontally))
                    Text("Felicidad ${progress.happiness}% · Comida ${progress.food}%")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onChange(progress.feed()) }, modifier = Modifier.weight(1f)) { Text("Dar fruta") }
                        Button(onClick = { onChange(progress.play()) }, modifier = Modifier.weight(1f)) { Text("Jugar juntos") }
                    }
                    MochiArcadeSection(lessons = progress.completed.size.toLong(), level = 1L + progress.completed.size)
                }
                Text("Tu progreso se guarda solo en este celular. Si borras los datos de Kiani, desinstalas la aplicación o cambias de celular, perderás tu avance.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("guest_storage_warning"))
                TextButton(onClick = { confirmReset = true }) { Text("Borrar progreso de invitado") }
            }
        }
    }
    if (confirmReset) AlertDialog(onDismissRequest = { confirmReset = false },
        title = { Text("¿Borrar tus avances locales?") },
        text = { Text("Se borrarán las clases completadas y el estado de Mochi. No afecta ninguna cuenta Google.") },
        confirmButton = { TextButton(onClick = { confirmReset = false; lesson = null; onReset() }) { Text("Borrar") } },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancelar") } })
}
