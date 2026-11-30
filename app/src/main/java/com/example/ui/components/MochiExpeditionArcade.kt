package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import org.json.JSONObject
import org.json.JSONArray
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun MochiExpeditionArcade(onVictory: () -> Unit = {}, initial: JSONObject? = null, save: ((JSONObject) -> Unit)? = null) {
    val restoredStage = initial?.optInt("stage",0)?.takeIf { it in MochiExpeditionRules.maps.indices } ?: 0
    val restoredRun = remember(initial) { runCatching {
        val data = requireNotNull(initial).getJSONArray("run")
        require(data.length() in 2..5)
        MochiExpeditionRules.decode(MochiExpeditionRules.maps[restoredStage],IntArray(data.length()) { data.getInt(it) })
    }.getOrNull() }
    var stage by rememberSaveable { mutableIntStateOf(restoredStage) }
    var useSaved by rememberSaveable { mutableStateOf(true) }
    val map = MochiExpeditionRules.maps[stage]
    val finalStage = MochiExpeditionRules.maps.lastIndex
    val runSaver = remember(stage) {
        Saver<MochiExpeditionRules.Run, IntArray>(
            save = { MochiExpeditionRules.encode(it) },
            restore = { MochiExpeditionRules.decode(map,it) }
        )
    }
    var run by rememberSaveable(stage, stateSaver = runSaver) { mutableStateOf(if (useSaved && stage == restoredStage) restoredRun ?: MochiExpeditionRules.Run() else MochiExpeditionRules.Run()) }
    var review by rememberSaveable(stage) { mutableStateOf(false) }
    var answer by rememberSaveable(stage) { mutableIntStateOf(-1) }
    val won = MochiExpeditionRules.won(map, run)
    Text("Exploración ${stage + 1} de ${MochiExpeditionRules.maps.size}", style = MaterialTheme.typography.titleMedium)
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
    if (save != null) TextButton(onClick = { save(JSONObject().put("stage",stage).put("run",JSONArray(MochiExpeditionRules.encode(run).toList()))) }, modifier = Modifier.fillMaxWidth()) { Text("Guardar partida") }
    when {
        won -> {
            // Keep the original three-map achievement; extra maps are optional and never revoke it.
            if (stage >= 2) LaunchedEffect(stage) { onVictory() }
            Text(when (stage) {
                finalStage -> "¡Superaste todos los mapas!"
                2 -> "¡Expedición principal completada! Desbloqueaste mapas extra."
                else -> "¡Encontraste el portal!"
            }, style = MaterialTheme.typography.titleMedium)
            if(stage < finalStage) Button(onClick = { useSaved = false; stage++ }, modifier = Modifier.fillMaxWidth()) { Text(if (stage == 2) "Explorar mapas extra" else "Explorar nuevo mapa") }
            else OutlinedButton(onClick = { useSaved = false; run = MochiExpeditionRules.Run(); review = false; answer = -1; stage = 0 }, modifier = Modifier.fillMaxWidth()) { Text("Volver al primer mapa") }
        }
        run.lives == 0 -> {
            Text("Pausa de exploración", style = MaterialTheme.typography.titleLarge)
            Text("Puedes recuperar tus corazones con un reto de aprendizaje o comenzar de nuevo gratis.")
            if(!review) Button(onClick = { review = true }, modifier = Modifier.fillMaxWidth()) { Text("Aprender y recuperar vidas") }
            else {
                val lesson = requireNotNull(OfflineLearningLibrary.open(if (stage < 3) "ecosystem" else "matter-changes"))
                val q = lesson.questions[stage % lesson.questions.size]
                Text(q.prompt, style = MaterialTheme.typography.titleMedium)
                q.choices.forEachIndexed { i, choice ->
                    OutlinedButton(onClick = { answer = i }, modifier = Modifier.fillMaxWidth()) { Text(choice) }
                }
                if(answer >= 0) {
                    Text(q.explanation)
                    if(answer == q.correctIndex) Button(onClick = {
                        run = MochiExpeditionRules.restore(run); review = false; answer = -1
                    }, modifier = Modifier.fillMaxWidth()) { Text("Recuperar 3 vidas") }
                }
            }
            OutlinedButton(onClick = { useSaved = false; run = MochiExpeditionRules.Run(); review = false; answer = -1 }, modifier = Modifier.fillMaxWidth()) { Text("Reiniciar gratis") }
        }
    }
}
