package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
internal fun MochiArcadeSection(
    lessons: Long,
    level: Long,
    profileId: String,
    sessions: SaveableStateHolder = rememberSaveableStateHolder(),
    sharedSpeed: MutableState<Float>? = null
) {
    sessions.SaveableStateProvider(profileId) {
        val speed = sharedSpeed ?: rememberSaveable(profileId) { mutableStateOf(.95f) }
        ArcadeMenu(lessons, level, profileId, speed)
    }
}

@Composable
private fun ArcadeMenu(lessons: Long, level: Long, profileId: String, speed: MutableState<Float>) {
    val reasoning = rememberReasoningGames()
    val memory = rememberMemoryRun()
    val colors = rememberColorRun()
    val expedition = rememberSaveable(profileId, saver = ExpeditionSession.saver) { ExpeditionSession() }
    var game by remember(profileId) { mutableStateOf<MochiArcade.Game?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Arcade de Mochi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Aquí juegas gratis y tu saldo de Koins se mantiene. Desbloquea juegos completando clases o subiendo de nivel.", style = MaterialTheme.typography.bodyMedium)
        val resumable = MochiArcade.Game.entries.filter { item ->
            MochiArcade.unlocked(item, lessons, level) && when (item) {
                MochiArcade.Game.MEMORY -> memory.value.started
                MochiArcade.Game.COLOR_SORT -> colors.value.started
                MochiArcade.Game.EXPEDITION ->
                    MochiExpeditionRules.hasProgress(expedition.stage.intValue, expedition.run.value)
                else -> reasoning[item]?.value?.started == true
            }
        }
        if (resumable.isNotEmpty()) {
            Text("Partidas para reanudar: ${resumable.size}", modifier = Modifier.testTag("arcade_resume_count"))
        }
        MochiArcade.Game.entries.forEach { item ->
            val unlocked = MochiArcade.unlocked(item, lessons, level)
            Surface(
                onClick = { if (unlocked) game = item },
                enabled = unlocked,
                color = if (unlocked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().testTag("arcade_${item.name.lowercase()}")
            ) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (unlocked) Icons.Rounded.SportsEsports else Icons.Rounded.Lock,
                        contentDescription = if (unlocked) "Disponible" else "Por desbloquear", modifier = Modifier.size(28.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.title, fontWeight = FontWeight.Bold)
                        Text(item.description, style = MaterialTheme.typography.bodySmall)
                        val action = when {
                            !unlocked -> item.unlockText
                            item in resumable -> "Reanudar"
                            else -> "Jugar"
                        }
                        Text(action, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        Text("Clases completadas: $lessons · Nivel $level",
            modifier = Modifier.testTag("arcade_learning_progress").semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.labelMedium)
        Text("Sin temporizador, compras ni premios aleatorios.", style = MaterialTheme.typography.bodySmall)
    }
    game?.takeIf { MochiArcade.unlocked(it, lessons, level) }?.let { selected ->
        ArcadeGameDialog(selected, expedition, colors, reasoning, speed, memory) { game = null }
    }
}

@Composable
internal fun ArcadeGameDialog(selected: MochiArcade.Game, expedition: ExpeditionSession, colors: MutableState<ColorRun>,
    reasoning: Map<MochiArcade.Game, MutableState<ReasoningRun>>,
    speed: MutableState<Float>,
    memory: MutableState<MemoryRun> = rememberMemoryRun(), onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(selected.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    TextButton(onClick = onDismiss) {
                        Text("Pausar")
                    }
                }
                when (selected) {
                    MochiArcade.Game.MEMORY -> MemoryArcade(memory, speed)
                    MochiArcade.Game.COLOR_SORT -> ColorSortArcade(colors, speed)
                    MochiArcade.Game.EXPEDITION -> MochiExpeditionArcade(expedition, speed)
                    else -> ReasoningArcade(selected, reasoning.getValue(selected), speed)
                }
                Text("Práctica libre · no cambia notas ni Koins.", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
internal fun rememberMemoryRun() = rememberSaveable(
    stateSaver = androidx.compose.runtime.saveable.Saver<MemoryRun, IntArray>(
        save = { it.save() }, restore = { MemoryRun.restore(it) }
    )
) { mutableStateOf(MemoryRun()) }

@Composable
private fun MemoryArcade(session: MutableState<MemoryRun>, speed: MutableState<Float>) {
    val (deck, first, second, matched) = session.value
    val symbols = listOf("🍎", "🌙", "⭐", "🌻", "🐾", "🎈")
    val names = listOf("Manzana", "Luna", "Estrella", "Girasol", "Huella", "Globo")
    Text("${matched.size / 2} de 6 parejas", style = MaterialTheme.typography.titleMedium)
    LinearProgressIndicator(progress = { matched.size / 12f }, modifier = Modifier.fillMaxWidth())
    NarrationControl(text = memoryBoardSpeech(deck, names, first, second, matched),
        label = "Escuchar tablero", speedState = speed)
    Text("Descubre dos fichas. Si no coinciden, puedes mirarlas antes de ocultarlas.")
    for (row in deck.indices.chunked(3)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEach { index ->
                val visible = index in matched || first == index || second == index
                val solved = index in matched
                Surface(
                    onClick = { session.value = session.value.reveal(index) },
                    enabled = !visible && second < 0,
                    modifier = Modifier.weight(1f).height(56.dp).testTag("memory_tile_$index")
                        .semantics { contentDescription = if (visible) names[deck[index]] + if (solved) ", pareja encontrada" else "" else "Ficha oculta ${index + 1}" },
                    color = if (solved) MaterialTheme.colorScheme.tertiaryContainer else if (visible) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(if (visible) symbols[deck[index]] else "?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    if (second >= 0) OutlinedButton(onClick = { session.value = session.value.hide() }, modifier = Modifier.fillMaxWidth()) { Text("Ocultar fichas") }
    if (matched.size == 12) {
        Text("¡Encontraste todas las parejas!", style = MaterialTheme.typography.titleMedium)
        Button(onClick = { session.value = MemoryRun() }, modifier = Modifier.fillMaxWidth()) { Text("Nueva partida") }
    }
}

@Composable
internal fun rememberReasoningGames() = mapOf(
    MochiArcade.Game.PATTERN to rememberReasoningRun(MochiArcade.Game.PATTERN),
    MochiArcade.Game.LOGIC to rememberReasoningRun(MochiArcade.Game.LOGIC)
)

@Composable
private fun rememberReasoningRun(game: MochiArcade.Game) = rememberSaveable(
    stateSaver = androidx.compose.runtime.saveable.Saver<ReasoningRun, IntArray>(
        save = { it.save() }, restore = { ReasoningRun.restore(game, it) }
    )
) { mutableStateOf(ReasoningRun()) }

@Composable
private fun ReasoningArcade(game: MochiArcade.Game, session: MutableState<ReasoningRun>, speed: MutableState<Float>) {
    val challenges = remember(game) { MochiArcade.challenges(game) }
    val (answers, selected, checked) = session.value
    val index = answers.size
    val correct = session.value.score(challenges)
    if (index >= challenges.size) {
        Text("¡Misión completada!", style = MaterialTheme.typography.headlineSmall)
        val summary = "$correct de ${challenges.size} respuestas correctas. Puedes practicar de nuevo."
        Text(summary)
        NarrationControl(text = summary, label = "Escuchar resultado", speedState = speed)
        Button(onClick = { session.value = ReasoningRun() }, modifier = Modifier.fillMaxWidth()) { Text("Volver a practicar") }
        return
    }
    val q = challenges[index]
    val position = "Reto ${index + 1} de ${challenges.size}"
    Text(position, style = MaterialTheme.typography.labelLarge)
    Text(q.prompt, style = MaterialTheme.typography.titleMedium)
    q.options.forEachIndexed { i, choice ->
        Surface(onClick = { session.value = session.value.copy(selected = i) }, enabled = !checked,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            color = when {
                checked && i == q.answer -> MaterialTheme.colorScheme.tertiaryContainer
                checked && selected == i -> MaterialTheme.colorScheme.errorContainer
                selected == i -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }, modifier = Modifier.fillMaxWidth().testTag("arcade_choice_$i")) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selected == i, onClick = null)
                Text(choice, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
    val explanation = if (checked) q.explanation else null
    if (explanation != null) Text(explanation, style = MaterialTheme.typography.bodyMedium)
    Button(onClick = {
        session.value = session.value.advance()
    }, enabled = selected >= 0, modifier = Modifier.fillMaxWidth().testTag("arcade_check")) {
        Text(if (checked) "Continuar" else "Comprobar")
    }
    NarrationControl(
        text = reasoningSpeech(position, q.prompt, q.options, selected, explanation),
        label = if (checked) "Escuchar explicación" else "Escuchar reto",
        speedState = speed
    )
}
