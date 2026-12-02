package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.KianiKnowledgeBase
import com.example.data.ai.KnowledgePractice
import com.example.data.ai.KnowledgeProgress
import com.example.data.ai.TeachingComparison
import com.example.data.preferences.KnowledgeProgressStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Formative practice only: no official grades, reward writes, timers or political profiling. */
@Composable
internal fun KnowledgeRoutesPanel(ownerId: String? = null, preferredApproach: String? = null, subjectApproaches: Map<String, String> = emptyMap(), onGuestEvidence: ((KnowledgeProgress) -> Boolean)? = null) {
    val context = LocalContext.current.applicationContext
    val store = remember(context, ownerId) { KnowledgeProgressStore(context, ownerId) }
    val scope = rememberCoroutineScope()
    val reconcile by rememberUpdatedState(onGuestEvidence)
    var rewardError by remember(store) { mutableStateOf(false) }
    fun reconcileRewards(value: KnowledgeProgress) {
        rewardError = reconcile?.invoke(value) == false
    }
    var progress by remember(store) { mutableStateOf<KnowledgeProgress?>(null) }
    var busy by remember(store) { mutableStateOf(false) }
    var error by remember(store) { mutableStateOf<String?>(null) }
    var reload by remember(store) { mutableIntStateOf(0) }
    var confirmReset by remember(store) { mutableStateOf(false) }
    var active by remember(store) { mutableStateOf<KnowledgePractice.Route?>(null) }
    var plan by remember(store) { mutableStateOf<List<String>>(emptyList()) }
    var step by remember(store) { mutableIntStateOf(0) }
    var selected by remember(store) { mutableIntStateOf(-1) }
    var checked by remember(store) { mutableStateOf(false) }
    var answers by remember(store) { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var session by remember(store) { mutableIntStateOf(0) }
    fun start(route: KnowledgePractice.Route, saved: KnowledgeProgress) {
        active = route; plan = saved.plan(route)
        step = 0; selected = -1; checked = false; answers = emptyMap(); session++
    }
    LaunchedEffect(store, reload) {
        val result = withContext(Dispatchers.IO) { store.load() }
        progress = result.getOrNull()
        error = if (result.isFailure) "No se pudo leer el progreso. Conservamos tus datos." else null
        result.getOrNull()?.let(::reconcileRewards)
    }
    val saved = progress
    val route = active
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    if (rewardError) {
        Text("No se pudo guardar la recompensa. Tus respuestas se conservan.", color = MaterialTheme.colorScheme.error)
        TextButton(enabled = !busy, onClick = { saved?.let(::reconcileRewards) }) { Text("Reintentar recompensa") }
    }
    if (saved == null) {
        if (error == null) CircularProgressIndicator()
        else {
            TextButton(enabled = !busy, onClick = { reload++ }) { Text("Reintentar lectura") }
            TextButton(enabled = !busy, onClick = { confirmReset = true }) { Text("Restablecer progreso de prácticas") }
        }
    } else if (route == null) {
        Text("Rutas de aprendizaje", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Conceptos practicados: ${saved.concepts.size} · Por reforzar: ${saved.concepts.keys.count { saved.needsReview(it) }}")
        Text("Conceptos con dos o más variantes acertadas sin ayuda: ${saved.concepts.values.count { it.successfulVariants.size >= 2 }}")
        Text(if (onGuestEvidence != null) "Gana Koins una vez por concepto acertado sin ayuda y por ruta completada. Las notas no cambian." else "Progreso guardado en este celular, separado por cuenta o invitado. No modifica notas ni Koins.")
        val subjects = KianiKnowledgeBase.concepts.filter { it.id in saved.concepts }.map { it.subject }.distinct()
        val recommendations = subjects.mapNotNull { subject ->
            TeachingComparison.preferred(subject, saved.concepts)?.let { subject to it }
        }
        if (recommendations.isEmpty()) Text("Estamos reuniendo evidencia para comparar formas de explicar. No necesitas apresurarte.", style = MaterialTheme.typography.bodySmall)
        else recommendations.forEach { (subject, method) ->
            Text("$subject: apoyo preferido provisional — ${method.label}", style = MaterialTheme.typography.bodySmall)
        }
        saved.recommendedRoute()?.let { item ->
            Button(onClick = { start(item, saved) }, enabled = !busy && !rewardError, modifier = Modifier.fillMaxWidth().testTag("route_recommended")) {
                Text("Recomendado: ${item.title}")
            }
        }
        KnowledgePractice.routes.forEach { item ->
            OutlinedButton(onClick = { start(item, saved) }, enabled = !busy && !rewardError,
                modifier = Modifier.fillMaxWidth().testTag("route_${item.id}")) {
                Text("${item.title} · ${saved.plan(item).size} retos")
            }
        }
        TextButton(enabled = !busy && !rewardError, onClick = { confirmReset = true }) { Text("Borrar progreso de prácticas") }
    } else {
        TextButton(enabled = !busy, onClick = { active = null }) { Text("Volver a rutas") }
        Text(route.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (step >= plan.size) {
            val missed = plan.filter { id -> answers[id] != true }
            Text("${plan.size - missed.size} de ${plan.size} respuestas correctas", style = MaterialTheme.typography.headlineSmall)
            Text(if (missed.isEmpty()) "¡Completaste los retos!" else "Estos conceptos merecen otro repaso:")
            missed.forEach { id ->
                KianiKnowledgeBase.concepts.firstOrNull { it.id == id }?.let { concept ->
                    Text(concept.title, fontWeight = FontWeight.Bold)
                    Text(concept.explanation)
                }
            }
            Button(enabled = !busy && !rewardError, onClick = { start(route, saved) }, modifier = Modifier.fillMaxWidth()) { Text("Continuar con práctica adaptada") }
            saved.recommendedRoute()?.takeIf { it != route }?.let { next ->
                OutlinedButton(enabled = !busy && !rewardError, onClick = { start(next, saved) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Siguiente ruta: ${next.title}")
                }
            }
        } else {
            val id = plan[step]
            val concept = KianiKnowledgeBase.concepts.firstOrNull { it.id == id }
            val challenge = remember(store, session, step) { saved.challenge(id) }
            val exercise = challenge?.exercise
            val startWithSupport = remember(store, session, step) {
                val evidence = saved.concepts[id]
                val trials = evidence?.teachingTrials.orEmpty()
                evidence == null || (trials.values.none { it.delayedCorrect == null } &&
                    trials.size < TeachingComparison.Method.entries.size && concept != null &&
                    TeachingComparison.preferred(concept.subject, saved.concepts) == null)
            }
            var showHelp by remember(store, session, step) { mutableStateOf(startWithSupport) }
            var assisted by remember(store, session, step) { mutableStateOf(startWithSupport) }
            if (concept == null || exercise == null || challenge == null) Text("Este contenido no está disponible.")
            else {
                val initialApproach = subjectApproaches[concept.subject]
                    ?: subjectApproaches[com.example.domain.pedagogy.SubjectCurriculumCatalog.normalizeSubject(concept.subject)]
                    ?: preferredApproach
                val initialMethod = if (initialApproach in setOf("experiencial", "significativo", "activo", "problemas", "descubrimiento"))
                    TeachingComparison.Method.EXAMPLE_FIRST else TeachingComparison.Method.THEORY_FIRST
                val method = remember(store, session, step) {
                    TeachingComparison.choose(id, concept.subject, saved.concepts, initialMethod)
                }
                LinearProgressIndicator(progress = { step.toFloat() / plan.size }, modifier = Modifier.fillMaxWidth())
                Text("Reto ${step + 1} de ${plan.size}")
                if (saved.needsReview(id) && !checked) Text("Repaso recomendado", color = MaterialTheme.colorScheme.primary)
                Text(concept.title, fontWeight = FontWeight.Bold)
                Text("Nivel del reto: ${challenge.difficulty}", style = MaterialTheme.typography.labelMedium)
                TextButton(enabled = !busy, onClick = { showHelp = !showHelp; if (showHelp && !checked) assisted = true }) {
                    Text(if (showHelp) "Ocultar apoyo" else "Consultar explicación")
                }
                if (showHelp) {
                    Text("Presentación: ${method.label}", style = MaterialTheme.typography.labelMedium)
                    if (method == TeachingComparison.Method.EXAMPLE_FIRST) {
                        Text("Ejemplo: ${concept.example}")
                        Text(concept.explanation)
                    } else {
                        Text(concept.explanation)
                        Text("Ejemplo: ${concept.example}")
                    }
                    Text(concept.source, style = MaterialTheme.typography.bodySmall)
                }
                Text(exercise.prompt, style = MaterialTheme.typography.titleMedium)
                exercise.options.forEachIndexed { i, option ->
                    OutlinedButton(onClick = { selected = i }, enabled = !checked && !busy && !rewardError,
                        modifier = Modifier.fillMaxWidth().testTag("route_option_$i")) {
                        RadioButton(selected = selected == i, onClick = null)
                        Text(option, modifier = Modifier.weight(1f))
                    }
                }
                if (checked) {
                    Text(if (exercise.isCorrect(selected)) "¡Correcto!" else "Revisemos la idea")
                    Text(exercise.feedback)
                }
                Button(onClick = {
                    if (checked) { step++; selected = -1; checked = false }
                    else if (!busy && selected in exercise.options.indices) {
                        val choice = selected
                        busy = true; error = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { store.record(id, choice, challenge.variant, assisted, method) }
                            busy = false
                            result.onSuccess { next ->
                                progress = next; answers = answers + (id to exercise.isCorrect(choice)); checked = true
                                reconcileRewards(next)
                            }.onFailure { error = "No pudimos guardar la respuesta. Intenta de nuevo." }
                        }
                    }
                }, enabled = !busy && !rewardError && (checked || selected in exercise.options.indices),
                    modifier = Modifier.fillMaxWidth().testTag("route_next")) {
                    Text(if (busy) "Guardando..." else if (checked) "Continuar" else "Comprobar")
                }
            }
        }
    }
    if (confirmReset) AlertDialog(
        onDismissRequest = { if (!busy) confirmReset = false },
        title = { Text("¿Borrar el progreso de prácticas?") },
        text = { Text(if (onGuestEvidence != null) "Se perderán los aciertos y repasos. Las recompensas ya ganadas se conservan y no se vuelven a otorgar." else "Se perderán los aciertos y repasos guardados en este perfil local.") },
        confirmButton = { TextButton(enabled = !busy && !rewardError, onClick = {
            busy = true
            scope.launch {
                val result = withContext(Dispatchers.IO) { store.reset() }
                busy = false; confirmReset = false
                result.onSuccess { progress = it; active = null; error = null }
                    .onFailure { error = "No se pudo restablecer el progreso." }
            }
        }) { Text("Borrar") } },
        dismissButton = { TextButton(enabled = !busy, onClick = { confirmReset = false }) { Text("Cancelar") } }
    )
}
