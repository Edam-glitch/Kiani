package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.ai.GuestTutorRouter
import com.example.data.ai.LocalAiInstallSection
import com.example.data.ai.createExperimentalLocalTutor
import com.example.data.preferences.GuestProgress
import com.example.data.model.VirtualPet
import com.example.data.preferences.LocalStudyPlan
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.domain.pedagogy.GuestDiagnostic
import com.example.data.security.PrivacySanitizer
import com.example.ui.components.LearningRichText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Local educational answers only. Optional model installation requires a separate user action. */
@Composable
internal fun GuestLocalTutorPanel(progress: GuestProgress, onChange: ((GuestProgress) -> GuestProgress) -> Unit, onTutorResult: ((String,String) -> Boolean)? = null, pet: VirtualPet? = null) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val experimental = remember(context) {
        if (BuildConfig.DEBUG) createExperimentalLocalTutor(context, remoteConfigured = false) else null
    }
    val router = remember(experimental) { GuestTutorRouter(experimental) }
    val currentChange by rememberUpdatedState(onChange)
    val saveResult by rememberUpdatedState(onTutorResult)
    var input by remember { mutableStateOf("") }
    val turns = progress.tutorHistory
    var confirmClear by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                com.example.ui.components.PetAvatarView(pet = pet, size = 56.dp, animateFloat = false)
                Column(Modifier.weight(1f)) {
                    Text("Tutor Kiani", style = MaterialTheme.typography.titleLarge)
                    Text("Disponible sin conexión", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("${progress.koins} Koins", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = true,
            verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        items(turns.asReversed()) { (question, answer) ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(modifier = Modifier.align(Alignment.End).widthIn(max = 320.dp), shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(question, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(14.dp))
                }
                Text("Kiani", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Box(Modifier.fillMaxWidth().padding(14.dp)) { LearningRichText(content = answer) }
                }
            }
        }
            if (turns.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.ui.components.PetAvatarView(pet = pet, size = 96.dp, animateFloat = false)
                    Text("¿Qué descubrimos hoy?", style = MaterialTheme.typography.headlineSmall)
                    Text("Pregunta por un concepto, un ejemplo o tu próxima práctica.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (experimental != null) {
            if ((progress.student.age ?: 0) >= 18) {
                Text("Modelo generativo experimental · solo pruebas privadas de adultos.", style = MaterialTheme.typography.bodySmall)
                LocalAiInstallSection(tutorBusy = busy)
            } else {
                Text("La IA generativa experimental está reservada a pruebas privadas de adultos. Puedes seguir usando el tutor educativo local.", style = MaterialTheme.typography.bodySmall)
            }
        }
                }
            }
        }
        HorizontalDivider()
        if (!busy) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(onClick = { com.example.ui.components.KianiUiAudio.play(context); input = "¿Qué estudio hoy?" }, label = { Text("Plan de estudio") })
            if (turns.isNotEmpty()) {
                AssistChip(onClick = { com.example.ui.components.KianiUiAudio.play(context); input = "Dame un ejemplo" }, label = { Text("Ejemplo") })
                AssistChip(onClick = { com.example.ui.components.KianiUiAudio.play(context); input = "Dame un ejercicio" }, label = { Text("Practicar") })
                AssistChip(onClick = { com.example.ui.components.KianiUiAudio.play(context); input = "Explícalo de nuevo" }, label = { Text("Repasar") })
            }
        }
        if (busy) {
            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            TextButton(onClick = { job?.cancel() }) { Text("Cancelar consulta") }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (turns.isNotEmpty()) TextButton(enabled = !busy, onClick = { confirmClear = true }) { Text("Borrar historial") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(value = input, onValueChange = { input = it.take(220) },
            enabled = !busy, label = { Text("¿Qué quieres aprender?") },
            modifier = Modifier.weight(1f).testTag("guest_tutor_input"), maxLines = 3)
        FilledIconButton(onClick = {
            if (!busy) {
                val question = PrivacySanitizer.redactPersonalData(input)
                if (question.isNotBlank()) {
                    com.example.ui.components.KianiUiAudio.play(context, "confirm")
                    busy = true
                    error = null
                    val age = progress.student.age
                    val history = turns
                    val approach = GuestDiagnostic.recommendation(progress.diagnosticAnswers)?.primaryApproach
                    job = scope.launch {
                        try {
                            val answer = withContext(Dispatchers.Default) { LocalStudyPlan.tutorAnswer(progress,question) ?: router.answer(age, history, question, approach) }
                            val saver = saveResult
                            if (saver != null) {
                                if (saver(question,answer)) input = ""
                                else error = "No pudimos guardar la consulta. Reintenta sin perder tu pregunta."
                            } else {
                                currentChange { it.recordTutor(question, answer) }
                                input = ""
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            error = "No se pudo completar la consulta local. Puedes reintentar; no se enviará a internet."
                        } finally {
                            busy = false
                        }
                    }
                }
            }
        }, enabled = !busy && input.isNotBlank(), modifier = Modifier.size(56.dp).testTag("guest_tutor_send")) {
            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = if (busy) "Preparando respuesta" else "Consultar")
        }
        }
    }

    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false },
        title = { Text("¿Borrar el historial del tutor?") },
        text = { Text("Se eliminarán las consultas guardadas en este dispositivo.") },
        confirmButton = { TextButton(onClick = { confirmClear = false; currentChange { it.copy(tutorHistory = emptyList()) } }) { Text("Borrar") } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancelar") } })
}
