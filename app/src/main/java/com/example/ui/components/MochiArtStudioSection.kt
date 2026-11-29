package com.example.ui.components

import android.graphics.Matrix
import android.graphics.Bitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.os.SystemClock
import androidx.compose.ui.platform.LocalContext
import com.example.data.preferences.LocalProfileScope
import com.example.data.preferences.LocalArtGallery
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.withSave
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.ink.authoring.compose.InProgressStrokes
import androidx.ink.brush.Brush
import androidx.ink.brush.StockBrushes
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import androidx.ink.strokes.Stroke
import kotlinx.coroutines.delay

/** Local art practice, never an academic grade or estimate of artistic talent. */
@Composable
internal fun MochiArtStudioSection(lastTopic: String?, userId: String, guest: Boolean = false, specialMission: Boolean = false) {
    var mode by remember(userId, guest) { mutableStateOf<String?>(null) }
    var confirmExit by remember(userId, guest) { mutableStateOf(false) }
    val context = LocalContext.current
    val profileScope = remember(userId, guest) { if (guest) LocalProfileScope.Guest else userId.takeIf { it.isNotBlank() }?.let { LocalProfileScope.Google(it) } }
    val gallery = remember(context, profileScope) { profileScope?.let { LocalArtGallery(context, it) } }
    val objectsAvailable = remember(context) { QuickDrawRecognizer.available(context) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Estudio de arte", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Convierte lo que aprendiste en una ilustración. Dibuja gratis con el dedo o un lápiz.")
        Button(onClick = { mode = "free" }, modifier = Modifier.fillMaxWidth()) { Text("Dibujo libre") }
        if (objectsAvailable) OutlinedButton(onClick = { mode = "objects" }, modifier = Modifier.fillMaxWidth()) { Text("Adivina mi dibujo") }
        else Text("Reconocimiento de objetos no disponible en este dispositivo o compilación. Puedes usar el laboratorio de formas sin internet.", style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = { mode = "geometry" }, modifier = Modifier.fillMaxWidth()) { Text("Laboratorio de formas") }
        OutlinedButton(onClick = { mode = "challenge" }, modifier = Modifier.fillMaxWidth()) { Text("Competir contra mi tiempo") }
        if (specialMission) OutlinedButton(onClick = { mode = "mission" }, modifier = Modifier.fillMaxWidth().testTag("art_special_mission")) { Text("Misión creativa especial") }
        if (gallery != null) OutlinedButton(onClick = { mode = "gallery" }, modifier = Modifier.fillMaxWidth()) { Text("Mi dibujo guardado") }
    }
    mode?.let { selectedMode ->
        val requestExit: () -> Unit = { if (selectedMode == "gallery") mode = null else confirmExit = true }
        Dialog(onDismissRequest = requestExit, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
            Surface(Modifier.fillMaxWidth().padding(10.dp), shape = RoundedCornerShape(24.dp)) {
                if (selectedMode == "gallery" && gallery != null) SavedArtPanel(gallery, onExit = { mode = null })
                else ArtStudio(lastTopic, userId, selectedMode == "challenge", selectedMode == "geometry", selectedMode == "objects", guest = guest, gallery = gallery, mission = selectedMode == "mission" && specialMission, onExit = requestExit)
            }
        }
    }
    if (confirmExit) AlertDialog(onDismissRequest = { confirmExit = false },
        title = { Text("¿Salir del taller?") },
        text = { Text("Los trazos que no hayas guardado como imagen se perderán. Tu dibujo guardado y tus récords se conservan.") },
        confirmButton = { TextButton(onClick = { confirmExit = false; mode = null }) { Text("Salir del taller") } },
        dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Seguir dibujando") } })
}

@Composable
private fun ArtStudio(lastTopic: String?, userId: String, challenge: Boolean, geometry: Boolean, objects: Boolean, guest: Boolean, gallery: LocalArtGallery?, mission: Boolean = false, onExit: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val context = LocalContext.current.applicationContext
    val records = remember(context, userId, guest) {
        val scope = if (guest) LocalProfileScope.Guest else userId.takeIf { it.isNotBlank() }?.let { LocalProfileScope.Google(it) }
        scope?.let { com.example.data.preferences.LocalArtRecords(context,it) }
    }
    var initialResult by remember(records) { mutableStateOf(records?.load()) }
    val initialRecords = initialResult?.getOrNull()
    var completed by remember(records) { mutableIntStateOf(initialRecords?.completed ?: 0) }
    var bestTimeByStage by remember(records) { mutableStateOf(initialRecords?.best.orEmpty()) }
    var galleryMessage by remember(round) { mutableStateOf<String?>(null) }
    var confirmSave by remember(round) { mutableStateOf(false) }
    var saveError by remember(round) { mutableStateOf(false) }
    var submittedTime by remember(round) { mutableLongStateOf(-1L) }
    var accumulatedMs by remember(round) { mutableLongStateOf(0L) }
    var resumedAtMs by remember(round) { mutableStateOf<Long?>(null) }
    var strokes by remember(round) { mutableStateOf(emptyList<Stroke>()) }
    var redo by remember(round) { mutableStateOf(emptyList<Stroke>()) }
    var confirmClear by remember(round) { mutableStateOf(false) }
    var confirmNext by remember(round) { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var shapeFeedback by remember(round) { mutableStateOf<String?>(null) }
    var recognizeRequest by remember(round) { mutableIntStateOf(0) }
    var recognizing by remember(round) { mutableStateOf(false) }
    val target = ArtShapeRecognizer.Shape.entries[round % ArtShapeRecognizer.Shape.entries.size]
    var colorIndex by remember { mutableIntStateOf(0) }
    var thick by remember { mutableStateOf(false) }
    var finished by remember(round) { mutableStateOf(false) }
    var paused by remember(round) { mutableStateOf(false) }
    var started by remember(round) { mutableStateOf(!challenge) }
    var checklist by remember(round) { mutableStateOf(emptySet<Int>()) }
    val stage = remember(round,challenge) { if (challenge) ArtChallengeRules.stage(completed) else 0 }
    val limitMs = ArtChallengeRules.limitMs(stage)
    val secondsAllowed = (limitMs / 1000L).toInt()
    var remaining by remember(round) { mutableIntStateOf(secondsAllowed) }
    fun activeTime(): Long = ArtChallengeRules.elapsedMs(accumulatedMs, resumedAtMs, SystemClock.elapsedRealtime(), limitMs)
    fun pauseClock() {
        accumulatedMs = activeTime()
        resumedAtMs = null
        remaining = ArtChallengeRules.remainingSeconds(accumulatedMs, limitMs)
        paused = true
    }
    val prompts = listOf("Representa el concepto principal", "Dibuja un ejemplo de la vida cotidiana con un detalle explicativo", "Representa dos ideas y señala su relación", "Crea una escena o esquema con tres elementos y explica cómo se relacionan")
    val prompt = if (mission) "Diseña una ciudad sostenible: representa una fuente de energía, una zona verde y un sistema de transporte; conecta los tres elementos con flechas y explica su relación." else prompts[stage] + (lastTopic?.takeIf { it.isNotBlank() }?.let { ": " + it.take(120) } ?: " de un tema que conozcas.")
    val colorNames = listOf("Negro", "Violeta", "Azul", "Verde", "Rojo", "Amarillo", "Rosa", "Blanco")
    val palette = listOf(0xFF30283E, 0xFF8062CA, 0xFF277BD0, 0xFF278D72, 0xFFDA593D, 0xFFE3A82D, 0xFFDC5793, 0xFFFFFFFF)
    val density = LocalDensity.current
    val brush = remember(colorIndex, thick, density) {
        Brush.createWithColorIntArgb(StockBrushes.marker(), palette[colorIndex].toInt(),
            with(density) { (if(thick) 12.dp else 4.dp).toPx() }, 0.2f)
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, challenge, round) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                if (challenge && started && !finished) pauseClock()
                // Cancel a pending recognition without discarding the drawing.
                recognizeRequest = 0
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    // Release native memory as soon as the app loses the foreground, not only
    // when the student closes the workshop. A fresh session loads lazily on resume.
    var objectSession by remember(context, objects, lifecycle) { mutableStateOf<QuickDrawRecognizer.Session?>(null) }
    DisposableEffect(context, objects, lifecycle) {
        var owned: QuickDrawRecognizer.Session? = null
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (objects && owned == null) {
                    owned = QuickDrawRecognizer.Session(context)
                    objectSession = owned
                }
                Lifecycle.Event.ON_PAUSE -> {
                    owned?.close()
                    owned = null
                    objectSession = null
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            owned?.close()
        }
    }
    val renderer = remember { CanvasStrokeRenderer.create() }
    val identity = remember { Matrix() }
    LaunchedEffect(round, recognizeRequest, objectSession) {
        if ((!geometry && !objects) || recognizeRequest == 0 || (objects && objectSession == null)) return@LaunchedEffect
        val session = objectSession
        recognizing = true
        try {
            val size = canvasSize
            if (size.width <= 0 || size.height <= 0 || strokes.isEmpty()) {
                shapeFeedback = "No hay suficientes trazos para reconocer una forma."
                return@LaunchedEffect
            }
            val scale = 96f / maxOf(size.width, size.height)
            val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(96 * 96)
            try {
                val canvas = android.graphics.Canvas(bitmap)
                canvas.drawColor(android.graphics.Color.WHITE)
                drawScaledInk(canvas,scale,strokes,renderer)
                bitmap.getPixels(pixels, 0, 96, 0, 0, 96, 96)
            } finally { bitmap.recycle() }
            val mask = BooleanArray(pixels.size) { i ->
                val p = pixels[i]
                minOf(android.graphics.Color.red(p), android.graphics.Color.green(p), android.graphics.Color.blue(p)) < 220
            }
            if (objects) {
                val guess = withContext(Dispatchers.Default) { session?.guess(mask, 96, 96) }
                shapeFeedback = guess?.let { "Tu dibujo me recuerda a: $it. ¿Era lo que querías representar?" } ?: "No reconozco el objeto con suficiente seguridad. Puedes añadir detalles o intentar otro dibujo."
                return@LaunchedEffect
            }
            val found = withContext(Dispatchers.Default) { ArtShapeRecognizer.recognize(mask, 96, 96) }
            shapeFeedback = when {
                found == null -> "No pude identificar una forma con claridad. ${target.hint}"
                found == target -> "Tu dibujo se parece a ${target.title.lowercase()}. ¡Bien! ${target.hint}"
                else -> "Veo un contorno parecido a ${found.title.lowercase()}. Intenta ${target.title.lowercase()}. ${target.hint}"
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { shapeFeedback = "No se pudo analizar el dibujo en este dispositivo. Puedes continuar sin evaluación automática." }
        finally { recognizing = false }
    }
    LaunchedEffect(challenge, started, paused, finished, round) {
        if(challenge && started && !paused && !finished) {
            if (resumedAtMs == null) resumedAtMs = SystemClock.elapsedRealtime()
            while (true) {
                val elapsed = activeTime()
                remaining = ArtChallengeRules.remainingSeconds(elapsed, limitMs)
                if (elapsed >= limitMs) break
                delay(200)
            }
            submittedTime = limitMs
            resumedAtMs = null
            finished = true
        }
    }

    if (confirmClear || confirmNext) AlertDialog(onDismissRequest = { confirmClear = false; confirmNext = false },
        title = { Text(if (confirmNext) "¿Comenzar otro dibujo?" else "¿Limpiar el lienzo?") },
        text = { Text("Se descartarán los trazos actuales. Tu imagen guardada no se modifica.") },
        confirmButton = { TextButton(onClick = {
            if (confirmNext) round++ else { strokes = emptyList(); redo = emptyList(); shapeFeedback = null }
            confirmClear = false; confirmNext = false
        }) { Text("Descartar") } },
        dismissButton = { TextButton(onClick = { confirmClear = false; confirmNext = false }) { Text("Cancelar") } })
    if (confirmSave) AlertDialog(onDismissRequest = { confirmSave = false },
        title = { Text("Guardar dibujo") }, text = { Text("Se conservará esta imagen en tu perfil y reemplazará el dibujo guardado anterior. No se guardan trazos editables.") },
        confirmButton = { TextButton(onClick = {
            confirmSave = false
            galleryMessage = runCatching {
                require(canvasSize.width > 0 && canvasSize.height > 0 && strokes.isNotEmpty())
                val factor = minOf(1f, 512f / maxOf(canvasSize.width, canvasSize.height))
                val bitmap = Bitmap.createBitmap((canvasSize.width * factor).toInt().coerceAtLeast(1),
                    (canvasSize.height * factor).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                try {
                    val targetCanvas = android.graphics.Canvas(bitmap)
                    targetCanvas.drawColor(android.graphics.Color.WHITE)
                    drawScaledInk(targetCanvas,factor,strokes,renderer)
                    requireNotNull(gallery).save(bitmap).getOrThrow()
                } finally { bitmap.recycle() }
            }.fold({ "Dibujo guardado en este dispositivo." }, { "No se pudo guardar el dibujo. Puedes reintentar." })
        }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = { confirmSave = false }) { Text("Cancelar") } })
    Column(Modifier.heightIn(max = 680.dp).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if(mission) "Misión creativa especial" else if(challenge) "Reto creativo" else "Mi taller", style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onExit) { Text("Salir") }
        }
        Text(if(objects) "Dibuja un objeto cotidiano y deja que Mochi intente reconocerlo." else if(geometry) "Dibuja: ${target.title}. ${target.hint}" else prompt, style = MaterialTheme.typography.bodyMedium)
        if(challenge) {
            Text("Nivel ${stage+1} · Retos superados $completed · $remaining s", style = MaterialTheme.typography.labelLarge)
            LinearProgressIndicator(progress = { remaining.toFloat() / secondsAllowed }, modifier = Modifier.fillMaxWidth())
            bestTimeByStage[stage]?.let { Text("Tu mejor tiempo en este nivel: ${it / 1000}.${(it % 1000) / 100} s", style = MaterialTheme.typography.bodySmall) }
            if (initialResult?.isFailure == true) {
                Text("No se pudieron leer tus récords. Reintenta antes de iniciar el reto.", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = {
                    initialResult = records?.load()
                    initialResult?.getOrNull()?.let { saved ->
                        completed = saved.completed
                        bestTimeByStage = saved.best
                        round++
                    }
                }) { Text("Reintentar lectura") }
            }
            if(!started) Button(enabled = initialResult?.isSuccess == true, onClick = { resumedAtMs = SystemClock.elapsedRealtime(); started = true }) { Text("Comenzar") }
            else if(!finished) TextButton(onClick = { if(paused) { resumedAtMs = SystemClock.elapsedRealtime(); paused = false } else pauseClock() }) { Text(if(paused) "Reanudar" else "Pausar") }
        }
        if(!finished) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                palette.forEachIndexed { i, argb ->
                    Surface(onClick = { colorIndex = i }, shape = RoundedCornerShape(8.dp),
                        color = Color(argb), border = androidx.compose.foundation.BorderStroke(if(colorIndex == i) 3.dp else 1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).height(48.dp).semantics { contentDescription = colorNames[i] + if (colorIndex == i) ", seleccionado" else "" }.testTag("art_color_$i")) {
                        Box(contentAlignment = Alignment.Center) { if(colorIndex == i) Text("✓", color = if(i == 7) Color.Black else Color.White) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { thick = !thick }) { Text(if(thick) "Grueso" else "Fino") }
                TextButton(enabled = strokes.isNotEmpty() && !recognizing, onClick = { redo = redo + strokes.last(); strokes = strokes.dropLast(1); shapeFeedback = null }) { Text("Deshacer") }
                TextButton(enabled = redo.isNotEmpty() && strokes.size < 120 && !recognizing, onClick = { strokes = strokes + redo.last(); redo = redo.dropLast(1); shapeFeedback = null }) { Text("Rehacer") }
                TextButton(enabled = strokes.isNotEmpty() && !recognizing, onClick = { confirmClear = true }) { Text("Borrar") }
            }
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 190.dp, max = 260.dp).height(230.dp)
            .onSizeChanged { canvasSize = it }.clip(RoundedCornerShape(14.dp)).background(Color.White)) {
            Canvas(Modifier.fillMaxSize()) {
                strokes.forEach { stroke ->
                    drawContext.canvas.nativeCanvas.withSave {
                        renderer.draw(canvas = this, stroke = stroke, strokeToScreenTransform = identity)
                    }
                }
            }
            if(started && !paused && !finished && !recognizing && strokes.size < 120) {
                InProgressStrokes(
                    defaultBrush = brush,
                    nextBrush = { brush },
                    onStrokesFinished = { new -> strokes = (strokes + new).take(120); redo = emptyList(); shapeFeedback = null }
                )
            }
            if(paused && !finished) Text("En pausa", Modifier.align(Alignment.Center), color = Color.Black)
        }
        if (gallery != null && (!challenge || finished)) {
            OutlinedButton(enabled = strokes.isNotEmpty() && !recognizing, onClick = { confirmSave = true }, modifier = Modifier.fillMaxWidth().testTag("art_save_drawing")) { Text("Guardar dibujo") }
            galleryMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
        if(geometry || objects) {
            Button(enabled = strokes.isNotEmpty() && !recognizing && (!objects || objectSession != null), onClick = { recognizeRequest++ }, modifier = Modifier.fillMaxWidth()) { Text(if(recognizing) "Analizando…" else if(objects) "Adivinar dibujo" else "Reconocer forma") }
            shapeFeedback?.let { Text(it) }
            Text(if(objects) "Modelo local de bocetos; puede equivocarse y no interpreta escenas completas. No califica tu talento." else "Reconocimiento local de cuatro figuras. No califica tu talento ni tu aprendizaje.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(enabled = !recognizing, onClick = { if (strokes.isNotEmpty()) confirmNext = true else round++ }, modifier = Modifier.fillMaxWidth()) { Text(if(objects) "Nuevo dibujo" else "Siguiente figura") }
        } else if(!finished) {
            if(strokes.size >= 120) Text("Lienzo lleno. Deshaz un trazo o finaliza.")
            Button(enabled = started && strokes.isNotEmpty(), onClick = { submittedTime = if(challenge) activeTime() else 0L; resumedAtMs = null; finished = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Finalizar dibujo")
            }
        } else {
            if(strokes.isEmpty()) Text("No hay dibujo todavía. Puedes volver a intentar sin perder nada.")
            else {
                Text("Revisa tu creación", fontWeight = FontWeight.Bold)
                (if (mission) listOf("Representé energía, vegetación y transporte", "Conecté los elementos con flechas", "Puedo explicar cómo benefician a la ciudad") else listOf("Representé la idea principal", "Incluí detalles que ayudan a entenderla", "Puedo explicar lo que dibujé")).forEachIndexed { index, label ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = index in checklist, onCheckedChange = {
                            checklist = if(it) checklist + index else checklist - index
                        })
                        Text(label, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Revisión personal: ${checklist.size}/3 criterios. No es una calificación de talento ni reconocimiento automático.", style = MaterialTheme.typography.bodySmall)
            }
            val passed = challenge && ArtChallengeRules.passed(strokes.isNotEmpty(), checklist.size, submittedTime, limitMs)
            if(challenge && submittedTime >= 0) {
                Text("Tiempo utilizado: ${submittedTime / 1000}.${(submittedTime % 1000) / 100} s", style = MaterialTheme.typography.bodyMedium)
                Text(if(passed) "Reto auto-revisado completado. Puedes avanzar." else "Puedes repetir el nivel sin perder tu progreso.", style = MaterialTheme.typography.bodySmall)
            }
            if (saveError) Text("No se pudo guardar el récord. Puedes reintentar sin perder este dibujo.", color = MaterialTheme.colorScheme.error)
            Button(onClick = {
                if(passed) {
                    val next = records?.record(stage,submittedTime)?.getOrNull()
                    if (next == null) {
                        saveError = true
                        return@Button
                    }
                    bestTimeByStage = next.best
                    completed = next.completed
                    saveError = false
                }
                round++
            }, modifier = Modifier.fillMaxWidth()) { Text(if(passed && stage < 3) "Siguiente nivel" else if(challenge) "Nueva partida" else "Nueva creación") }
        }
    }
}

@Composable
private fun SavedArtPanel(gallery: LocalArtGallery, onExit: () -> Unit) {
    var saved by remember(gallery) { mutableStateOf(gallery.load()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf(false) }
    Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Mi dibujo guardado", style = MaterialTheme.typography.titleLarge)
        val bitmap = saved.getOrNull()
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), contentDescription = "Tu dibujo guardado", modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp))
            OutlinedButton(onClick = { confirmDelete = true }) { Text("Eliminar dibujo") }
        } else Text(if (saved.isFailure) "No pudimos leer el dibujo guardado." else "Todavía no has guardado un dibujo.")
        if (deleteError) Text("No se pudo eliminar. Intenta nuevamente.", color = MaterialTheme.colorScheme.error)
        TextButton(onClick = onExit) { Text("Cerrar") }
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("¿Eliminar dibujo?") },
        text = { Text("Se eliminará la imagen guardada en este perfil.") },
        confirmButton = { TextButton(onClick = {
            confirmDelete = false
            deleteError = gallery.delete().isFailure
            if (!deleteError) saved = gallery.load()
        }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } })
}


/** Ink uses the matrix to choose rendering detail; it does not transform the Canvas.
 * Keep both consistent for recognition and export. Isolate each stroke's canvas state.
 * https://developer.android.com/reference/kotlin/androidx/ink/rendering/android/canvas/CanvasStrokeRenderer
 */
internal fun drawScaledInk(canvas: android.graphics.Canvas, scale: Float, strokes: List<Stroke>, renderer: CanvasStrokeRenderer) {
    require(scale.isFinite() && scale > 0f)
    val transform = Matrix().apply { setScale(scale,scale) }
    canvas.withSave {
        this.scale(scale,scale)
        strokes.forEach { stroke ->
            withSave { renderer.draw(this,stroke,transform) }
        }
    }
}
