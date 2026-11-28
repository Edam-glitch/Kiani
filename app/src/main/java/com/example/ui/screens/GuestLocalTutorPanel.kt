package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ai.LocalTutorAnswers
import com.example.data.security.PrivacySanitizer
import com.example.ui.components.LearningRichText

/** Local educational answers only; no account, Firebase, model downloads or remote fallback. */
@Composable
internal fun GuestLocalTutorPanel() {
    var input by remember { mutableStateOf("") }
    var turns by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Tutor Kiani", style = MaterialTheme.typography.titleLarge)
        Text("Consulta conceptos y operaciones sin conexión. Las consultas de esta sesión no se guardan al salir del tutor.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(value = input, onValueChange = { input = it.take(220) },
            label = { Text("¿Qué quieres aprender?") }, modifier = Modifier.fillMaxWidth().testTag("guest_tutor_input"),
            maxLines = 3)
        Button(onClick = {
            val question = PrivacySanitizer.redactPersonalData(input)
            if (question.isNotBlank()) {
                val answer = LocalTutorAnswers.answer(question)
                    ?: "Todavía no tengo una respuesta local para esa consulta. Prueba un concepto concreto o busca en la biblioteca. No se enviará a internet."
                turns = (turns + (question to answer)).takeLast(12)
                input = ""
            }
        }, enabled = input.isNotBlank(), modifier = Modifier.fillMaxWidth().testTag("guest_tutor_send")) {
            Text("Consultar")
        }
        if (turns.isNotEmpty()) TextButton(onClick = { turns = emptyList() }) { Text("Limpiar conversación") }
        turns.asReversed().forEach { (question, answer) ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(question, style = MaterialTheme.typography.titleMedium)
                    LearningRichText(content = answer)
                }
            }
        }
    }
}
