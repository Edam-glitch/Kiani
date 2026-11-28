package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ai.LocalTutorAnswers
import com.example.data.preferences.GuestProgress
import com.example.data.security.PrivacySanitizer
import com.example.ui.components.LearningRichText

/** Local educational answers only; no account, Firebase, model downloads or remote fallback. */
@Composable
internal fun GuestLocalTutorPanel(progress: GuestProgress, onChange: ((GuestProgress) -> GuestProgress) -> Unit) {
    var input by remember { mutableStateOf("") }
    val turns = progress.tutorHistory
    var confirmClear by remember { mutableStateOf(false) }
    LaunchedEffect(turns) {
        if (turns.lastOrNull()?.question == PrivacySanitizer.redactPersonalData(input)) input = ""
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Tutor Kiani", style = MaterialTheme.typography.titleLarge)
        Text("Consulta conceptos y operaciones sin conexión. Las últimas 12 consultas se guardan únicamente en este celular.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(value = input, onValueChange = { input = it.take(220) },
            label = { Text("¿Qué quieres aprender?") }, modifier = Modifier.fillMaxWidth().testTag("guest_tutor_input"),
            maxLines = 3)
        Button(onClick = {
            val question = PrivacySanitizer.redactPersonalData(input)
            if (question.isNotBlank()) {
                val answer = LocalTutorAnswers.answer(question)
                    ?: "Todavía no tengo una respuesta local para esa consulta. Prueba un concepto concreto o busca en la biblioteca. No se enviará a internet."
                onChange { it.recordTutor(question, answer) }
            }
        }, enabled = input.isNotBlank(), modifier = Modifier.fillMaxWidth().testTag("guest_tutor_send")) {
            Text("Consultar")
        }
        if (turns.isNotEmpty()) TextButton(onClick = { confirmClear = true }) { Text("Borrar historial") }
        turns.asReversed().forEach { (question, answer) ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(question, style = MaterialTheme.typography.titleMedium)
                    LearningRichText(content = answer)
                }
            }
        }
    }
    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false },
        title = { Text("¿Borrar el historial del tutor?") },
        text = { Text("Se eliminarán las consultas guardadas en este dispositivo.") },
        confirmButton = { TextButton(onClick = { confirmClear = false; onChange { it.copy(tutorHistory = emptyList()) } }) { Text("Borrar") } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancelar") } })
}
