package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import com.example.data.ai.ArcadeMissionPlan
import com.example.data.ai.KnowledgePractice
import com.example.data.ai.KnowledgeProgress
import com.example.data.preferences.KnowledgeProgressStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Same offline academic game in both modes; practice only, no official grade or coins. */
@Composable
internal fun LocalTopicArcade(profileId: String? = null, guest: Boolean = false) {
    AdaptiveRouteArcade(profileId, guest)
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


/** Same route bank and adaptive engine for both profile types. No writes to academic evidence. */
@Composable
private fun AdaptiveRouteArcade(profileId: String?, guest: Boolean) {
    val context = LocalContext.current.applicationContext
    val owner = if (guest) null else profileId?.takeIf { it.isNotBlank() }
    val enabled = guest || owner != null
    var progress by remember(owner,guest) { mutableStateOf(KnowledgeProgress()) }
    var loaded by remember(owner,guest) { mutableStateOf(!enabled) }
    var readFailed by remember(owner,guest) { mutableStateOf(false) }
    var routeId by rememberSaveable(owner,guest) { mutableStateOf<String?>(null) }
    var tokens by rememberSaveable(owner,guest) { mutableStateOf(arrayListOf<String>()) }
    LaunchedEffect(owner,guest) {
        if (enabled) {
            val result = withContext(Dispatchers.IO) { KnowledgeProgressStore(context,owner).load() }
            progress = result.getOrDefault(KnowledgeProgress())
            readFailed = result.isFailure
            loaded = true
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Misiones adaptativas", style = MaterialTheme.typography.titleLarge)
        Text("Siete rutas con preguntas que cambian según tus prácticas anteriores. Sin notas, Koins ni conexión.")
        if (readFailed) Text("No pudimos leer tu avance. Puedes jugar desde los fundamentos.", style = MaterialTheme.typography.bodySmall)
        KnowledgePractice.routes.forEach { route ->
            OutlinedButton(enabled = loaded, onClick = {
                tokens = ArrayList(ArcadeMissionPlan.create(route.id,progress).map { it.token })
                routeId = route.id
            }, modifier = Modifier.fillMaxWidth().testTag("adaptive_arcade_${route.id}")) { Text(route.title) }
        }
    }
    routeId?.let { id ->
        val plan = ArcadeMissionPlan.restore(id,tokens)
        if (plan == null) {
            LaunchedEffect(id) { routeId = null }
        } else Dialog(onDismissRequest = { routeId = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxWidth().padding(12.dp),shape = MaterialTheme.shapes.large) {
                AdaptiveMission(id,plan) { routeId = null }
            }
        }
    }
}

@Composable
private fun AdaptiveMission(routeId: String, original: List<ArcadeMissionPlan.Item>, onExit: () -> Unit) {
    var attempt by rememberSaveable(routeId) { mutableIntStateOf(0) }
    var activeTokens by rememberSaveable(routeId) { mutableStateOf(ArrayList(original.map { it.token })) }
    val plan = ArcadeMissionPlan.restore(routeId,activeTokens) ?: original
    var step by rememberSaveable(routeId,attempt) { mutableIntStateOf(0) }
    var chosen by rememberSaveable(routeId,attempt,step) { mutableIntStateOf(-1) }
    var missed by rememberSaveable(routeId,attempt) { mutableIntStateOf(0) }
    var hint by rememberSaveable(routeId,attempt,step) { mutableStateOf(false) }
    val total = plan.size
    Column(Modifier.heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(KnowledgePractice.routes.first { it.id == routeId }.title, style = MaterialTheme.typography.headlineSmall)
        LinearProgressIndicator(progress = { step.coerceIn(0,total).toFloat()/total }, modifier = Modifier.fillMaxWidth())
        if (step >= total) {
            val errors = plan.indices.filter { missed and (1 shl it) != 0 }
            Text(if (errors.isEmpty()) "¡Misión superada!" else "¡Práctica terminada!", style = MaterialTheme.typography.titleLarge)
            Text("${total-errors.size} de $total retos correctos")
            if (errors.isNotEmpty()) Button(onClick = {
                activeTokens = ArrayList(errors.map { index -> plan[index].let { item ->
                    // An easier variant reinforces the concept before attempting transfer again.
                    ArcadeMissionPlan.Item(item.conceptId,(item.variant-1).coerceAtLeast(0)).token
                } })
                attempt++
            }, modifier = Modifier.fillMaxWidth()) { Text("Repasar retos pendientes") }
            OutlinedButton(onClick = { activeTokens = ArrayList(original.map { it.token }); attempt++ },
                modifier = Modifier.fillMaxWidth()) { Text("Repetir ruta completa") }
        } else {
            val item = plan[step]
            val q = item.exercise
            Text("Reto ${step+1}/$total · " + when(item.variant) { 0 -> "Fundamentos"; 1 -> "Aplicación"; else -> "Transferencia" })
            Text(q.prompt, style = MaterialTheme.typography.titleMedium)
            if (chosen < 0) {
                TextButton(onClick = { hint = !hint }) { Text(if (hint) "Ocultar orientación" else "Ver orientación gratuita") }
                if (hint) Text("Identifica los datos del problema y descarta las opciones que contradicen el concepto. No hay límite de tiempo.")
            }
            q.options.forEachIndexed { i, option ->
                OutlinedButton(enabled = chosen < 0, onClick = {
                    chosen = i
                    if (!q.isCorrect(i)) missed = missed or (1 shl step)
                }, modifier = Modifier.fillMaxWidth().testTag("adaptive_mission_answer_$i")) { Text(option) }
            }
            if (chosen >= 0) {
                Text(if (q.isCorrect(chosen)) "¡Bien hecho!" else "Vamos a reforzar esta idea.")
                Text(q.feedback)
                Button(onClick = { step++ }, modifier = Modifier.fillMaxWidth()) { Text("Continuar") }
            }
        }
        TextButton(onClick = onExit) { Text("Salir de la misión") }
    }
}
