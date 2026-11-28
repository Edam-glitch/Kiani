package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Same offline academic game in both modes; practice only, no official grade or coins. */
@Composable
internal fun LocalTopicArcade() {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Misiones de aprendizaje sin internet", style = MaterialTheme.typography.titleLarge)
        Text("Elige un tema. Supera sus preguntas y repasa los errores. No cambia tus notas.")
        OfflineLearningLibrary.cards.forEach { card ->
            OutlinedButton(onClick = { selected = card.id }, modifier = Modifier.fillMaxWidth().testTag("topic_arcade_${card.id}")) {
                Text(card.title)
            }
        }
    }
    selected?.let { id ->
        val lesson = OfflineLearningLibrary.open(id)
        if (lesson != null) Dialog(onDismissRequest = { selected = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxWidth().padding(12.dp), shape = MaterialTheme.shapes.large) {
                TopicMission(lesson) { selected = null }
            }
        }
    }
}

@Composable
private fun TopicMission(lesson: OfflineLearningLibrary.Lesson, onExit: () -> Unit) {
    var step by rememberSaveable(lesson.card.id) { mutableIntStateOf(0) }
    var points by rememberSaveable(lesson.card.id) { mutableIntStateOf(0) }
    var chosen by rememberSaveable(lesson.card.id,step) { mutableIntStateOf(-1) }
    var hint by rememberSaveable(lesson.card.id,step) { mutableStateOf(false) }
    val size = lesson.questions.size
    Column(Modifier.heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(lesson.card.title, style = MaterialTheme.typography.headlineSmall)
        Text("Estrellas: $points/$size")
        LinearProgressIndicator(progress = { step.coerceAtMost(size).toFloat()/size }, modifier = Modifier.fillMaxWidth())
        if (step >= size) {
            Text(if (points == size) "¡Misión superada!" else "¡Terminaste la práctica!", style = MaterialTheme.typography.titleLarge)
            Text(if (points == size) "Encontraste todas las estrellas." else "Puedes repasar sin perder ningún avance.")
            Button(onClick = { step = 0; points = 0 }, modifier = Modifier.fillMaxWidth()) { Text("Volver a jugar") }
        } else {
            val question = lesson.questions[step]
            Text(question.prompt, style = MaterialTheme.typography.titleMedium)
            if (chosen < 0) TextButton(onClick = { hint = !hint }) { Text(if (hint) "Ocultar ayuda" else "Pista gratuita") }
            if (hint) Text(lesson.example, style = MaterialTheme.typography.bodySmall)
            question.choices.forEachIndexed { index, answer ->
                OutlinedButton(enabled = chosen < 0, onClick = {
                    chosen = index
                    if (index == question.correctIndex) points++
                }, modifier = Modifier.fillMaxWidth().testTag("topic_mission_answer_$index")) { Text(answer) }
            }
            if (chosen >= 0) {
                Text(if (chosen == question.correctIndex) "¡Estrella conseguida!" else "Revisemos la idea.")
                Text(question.explanation)
                Button(onClick = { step++ }, modifier = Modifier.fillMaxWidth()) { Text("Continuar") }
            }
        }
        TextButton(onClick = onExit) { Text("Salir de la misión") }
    }
}
