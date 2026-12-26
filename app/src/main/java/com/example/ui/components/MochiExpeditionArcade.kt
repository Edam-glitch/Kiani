package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

import androidx.compose.runtime.saveable.Saver
internal class ExpeditionSession {
    val stage = mutableIntStateOf(0)
    val run = mutableStateOf(MochiExpeditionRules.Run())
    val review = mutableStateOf(false)
    val answer = mutableIntStateOf(-1)

    companion object {
        val saver = Saver<ExpeditionSession, IntArray>(
            save = {
                MochiExpeditionRules.Checkpoint(it.stage.intValue, it.run.value,
                    it.review.value, it.answer.intValue).encode()
            },
            restore = { data ->
                MochiExpeditionRules.decode(data)?.let { saved ->
                    ExpeditionSession().apply {
                        stage.intValue = saved.stage
                        run.value = saved.run
                        review.value = saved.review
                        answer.intValue = saved.answer
                    }
                }
            }
        )
    }

    fun startMap(index: Int) {
        stage.intValue = index
        run.value = MochiExpeditionRules.Run()
        review.value = false
        answer.intValue = -1
    }
}

@Composable
internal fun MochiExpeditionArcade(session: ExpeditionSession, speed: androidx.compose.runtime.MutableState<Float>) {
    var stage by session.stage
    val map = MochiExpeditionRules.maps[stage]
    var run by session.run
    var review by session.review
    var answer by session.answer
    val won = MochiExpeditionRules.won(map, run)
    Text("Exploración ${stage + 1} de 3", style = MaterialTheme.typography.titleMedium)
    Text("Vidas de partida: " + "♥ ".repeat(run.lives) + "♡ ".repeat(3-run.lives), modifier = Modifier.testTag("expedition_lives"))
    LinearProgressIndicator(progress = { run.collected.size / map.stars.size.toFloat() }, modifier = Modifier.fillMaxWidth())
    Text("Recoge tres estrellas y llega al portal. Toca una casilla vecina; las rocas con espinas cuestan un corazón.")
    for (row in (0 until 25).chunked(5)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row.forEach { index ->
                val here = run.position == index
                val hazard = index in map.hazards
                val star = index in map.stars && index !in run.collected
                val exit = index == MochiExpeditionRules.EXIT
                val nearby = MochiExpeditionRules.adjacent(run.position, index)
                val label = when { here -> "Mochi"; hazard -> "Obstáculo"; star -> "Estrella"; exit -> "Portal"; else -> "Camino" }
                Surface(onClick = { run = MochiExpeditionRules.step(map, run, index) },
                    enabled = nearby && run.lives > 0 && !won,
                    shape = RoundedCornerShape(9.dp),
                    color = when {
                        here -> MaterialTheme.colorScheme.primaryContainer
                        hazard -> MaterialTheme.colorScheme.errorContainer
                        star -> MaterialTheme.colorScheme.tertiaryContainer
                        exit -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = if (nearby) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier.weight(1f).height(46.dp).testTag("expedition_tile_$index")
                        .semantics { contentDescription = "$label, fila ${index/5+1}, columna ${index%5+1}" }) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(when { here -> "🐾"; hazard -> "✹"; star -> "★"; exit -> "◎"; else -> "·" },
                            style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
    if (!review) NarrationControl(text = expeditionSpeech(stage, run), label = "Escuchar mapa", speedState = speed)
    when {
        won -> {
            Text(if(stage == 2) "¡Expedición completada!" else "¡Encontraste el portal!", style = MaterialTheme.typography.titleMedium)
            if(stage < 2) Button(onClick = { session.startMap(stage + 1) }, modifier = Modifier.fillMaxWidth()) { Text("Explorar nuevo mapa") }
            else OutlinedButton(onClick = { session.startMap(0) }, modifier = Modifier.fillMaxWidth()) { Text("Volver al primer mapa") }
        }
        run.lives == 0 -> {
            Text("Pausa de exploración", style = MaterialTheme.typography.titleLarge)
            Text("Puedes recuperar tus corazones con un reto de aprendizaje o comenzar de nuevo gratis.")
            if(!review) Button(onClick = { review = true }, modifier = Modifier.fillMaxWidth()) { Text("Aprender y recuperar vidas") }
            else {
                val q = requireNotNull(OfflineLearningLibrary.open("ecosystem")).questions[stage]
                q.passage?.let { Text(it, modifier = Modifier.testTag("expedition_passage")) }
                Text(q.prompt, style = MaterialTheme.typography.titleMedium)
                NarrationControl(
                    text = q.speech(checked = answer >= 0),
                    speedState = speed,
                    label = if (answer < 0) "Escuchar reto" else "Escuchar explicación"
                )
                q.choices.forEachIndexed { i, choice ->
                    OutlinedButton(onClick = { answer = i }, modifier = Modifier.fillMaxWidth()) { Text(choice) }
                }
                if(answer >= 0) {
                    Text(if (answer == q.correctIndex) "¡Bien hecho!" else "Revisa la explicación y vuelve a elegir.")
                    Text(q.explanation)
                    if(answer == q.correctIndex) Button(onClick = {
                        run = MochiExpeditionRules.restore(run); review = false; answer = -1
                    }, modifier = Modifier.fillMaxWidth()) { Text("Recuperar 3 vidas") }
                }
            }
            OutlinedButton(onClick = { session.startMap(stage) }, modifier = Modifier.fillMaxWidth()) { Text("Reiniciar gratis") }
        }
    }
}
