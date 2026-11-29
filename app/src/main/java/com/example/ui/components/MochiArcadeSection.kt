package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import com.example.data.preferences.LocalArcadeAchievements
import com.example.data.preferences.LocalArcadeCheckpoints
import org.json.JSONObject
import org.json.JSONArray
import com.example.data.preferences.LocalProfileScope
import com.example.data.model.VirtualPet
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
internal fun MochiArcadeSection(lessons: Long, level: Long, profileId: String? = null, guest: Boolean = false, pet: VirtualPet? = null) {
    val context = LocalContext.current
    val scope = remember(profileId,guest) { if (guest) LocalProfileScope.Guest else profileId?.takeIf { it.isNotBlank() }?.let { LocalProfileScope.Google(it) } }
    val store = remember(context,scope) { scope?.let { LocalArcadeAchievements(context,it) } }
    val checkpoints = remember(context,scope) { scope?.let { LocalArcadeCheckpoints(context,it) } }
    var loadedAchievements by remember(store) { mutableStateOf(store?.load()) }
    val earned = loadedAchievements?.getOrNull().orEmpty()
    var pending by remember(store) { mutableStateOf<String?>(null) }
    var replay by remember { mutableIntStateOf(0) }
    fun record(id: String) {
        val result = store?.record(id) ?: return
        if (result.isSuccess) {
            if (id !in earned) KianiUiAudio.play(context, "celebrate")
            loadedAchievements = result; pending = null
        } else pending = id
    }
    var game by rememberSaveable(profileId, guest) { mutableStateOf<MochiArcade.Game?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(42.dp))
                Column(Modifier.weight(1f)) {
                    Text("Arcade de Mochi", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Juega a tu ritmo. Los retos se abren con tus estudios.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (store != null) {
            if (loadedAchievements?.isFailure == true) {
                Text("No pudimos leer tus logros. Tu progreso no se ha borrado.", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { loadedAchievements = store.load() }) { Text("Reintentar lectura") }
            } else {
                val total = MochiArcade.goalIds.size
                Text("Meta: supera los $total juegos · ${earned.size}/$total", fontWeight = FontWeight.Bold)
                LinearWavyProgressIndicator(progress = { earned.size.toFloat() / total.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
            }
            if (MochiArcade.championUnlocked(earned) && pet != null) {
                Text("Emote de meta desbloqueado: Salto de campeón")
                PetAvatarView(pet = pet, size = 96.dp, animateFloat = false, previewEmoteId = if (replay > 0) "v2_emote_17" else null, previewReplay = replay)
                com.example.ui.components.KianiActionButton(onClick = { replay++; KianiUiAudio.play(context, "celebrate") }) { Text("Celebrar mi meta") }
            }
            pending?.let { id -> Text("No se pudo guardar tu logro.", color = MaterialTheme.colorScheme.error); TextButton(onClick = { record(id) }) { Text("Reintentar") } }
        }
        Text("Elige un juego", style = MaterialTheme.typography.titleLarge)
        MochiArcade.Game.entries.forEach { item ->
            val unlocked = MochiArcade.unlocked(item, lessons, level)
            val canOpen = unlocked && pending == null && loadedAchievements?.isFailure != true
            val achieved = item.name.lowercase(java.util.Locale.ROOT) in earned
            Surface(
                onClick = { if (canOpen) { KianiUiAudio.play(context, "confirm"); game = item } },
                enabled = canOpen,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().testTag("arcade_${item.name.lowercase()}")
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = MaterialTheme.shapes.medium, color = if (unlocked)
                        MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant) {
                        Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                            ArcadePreview(item.name, unlocked, Modifier.fillMaxSize())
                            if (!unlocked) Icon(Icons.Rounded.Lock, contentDescription = "Por desbloquear",
                                modifier = Modifier.size(28.dp))
                        }
                    }
                    Text(item.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(item.description, style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (achieved) "Meta superada" else if (unlocked) "Jugar sin internet" else item.unlockText,
                            style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        if (canOpen) Icon(Icons.Rounded.PlayArrow, contentDescription = "Jugar")
                    }
                }
            }
        }
        Text("Clases completadas: $lessons · Nivel $level", style = MaterialTheme.typography.labelMedium)
        Text("Sin temporizador, compras ni premios aleatorios.", style = MaterialTheme.typography.bodySmall)
    }
    game?.let { selected ->
        val id = selected.name.lowercase(java.util.Locale.ROOT)
        var loaded by remember(checkpoints,selected) { mutableStateOf(checkpoints?.load(id)) }
        var saveMessage by remember(checkpoints,selected) { mutableStateOf<String?>(null) }
        val save: ((JSONObject) -> Unit)? = checkpoints?.let { store -> { state ->
            saveMessage = if (store.save(id,state).isSuccess) "Partida guardada en este dispositivo." else "No se pudo guardar. Intenta de nuevo."
        } }
        Dialog(onDismissRequest = { game = null }) {
            Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(selected.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        TextButton(onClick = { game = null }) { Text("Salir") }
                    }
                    val onVictory = { record(selected.name.lowercase(java.util.Locale.ROOT)) }
                    if (loaded?.isFailure == true) {
                        Text("No pudimos leer la partida guardada. No se reemplazará por una partida vacía.", color = MaterialTheme.colorScheme.error)
                        OutlinedButton(onClick = { loaded = checkpoints?.load(id) }) { Text("Reintentar lectura") }
                    } else when (selected) {
                        MochiArcade.Game.MEMORY -> MemoryArcade(onVictory,loaded?.getOrNull(),save)
                        MochiArcade.Game.COLOR_SORT -> ColorSortArcade(onVictory,loaded?.getOrNull(),save)
                        MochiArcade.Game.EXPEDITION -> MochiExpeditionArcade(onVictory,loaded?.getOrNull(),save)
                        else -> ReasoningArcade(selected,onVictory,loaded?.getOrNull(),save)
                    }
                    saveMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    Text("Práctica libre · no cambia notas ni Koins.", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun MemoryArcade(onVictory: () -> Unit, initial: JSONObject?, save: ((JSONObject) -> Unit)?) {
    val restoredDeck = remember(initial) { runCatching {
        val a = requireNotNull(initial).getJSONArray("deck")
        require(a.length() == 12)
        IntArray(12) { a.getInt(it) }.also { require(it.sorted() == (0..5).flatMap { n -> listOf(n,n) }) }
    }.getOrNull() }
    val restoredMask = remember(initial,restoredDeck) { runCatching {
        val deck = requireNotNull(restoredDeck)
        val mask = requireNotNull(initial).getInt("matched")
        require(mask in 0..4095)
        require((0..5).all { n -> deck.indices.count { deck[it] == n && mask and (1 shl it) != 0 } in setOf(0,2) })
        mask
    }.getOrDefault(0) }
    var round by rememberSaveable { mutableIntStateOf(0) }
    val deck = rememberSaveable(round) { if (round == 0) restoredDeck ?: MochiArcade.deck().toIntArray() else MochiArcade.deck().toIntArray() }
    var first by rememberSaveable(round) { mutableIntStateOf(-1) }
    var second by rememberSaveable(round) { mutableIntStateOf(-1) }
    var matchedMask by rememberSaveable(round) { mutableIntStateOf(if (round == 0) restoredMask else 0) }
    val matched = deck.indices.filter { matchedMask and (1 shl it) != 0 }.toSet()
    val symbols = listOf("🍎", "🌙", "⭐", "🌻", "🐾", "🎈")
    val names = listOf("Manzana", "Luna", "Estrella", "Girasol", "Huella", "Globo")
    Text("${matched.size / 2} de 6 parejas", style = MaterialTheme.typography.titleMedium)
    LinearProgressIndicator(progress = { matched.size / 12f }, modifier = Modifier.fillMaxWidth())
    Text("Descubre dos fichas. Si no coinciden, puedes mirarlas antes de ocultarlas.")
    for (row in deck.indices.chunked(3)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEach { index ->
                val visible = index in matched || first == index || second == index
                val solved = index in matched
                Surface(
                    onClick = {
                        if (first < 0) first = index
                        else {
                            second = index
                            if (deck[first] == deck[second]) {
                                matchedMask = matchedMask or (1 shl first) or (1 shl second)
                                first = -1
                                second = -1
                            }
                        }
                    },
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
    if (save != null) TextButton(onClick = { save(JSONObject().put("deck",JSONArray(deck.toList())).put("matched",matchedMask)) }, modifier = Modifier.fillMaxWidth()) { Text("Guardar partida") }
    if (second >= 0) OutlinedButton(onClick = { first = -1; second = -1 }, modifier = Modifier.fillMaxWidth()) { Text("Ocultar fichas") }
    if (matched.size == 12) {
        LaunchedEffect(round) { onVictory() }
        Text("¡Encontraste todas las parejas!", style = MaterialTheme.typography.titleMedium)
        Button(onClick = { round++ }, modifier = Modifier.fillMaxWidth()) { Text("Nueva partida") }
    }
}

@Composable
private fun ReasoningArcade(game: MochiArcade.Game, onVictory: () -> Unit, initial: JSONObject?, save: ((JSONObject) -> Unit)?) {
    val challenges = remember(game) { MochiArcade.challenges(game) }
    val restoredIndex = initial?.optInt("index",0)?.takeIf { it in 0..challenges.size } ?: 0
    var index by rememberSaveable(game) { mutableIntStateOf(restoredIndex) }
    var selected by rememberSaveable(game, index) { mutableIntStateOf(-1) }
    var checked by rememberSaveable(game, index) { mutableStateOf(false) }
    var correct by rememberSaveable(game) { mutableIntStateOf(initial?.optInt("correct",0)?.takeIf { it in 0..restoredIndex } ?: 0) }
    if (save != null) TextButton(onClick = {
        save(JSONObject().put("index",index + if (checked && index < challenges.size) 1 else 0).put("correct",correct))
    }, modifier = Modifier.fillMaxWidth()) { Text("Guardar partida") }
    if (index >= challenges.size) {
        if (correct == challenges.size) LaunchedEffect(game, index) { onVictory() }
        Text("¡Misión completada!", style = MaterialTheme.typography.headlineSmall)
        Text("$correct de ${challenges.size} respuestas correctas. Puedes practicar de nuevo.")
        Button(onClick = { correct = 0; index = 0 }, modifier = Modifier.fillMaxWidth()) { Text("Volver a practicar") }
        return
    }
    val q = challenges[index]
    Text("Reto ${index + 1} de ${challenges.size}", style = MaterialTheme.typography.labelLarge)
    Text(q.prompt, style = MaterialTheme.typography.titleMedium)
    q.options.forEachIndexed { i, choice ->
        Surface(onClick = { selected = i }, enabled = !checked,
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
    if (checked) Text(q.explanation, style = MaterialTheme.typography.bodyMedium)
    Button(onClick = {
        if (checked) index++
        else if (selected >= 0) {
            checked = true
            if (selected == q.answer) correct++
        }
    }, enabled = selected >= 0, modifier = Modifier.fillMaxWidth().testTag("arcade_check")) {
        Text(if (checked) "Continuar" else "Comprobar")
    }
}


/** Small original previews based on the actual game mechanics, not screenshots or mock scores. */
@Composable
private fun ArcadePreview(game: String, unlocked: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val alpha = if (unlocked) 1f else .30f
        val colors = listOf(scheme.primary, scheme.tertiary, scheme.secondary)
        when (game) {
            "MEMORY" -> repeat(6) { i ->
                val x = w * (.22f + (i % 3) * .20f)
                val y = h * (.12f + (i / 3) * .42f)
                drawRoundRect(colors[i % 3].copy(alpha = alpha), Offset(x,y),
                    Size(w * .16f,h * .33f), CornerRadius(8.dp.toPx()))
            }
            "COLOR_SORT" -> repeat(3) { i ->
                val x = w * (.24f + i * .22f)
                drawRoundRect(colors[i].copy(alpha = alpha), Offset(x,h*.54f),
                    Size(w*.12f,h*.35f), CornerRadius(6.dp.toPx()))
                drawCircle(colors[i].copy(alpha = alpha), h*.12f, Offset(x+w*.06f,h*.29f))
            }
            "EXPEDITION" -> repeat(4) { i ->
                val x = w * (.18f + i * .20f)
                val y = h * (if (i % 2 == 0) .65f else .34f)
                if (i > 0) drawLine(scheme.onSecondaryContainer.copy(alpha = .30f), Offset(x-w*.20f,h*(if(i%2==0).34f else .65f)), Offset(x,y), 3.dp.toPx())
                drawCircle(colors[i%3].copy(alpha = alpha), h*.11f, Offset(x,y))
            }
            else -> repeat(4) { i ->
                drawCircle(colors[i%3].copy(alpha = alpha), h*.12f, Offset(w*(.20f+i*.20f), h*.5f))
            }
        }
    }
}
