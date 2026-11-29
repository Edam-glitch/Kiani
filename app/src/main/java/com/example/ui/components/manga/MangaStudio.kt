package com.example.ui.components.manga

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.BuildConfig
import com.example.data.ai.AdaptiveLessonDraft
import com.example.data.ai.LocalLessonFormatPolicy
import com.example.data.ai.createExperimentalLocalTutor
import com.example.data.preferences.LocalLessonEvidence
import com.example.domain.manga.*
import com.example.ui.components.NarrationControl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal data class StudioLearningContext(
    val lessonId: String? = null, val primary: String? = null, val secondary: String? = null,
    val suggested: String? = null, val evidence: LocalLessonEvidence? = null, val age: Int? = null,
) {
    val format get() = LocalLessonFormatPolicy.choose(setOf("concept", "example", "reading", "comic", "recall"),
        primary, secondary, suggested)
    val scaffold get() = evidence?.let { it.lastCorrect < it.lastTotal || it.lastAssisted } == true ||
        format == "reading" || format == "example"
}

private val night = darkColorScheme(
    primary = Color(0xFFF0BD83), onPrimary = Color(0xFF251619), secondary = Color(0xFFD5C5EB),
    background = Color(0xFF17131D), onBackground = Color(0xFFF7EEE8),
    surface = Color(0xFF1C1724), onSurface = Color(0xFFF7EEE8),
    surfaceVariant = Color(0xFF332B3D), onSurfaceVariant = Color(0xFFE2D4DF),
)
private val day = lightColorScheme(
    primary = Color(0xFF61344F), onPrimary = Color.White, secondary = Color(0xFF493D63),
    background = Color(0xFFFFF3DF), onBackground = Color(0xFF251923),
    surface = Color(0xFFFAEDDA), onSurface = Color(0xFF251923),
    surfaceVariant = Color(0xFFEFE0D1), onSurfaceVariant = Color(0xFF47303E),
)

@Composable
internal fun MangaStudioShelf(
    profile: String?, onExit: () -> Unit, modifier: Modifier = Modifier,
    contextFor: (String) -> StudioLearningContext = { StudioLearningContext() },
) {
    val context = LocalContext.current.applicationContext
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val id = open
    if (id != null) {
        MangaStudioReader(id, profile, contextFor(id), { open = null }, modifier)
        return
    }
    BackHandler(onBack = onExit)
    val catalog by produceState<List<StudioChapter>?>(null, context) {
        value = withContext(Dispatchers.IO) {
            StudioLibrary.ids.mapNotNull { chapter ->
                runCatching { StudioLibrary.open(context, chapter).chapter }.getOrNull()
            }
        }
    }
    val art = remember(context) { StudioArt(context) }
    DisposableEffect(art) { onDispose { art.clear() } }
    MaterialTheme(colorScheme = night) {
        Surface(modifier.fillMaxSize().testTag("studio_shelf"), color = night.background) {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                item {
                    Column(Modifier.padding(horizontal = 20.dp)) {
                        TextButton(onClick = onExit, contentPadding = PaddingValues(0.dp)) { Text("Volver") }
                        Text("Manga Studio", fontFamily = FontFamily.Serif, fontSize = 39.sp, fontWeight = FontWeight.Bold)
                        Text("Historias interactivas para leer sin conexión", color = night.onSurfaceVariant)
                    }
                }
                items(catalog.orEmpty(), key = { it.id }) { chapter ->
                    Surface(onClick = { open = chapter.id }, modifier = Modifier.padding(horizontal = 16.dp)
                        .fillMaxWidth().testTag("studio_chapter_" + chapter.id),
                        shape = RoundedCornerShape(16.dp), color = night.surfaceVariant) {
                        Column {
                            StudioArtwork(art, chapter.id, chapter.byId.getValue(chapter.start), StudioMode.VERTICAL,
                                Modifier.fillMaxWidth().aspectRatio(1.65f), false, true, true, false)
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(chapter.subject, color = night.primary, style = MaterialTheme.typography.labelLarge)
                                Text(chapter.title, fontFamily = FontFamily.Serif, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                Text(chapter.synopsis, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                if (catalog == null) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                if (catalog?.isEmpty() == true) item { Text("No se pudieron abrir los capítulos incluidos.", Modifier.padding(20.dp)) }
            }
        }
    }
}

@Composable
internal fun MangaStudioReader(
    id: String, profile: String?, learning: StudioLearningContext, onExit: () -> Unit, modifier: Modifier = Modifier,
) {
    val context = LocalContext.current.applicationContext
    val store = remember(context, profile) { StudioSave(context, profile) }
    val loaded by produceState<Result<Pair<StudioLibrary.Edition, StudioSession>>?>(null, context, id, store) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val edition = StudioLibrary.open(context, id)
                val previous = store.load(edition)
                val session = runCatching { StudioSession(edition.chapter, edition.ink, previous) }.getOrElse {
                    StudioSession(edition.chapter, edition.ink, null)
                }
                edition to session
            }
        }
    }
    val result = loaded
    val ready = result?.getOrNull()
    if (ready == null) {
        BackHandler(onBack = onExit)
        Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            if (result == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            else Text("No se pudo abrir este capítulo. Puedes volver a la biblioteca o a la clase original.")
            TextButton(onClick = onExit) { Text("Volver") }
        }
        return
    }
    val (edition, initial) = ready
    var session by remember(ready) { mutableStateOf(initial) }
    var progress by remember(ready) { mutableStateOf(initial.progress) }
    val art = remember(context, edition) { StudioArt(context) }
    DisposableEffect(art) { onDispose { art.clear() } }
    var options by rememberSaveable(id) { mutableStateOf(false) }
    var focus by rememberSaveable(id) { mutableStateOf(false) }
    var showPages by rememberSaveable(id) { mutableStateOf(false) }
    var failure by remember(id) { mutableStateOf(false) }
    StudioSystemBars(focus)
    val chapter = edition.chapter
    val panel = chapter.byId.getValue(progress.route[progress.cursor])
    fun detectionIndex(frame: StudioPanel): Int = chapter.panels
        .filter { it.page == frame.page && it.rect == null }.indexOf(frame).coerceAtLeast(0)
    val economy = progress.economyArt || art.lowMemory
    val reduced = progress.reducedMotion

    fun update(action: StudioSession.() -> Unit) {
        try {
            session.action()
            progress = session.progress
            store.store(edition, progress)
        } catch (_: Exception) { failure = true }
    }
    fun restart() {
        val previousSettings = progress
        session = StudioSession(chapter, edition.ink, null)
        update { preferences { previousSettings } }
    }
    val back = {
        when {
            focus -> focus = false
            options -> options = false
            showPages -> showPages = false
            else -> onExit()
        }
    }
    BackHandler(onBack = back)
    LaunchedEffect(chapter.id, panel.page, economy) {
        if (panel.page < chapter.pages && !art.lowMemory) art.page(chapter.id, panel.page + 1, economy)
    }
    MaterialTheme(colorScheme = if (progress.paper) day else night) {
        Surface(modifier.fillMaxSize().testTag("studio_reader"), color = MaterialTheme.colorScheme.background) {
            Column {
                val mode = progress.mode
                if (!focus) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = back) { Text("Volver") }
                        Column(Modifier.weight(1f).padding(start = 4.dp)) {
                            Text(chapter.subject, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                            Text(chapter.title, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp)
                        }
                        TextButton(onClick = { options = true }, modifier = Modifier.testTag("studio_settings")) { Text("Ajustes") }
                    }
                    if (progress.assessmentIndex < 0) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                            StudioMode.entries.forEach { item ->
                                FilterChip(selected = item == mode, onClick = { update { preferences { it.copy(mode = item) } } },
                                    label = { Text(item.label) }, modifier = Modifier.testTag("studio_mode_" + item.name.lowercase()))
                            }
                            TextButton(onClick = { showPages = true }) { Text("Viñetas") }
                            if (mode != StudioMode.VERTICAL) TextButton(onClick = { focus = true }) { Text("Solo arte") }
                        }
                    }
                }
                if (progress.assessmentIndex >= 0) {
                    StudioAssessment(chapter, progress, Modifier.weight(1f), art, panel, economy,
                        answer = { question, option -> update { answer(question, option) } },
                        next = { update { nextQuestion() } }, restart = ::restart, onExit = onExit)
                } else {
                    val previous = { update { jump(progress.cursor - 1) } }
                    val next: () -> Unit = { update { advance() }; if (progress.assessmentIndex >= 0) focus = false }
                    val actions: @Composable (StudioPanel) -> Unit = { active ->
                        if (active.id == panel.id) PanelActions(chapter, active, progress, learning,
                            onAnswer = { question, option -> update { answer(question, option) } },
                            onChoice = { choice -> update { advance(choice) } })
                    }
                    if (mode == StudioMode.VERTICAL) {
                        val list = rememberLazyListState(progress.cursor)
                        LaunchedEffect(progress.cursor, reduced) {
                            if (reduced) list.scrollToItem(progress.cursor) else list.animateScrollToItem(progress.cursor)
                        }
                        LazyColumn(Modifier.weight(1f).testTag("studio_vertical"), state = list,
                            contentPadding = PaddingValues(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(progress.route, key = { it }) { item ->
                                val frame = chapter.byId.getValue(item)
                                StudioArtwork(art, chapter.id, frame, mode, Modifier.fillMaxWidth().aspectRatio(1.32f),
                                    progress.paper, economy, reduced, progress.rtl, detectedIndex = detectionIndex(frame))
                                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StudioDialogue(chapter, frame, progress.fontScale)
                                    actions(frame)
                                }
                            }
                        }
                    } else {
                        Box(Modifier.weight(if (focus) 1f else 1.15f).fillMaxWidth().testTag("studio_art_" + panel.id)) {
                            StudioArtwork(art, chapter.id, panel, mode, Modifier.fillMaxSize(), progress.paper, economy,
                                reduced, progress.rtl, previous, next, detectionIndex(panel))
                            if (focus) Surface(onClick = { focus = false }, color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp), modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                                Text("Mostrar controles", Modifier.padding(12.dp))
                            }
                        }
                        if (!focus) key(panel.id) {
                            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudioDialogue(chapter, panel, progress.fontScale)
                                actions(panel)
                            }
                        }
                    }
                    if (!focus) {
                        val atTip = progress.cursor == progress.route.lastIndex
                        val decision = atTip && panel.choices.isNotEmpty()
                        val blocked = panel.question?.id?.let { it !in progress.answers } == true
                        val last = atTip && panel.next == null && panel.choices.isEmpty()
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = previous, enabled = progress.cursor > 0, modifier = Modifier.testTag("studio_previous")) { Text("Anterior") }
                            Text("Viñeta ${progress.cursor + 1}", Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                style = MaterialTheme.typography.labelMedium)
                            com.example.ui.components.KianiActionButton(onClick = next, enabled = !decision && !blocked, modifier = Modifier.testTag("studio_next")) {
                                Text(if (last) "Evaluación" else "Siguiente")
                            }
                        }
                    }
                }
            }
            if (options) AlertDialog(onDismissRequest = { options = false }, title = { Text("Ajustes de lectura") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        StudioToggle("Papel claro", progress.paper) { update { preferences { p -> p.copy(paper = it) } } }
                        StudioToggle("Movimiento reducido", reduced) { update { preferences { p -> p.copy(reducedMotion = it) } } }
                        StudioToggle("Navegación de derecha a izquierda", progress.rtl) { update { preferences { p -> p.copy(rtl = it) } } }
                        StudioToggle("Ahorrar memoria de imágenes", economy, !art.lowMemory) { update { preferences { p -> p.copy(economyArt = it) } } }
                        Text("Tamaño del diálogo")
                        Slider(value = progress.fontScale, onValueChange = { amount -> update { preferences { it.copy(fontScale = amount) } } },
                            valueRange = .85f..1.5f, steps = 5, modifier = Modifier.testTag("studio_font"))
                    }
                }, confirmButton = { TextButton(onClick = { options = false }) { Text("Listo") } })
            if (showPages) AlertDialog(onDismissRequest = { showPages = false }, title = { Text("Viñetas leídas") },
                text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    progress.route.forEachIndexed { i, frame ->
                        val visited = chapter.byId.getValue(frame)
                        Surface(onClick = { update { jump(i) }; showPages = false },
                            color = if (i == progress.cursor) MaterialTheme.colorScheme.surfaceVariant
                                else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioArtwork(art, chapter.id, visited, StudioMode.VERTICAL, Modifier.size(72.dp, 54.dp),
                                    progress.paper, true, true, progress.rtl, detectedIndex = detectionIndex(visited))
                                Text("${i + 1}. ${visited.description}", Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                } }, confirmButton = { TextButton(onClick = { showPages = false }) { Text("Cerrar") } })
            if (failure) AlertDialog(onDismissRequest = { failure = false }, title = { Text("No pudimos continuar la escena") },
                confirmButton = { TextButton(onClick = onExit) { Text("Volver") } },
                dismissButton = { TextButton(onClick = { failure = false }) { Text("Cerrar") } })
        }
    }
}

@Composable
private fun StudioSystemBars(focus: Boolean) {
    val view = LocalView.current
    val activity = LocalContext.current.activity()
    DisposableEffect(focus, view, activity) {
        val types = WindowInsetsCompat.Type.systemBars()
        val before = ViewCompat.getRootWindowInsets(view)
        val statusVisible = before?.isVisible(WindowInsetsCompat.Type.statusBars()) != false
        val navigationVisible = before?.isVisible(WindowInsetsCompat.Type.navigationBars()) != false
        val controller = if (focus && activity != null) WindowCompat.getInsetsController(activity.window, view) else null
        val behavior = controller?.systemBarsBehavior
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(types)
        onDispose {
            if (statusVisible) controller?.show(WindowInsetsCompat.Type.statusBars())
            if (navigationVisible) controller?.show(WindowInsetsCompat.Type.navigationBars())
            if (behavior != null) controller.systemBarsBehavior = behavior
        }
    }
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

@Composable
private fun StudioToggle(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked, onChange, enabled = enabled, modifier = Modifier.semantics { contentDescription = label })
    }
}

@Composable
private fun StudioDialogue(chapter: StudioChapter, panel: StudioPanel, scale: Float) {
    panel.lines.forEach { line ->
        val character = chapter.characters.firstOrNull { it.id == line.speaker }?.name
        if (line.kind == StudioLineKind.CAPTION) {
            Text(line.text, Modifier.padding(vertical = 2.dp), fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic,
                fontSize = (16 * scale).sp, lineHeight = (22 * scale).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val thought = line.kind == StudioLineKind.THOUGHT
            val shape = RoundedCornerShape(topStart = if (thought) 20.dp else 3.dp, topEnd = 20.dp,
                bottomEnd = 20.dp, bottomStart = 20.dp)
            Surface(shape = shape, color = if (thought) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFFFF1DA),
                contentColor = if (thought) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF2C1A26)) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                    Text(if (thought) "$character · piensa" else character.orEmpty(), fontWeight = FontWeight.Bold,
                        color = if (thought) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF6C4258),
                        style = MaterialTheme.typography.labelMedium)
                    Text(line.text, fontSize = (17 * scale).sp, lineHeight = (23 * scale).sp)
                }
            }
        }
    }
}

@Composable
private fun PanelActions(
    chapter: StudioChapter, panel: StudioPanel, progress: StudioProgress, learning: StudioLearningContext,
    onAnswer: (String, String) -> Unit, onChoice: (String) -> Unit,
) {
    val english = chapter.id == "english"
    val spoken = panel.lines.filter { !english || it.kind != StudioLineKind.CAPTION }.joinToString("\n") { it.text }
    NarrationControl(spoken, label = if (english) "Escuchar diálogo" else "Escuchar viñeta", language = if (english) "en" else "es")
    if (panel.id == chapter.start && learning.format != "recall") {
        var objective by rememberSaveable(panel.id) { mutableStateOf(false) }
        TextButton(onClick = { objective = !objective }, contentPadding = PaddingValues(0.dp)) {
            Text(if (objective) "Ocultar objetivos" else "Objetivos del capítulo")
        }
        if (objective) chapter.objectives.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
    if (BuildConfig.DEBUG && (learning.age ?: 0) >= 18 && panel.id == chapter.start && learning.format != "recall") {
        LocalStudioDraft(chapter, learning)
    }
    panel.question?.let { question ->
        StudioQuestionUi(question, progress.answers[question.id], progress.fontScale, learning.scaffold, onAnswer)
    }
    if (progress.cursor == progress.route.lastIndex && (panel.question == null || panel.question.id in progress.answers)) {
        panel.choices.forEach { choice ->
            OutlinedButton(onClick = { onChoice(choice.id) }, modifier = Modifier.fillMaxWidth().testTag("studio_choice_" + choice.id)) {
                Text(choice.label, fontSize = (14 * progress.fontScale).sp)
            }
        }
    }
}

@Composable
private fun LocalStudioDraft(chapter: StudioChapter, learning: StudioLearningContext) {
    val context = LocalContext.current.applicationContext
    val model = remember(context) { createExperimentalLocalTutor(context, remoteConfigured = false) } ?: return
    val scope = rememberCoroutineScope()
    var task by remember { mutableStateOf<Job?>(null) }
    var draft by remember { mutableStateOf<AdaptiveLessonDraft.Draft?>(null) }
    var unavailable by remember { mutableStateOf(false) }
    if (task != null) {
        TextButton(onClick = { task?.cancel() }) { Text("Cancelar borrador local") }
    } else {
        TextButton(onClick = {
            unavailable = false
            draft = null
            task = scope.launch {
                try {
                    draft = withTimeoutOrNull(45_000) {
                        withContext(Dispatchers.Default) {
                            val lessonId = learning.lessonId
                            if (lessonId != null) AdaptiveLessonDraft.generate(model, learning.age, lessonId, learning.format)
                            else AdaptiveLessonDraft.generateFromCurriculum(model, learning.age, chapter.topic,
                                chapter.objectives.joinToString(" "), learning.format)
                        }
                    }
                    unavailable = draft == null
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { unavailable = true }
                finally { task = null }
            }
        }) { Text("Borrador de práctica · IA local experimental") }
    }
    if (unavailable) Text("Continúa con el capítulo original. El modelo local no entregó un borrador válido.")
    draft?.let {
        Text("Práctica adicional sin calificación · verifica la información", style = MaterialTheme.typography.labelMedium)
        Text(it.objective)
        Text(it.explanation)
        Text(it.example)
        Text(it.activity)
        Text(it.review)
    }
}

@Composable
private fun StudioQuestionUi(
    question: StudioQuestion, selected: String?, font: Float, scaffold: Boolean, answer: (String, String) -> Unit,
) {
    var hint by rememberSaveable(question.id) { mutableStateOf(scaffold) }
    Text(question.prompt, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = (21 * font).sp)
    if (selected == null) {
        TextButton(onClick = { hint = !hint }, contentPadding = PaddingValues(0.dp)) { Text(if (hint) "Ocultar pista" else "Ver pista") }
        if (hint) Text(question.hint, fontSize = (14 * font).sp)
    }
    question.options.forEach { option ->
        val wasSelected = selected == option.id
        OutlinedButton(onClick = { answer(question.id, option.id) }, enabled = selected == null,
            modifier = Modifier.fillMaxWidth().testTag("studio_answer_" + option.id),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                disabledContentColor = if (wasSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                disabledContainerColor = if (wasSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
            )) { Text(option.text, fontSize = (15 * font).sp) }
    }
    if (selected != null) {
        val success = selected == question.correct
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Column(Modifier.fillMaxWidth().padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                Text(if (success) "Bien razonado" else "Revisemos la pista", fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary)
                Text(question.feedback, fontSize = (15 * font).sp)
            }
        }
    }
}

@Composable
private fun StudioAssessment(
    chapter: StudioChapter, progress: StudioProgress, modifier: Modifier, art: StudioArt, panel: StudioPanel,
    economy: Boolean,
    answer: (String, String) -> Unit, next: () -> Unit, restart: () -> Unit, onExit: () -> Unit,
) {
    val question = chapter.assessment.getOrNull(progress.assessmentIndex)
    LazyColumn(modifier.fillMaxWidth().testTag("studio_assessment"),
        contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "art") {
            StudioArtwork(art, chapter.id, panel, StudioMode.VERTICAL, Modifier.fillMaxWidth().aspectRatio(1.70f),
                progress.paper, economy, progress.reducedMotion, progress.rtl)
        }
        if (question != null) {
            item(key = "question_${question.id}") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Evaluación · ${progress.assessmentIndex + 1} de ${chapter.assessment.size}",
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    StudioQuestionUi(question, progress.answers[question.id], progress.fontScale, false, answer)
                    com.example.ui.components.KianiActionButton(onClick = next, enabled = question.id in progress.answers, modifier = Modifier.testTag("studio_assessment_next")) {
                        Text(if (progress.assessmentIndex == chapter.assessment.lastIndex) "Ver resultado" else "Siguiente reto")
                    }
                }
            }
        } else {
            val score = chapter.assessment.count { progress.answers[it.id] == it.correct }
            item(key = "result") {
                Text("Fin del capítulo", fontFamily = FontFamily.Serif, fontSize = 39.sp, fontWeight = FontWeight.Bold)
                Text("$score de ${chapter.assessment.size} correctas", style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.testTag("studio_score"))
            }
            items(chapter.assessment.filter { progress.answers[it.id] != it.correct }, key = { it.id }) { missed ->
                Text(missed.feedback)
            }
            item(key = "actions") {
                com.example.ui.components.KianiActionButton(onClick = restart) { Text("Explorar otra ruta") }
                TextButton(onClick = onExit) { Text("Volver") }
            }
        }
    }
}
