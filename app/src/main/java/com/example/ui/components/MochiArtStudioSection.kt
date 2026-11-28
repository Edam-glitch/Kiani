package com.example.ui.components

import android.graphics.Matrix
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
internal fun MochiArtStudioSection(lastTopic: String?) {
    var mode by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Estudio de arte", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Convierte lo que aprendiste en una ilustración. Dibuja gratis con el dedo o un lápiz.")
        Button(onClick = { mode = "free" }, modifier = Modifier.fillMaxWidth()) { Text("Dibujo libre") }
        OutlinedButton(onClick = { mode = "challenge" }, modifier = Modifier.fillMaxWidth()) { Text("Competir contra mi tiempo") }
    }
    mode?.let { selectedMode ->
        Dialog(onDismissRequest = { mode = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxWidth().padding(10.dp), shape = RoundedCornerShape(24.dp)) {
                ArtStudio(lastTopic, selectedMode == "challenge", onExit = { mode = null })
            }
        }
    }
}

@Composable
private fun ArtStudio(lastTopic: String?, challenge: Boolean, onExit: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    var completed by remember { mutableIntStateOf(0) }
    var bestTimeByStage by remember { mutableStateOf(emptyMap<Int, Int>()) }
    var submittedTime by remember(round) { mutableIntStateOf(-1) }
    var strokes by remember(round) { mutableStateOf(emptyList<Stroke>()) }
    var colorIndex by remember { mutableIntStateOf(0) }
    var thick by remember { mutableStateOf(false) }
    var finished by remember(round) { mutableStateOf(false) }
    var paused by remember(round) { mutableStateOf(false) }
    var started by remember(round) { mutableStateOf(!challenge) }
    var checklist by remember(round) { mutableStateOf(emptySet<Int>()) }
    val stage = completed.coerceAtMost(3)
    val secondsAllowed = listOf(120, 105, 90, 75)[stage]
    var remaining by remember(round) { mutableIntStateOf(secondsAllowed) }
    val prompts = listOf("Representa el concepto principal", "Dibuja un ejemplo de la vida cotidiana con un detalle explicativo", "Representa dos ideas y señala su relación", "Crea una escena o esquema con tres elementos y explica cómo se relacionan")
    val prompt = prompts[stage] + (lastTopic?.takeIf { it.isNotBlank() }?.let { ": " + it.take(120) } ?: " de un tema que conozcas.")
    val palette = listOf(0xFF30283E, 0xFF8062CA, 0xFF277BD0, 0xFF278D72, 0xFFDA593D, 0xFFE3A82D, 0xFFDC5793, 0xFFFFFFFF)
    val density = LocalDensity.current
    val brush = remember(colorIndex, thick, density) {
        Brush.createWithColorIntArgb(StockBrushes.marker(), palette[colorIndex].toInt(),
            with(density) { (if(thick) 12.dp else 4.dp).toPx() }, 0.2f)
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, challenge) {
        val observer = LifecycleEventObserver { _, event ->
            if(challenge && event == Lifecycle.Event.ON_PAUSE) paused = true
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val renderer = remember { CanvasStrokeRenderer.create() }
    val identity = remember { Matrix() }
    LaunchedEffect(challenge, started, paused, finished, round) {
        if(challenge && started && !paused && !finished) {
            while(remaining > 0) {
                delay(1000)
                remaining--
            }
            submittedTime = secondsAllowed
            finished = true
        }
    }

    Column(Modifier.heightIn(max = 680.dp).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if(challenge) "Reto creativo" else "Mi taller", style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onExit) { Text("Salir") }
        }
        Text(prompt, style = MaterialTheme.typography.bodyMedium)
        if(challenge) {
            Text("Nivel ${stage+1} · Retos superados $completed · $remaining s", style = MaterialTheme.typography.labelLarge)
            LinearProgressIndicator(progress = { remaining.toFloat() / secondsAllowed }, modifier = Modifier.fillMaxWidth())
            bestTimeByStage[stage]?.let { Text("Tu mejor tiempo en este nivel: $it s", style = MaterialTheme.typography.bodySmall) }
            if(!started) Button(onClick = { started = true }) { Text("Comenzar") }
            else if(!finished) TextButton(onClick = { paused = !paused }) { Text(if(paused) "Reanudar" else "Pausar") }
        }
        if(!finished) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                palette.forEachIndexed { i, argb ->
                    Surface(onClick = { colorIndex = i }, shape = RoundedCornerShape(8.dp),
                        color = Color(argb), border = androidx.compose.foundation.BorderStroke(if(colorIndex == i) 3.dp else 1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).height(36.dp).testTag("art_color_$i")) {
                        Box(contentAlignment = Alignment.Center) { if(colorIndex == i) Text("✓", color = if(i == 7) Color.Black else Color.White) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { thick = !thick }) { Text(if(thick) "Grueso" else "Fino") }
                TextButton(enabled = strokes.isNotEmpty(), onClick = { strokes = strokes.dropLast(1) }) { Text("Deshacer") }
                TextButton(enabled = strokes.isNotEmpty(), onClick = { strokes = emptyList() }) { Text("Borrar") }
            }
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 190.dp, max = 260.dp).height(230.dp)
            .clip(RoundedCornerShape(14.dp)).background(Color.White)) {
            Canvas(Modifier.fillMaxSize()) {
                strokes.forEach { stroke ->
                    drawContext.canvas.nativeCanvas.withSave {
                        renderer.draw(canvas = this, stroke = stroke, strokeToScreenTransform = identity)
                    }
                }
            }
            if(started && !paused && !finished && strokes.size < 120) {
                InProgressStrokes(
                    modifier = Modifier.fillMaxSize(),
                    defaultBrush = brush,
                    nextBrush = { brush },
                    onStrokesFinished = { new -> strokes = (strokes + new).take(120) }
                )
            }
            if(paused && !finished) Text("En pausa", Modifier.align(Alignment.Center), color = Color.Black)
        }
        if(!finished) {
            if(strokes.size >= 120) Text("Lienzo lleno. Deshaz un trazo o finaliza.")
            Button(enabled = started && strokes.isNotEmpty(), onClick = { submittedTime = secondsAllowed - remaining; finished = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Finalizar dibujo")
            }
        } else {
            if(strokes.isEmpty()) Text("No hay dibujo todavía. Puedes volver a intentar sin perder nada.")
            else {
                Text("Revisa tu creación", fontWeight = FontWeight.Bold)
                listOf("Representé la idea principal", "Incluí detalles que ayudan a entenderla", "Puedo explicar lo que dibujé").forEachIndexed { index, label ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = index in checklist, onCheckedChange = {
                            checklist = if(it) checklist + index else checklist - index
                        })
                        Text(label, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Revisión personal: ${checklist.size}/3 criterios. No es una calificación de talento ni reconocimiento automático.", style = MaterialTheme.typography.bodySmall)
            }
            val passed = challenge && strokes.isNotEmpty() && checklist.size == 3 && submittedTime in 0 until secondsAllowed
            if(challenge && submittedTime >= 0) {
                Text("Tiempo utilizado: $submittedTime s", style = MaterialTheme.typography.bodyMedium)
                Text(if(passed) "Reto auto-revisado completado. Puedes avanzar." else "Puedes repetir el nivel sin perder tu progreso.", style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = {
                if(passed) {
                    bestTimeByStage = bestTimeByStage + (stage to minOf(bestTimeByStage[stage] ?: submittedTime, submittedTime))
                    completed = (completed + 1).coerceAtMost(999)
                }
                round++
            }, modifier = Modifier.fillMaxWidth()) { Text(if(passed && stage < 3) "Siguiente nivel" else if(challenge) "Nueva partida" else "Nueva creación") }
        }
    }
}
