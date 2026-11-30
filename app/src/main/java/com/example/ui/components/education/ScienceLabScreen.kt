package com.example.ui.components.education

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.education.ScienceLab
import com.example.ui.components.NarrationControl
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.*

private val ink = Color(0xFF142434)
private val grid = Color(0xFF34495A)
private val aqua = Color(0xFF64DFCF)
private val gold = Color(0xFFF7C56A)
private val mist = Color(0xFFDBE9F0)

@Composable
internal fun ScienceLabScreen(onExit: () -> Unit, initial: ScienceLab? = null) {
    var selection by rememberSaveable(initial) { mutableStateOf(initial?.name) }
    val back = { if (selection == null || initial != null) onExit() else selection = null }
    BackHandler(onBack = back)
    val current = selection?.let(ScienceLab::valueOf)
    if (current == null) {
        LazyColumn(
            Modifier.fillMaxSize().testTag("science_lab_catalog"),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                TextButton(onClick = onExit) { Text("Volver al laboratorio") }
                Text("Laboratorio de ciencias", style = MaterialTheme.typography.headlineMedium)
                Text("Plantea una predicción y compruébala con instrumentos virtuales.")
            }
            items(ScienceLab.entries, key = { it.name }) { lab ->
                OutlinedCard(onClick = { selection = lab.name }, modifier = Modifier.fillMaxWidth().testTag("lab_open_${lab.name}")) {
                    Column(Modifier.padding(16.dp)) {
                        Text(lab.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(lab.question, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    } else {
        key(current) { LabExperiment(current, back) }
    }
}

@Composable
internal fun LabExperiment(lab: ScienceLab, onExit: (() -> Unit)? = null, age: Int? = null, reviewing: Boolean = false) {
    var positions by rememberSaveable(lab) { mutableStateOf(lab.variables.map { it.start }.toIntArray()) }
    var elapsed by rememberSaveable(lab) { mutableDoubleStateOf(0.0) }
    var running by remember(lab) { mutableStateOf(false) }
    var prediction by rememberSaveable(lab) { mutableStateOf(false) }
    var checked by rememberSaveable(lab) { mutableStateOf(false) }
    val input = positions.mapIndexed { i, position -> lab.variables[i].values[position] }
    val readoutTime by remember(lab) { derivedStateOf { if (running) floor(elapsed * 10.0) / 10.0 else elapsed } }
    val measurements = remember(lab, input, readoutTime) { lab.sample(input, readoutTime) }
    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("es")).apply { maximumFractionDigits = 2 } }
    fun display(value: Double): String = formatter.format(value)
    val moving = lab == ScienceLab.WAVE || lab == ScienceLab.MOTION
    val motionEnd = if (lab == ScienceLab.MOTION) measurements.last().value else null
    LaunchedEffect(running, motionEnd) {
        if (!running) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (running) {
            val now = withFrameNanos { it }
            elapsed += ((now - previous) / 1e9).coerceAtMost(.08)
            previous = now
            if (motionEnd != null && elapsed >= motionEnd) {
                elapsed = motionEnd
                running = false
            }
        }
    }

    fun update(index: Int, value: Int) {
        if (positions[index] == value) return
        positions = positions.copyOf().apply { this[index] = value }
        checked = false
        if (lab == ScienceLab.MOTION) { running = false; elapsed = 0.0 }
    }

    val content: @Composable ColumnScope.() -> Unit = {
        onExit?.let { TextButton(onClick = it) { Text("Volver") } }
        Text(lab.title, style = MaterialTheme.typography.headlineMedium)
        Text(lab.question, style = MaterialTheme.typography.bodyLarge)
        if (!prediction) OutlinedButton(onClick = { prediction = true }) { Text("Ya tengo una predicción") }
        LabDiagram(lab, input, { elapsed }, measurements.joinToString { "${it.title} ${display(it.value)} ${it.unit}" }) { x, y ->
            when (lab) {
                ScienceLab.FUNCTION -> update(2, (x * 12).roundToInt().coerceIn(0, 12))
                ScienceLab.GEOMETRY -> {
                    update(1, ((.92f - y) * 10f - 1f).roundToInt().coerceIn(0, 7))
                    update(2, (x * 14 - 1).roundToInt().coerceIn(0, 9))
                }
                ScienceLab.OPTICS -> update(0, (x * 16).roundToInt().coerceIn(0, 16))
                else -> Unit
            }
        }
        if (moving) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = {
                if (!running && motionEnd != null && elapsed >= motionEnd) elapsed = 0.0
                running = !running
            }, modifier = Modifier.testTag("lab_run")) { Text(if (running) "Pausar" else "Iniciar") }
            OutlinedButton(onClick = { running = false; elapsed = 0.0 }) { Text("Volver a cero") }
        }
        Text("Mediciones", style = MaterialTheme.typography.titleMedium)
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                measurements.forEach { metric ->
                    Text("${metric.title}  ${display(metric.value)} ${metric.unit}", modifier = Modifier.testTag("lab_measurement_${metric.title}"))
                }
                if (lab == ScienceLab.OPTICS && measurements.size == 1) Text("Reflexión interna total")
            }
        }
        lab.variables.forEachIndexed { i, variable ->
            Text("${variable.title} · ${display(input[i])} ${variable.unit}", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = positions[i].toFloat(),
                onValueChange = { update(i, it.roundToInt().coerceIn(variable.values.indices)) },
                valueRange = 0f..variable.values.lastIndex.toFloat(),
                steps = (variable.values.size - 2).coerceAtLeast(0),
                modifier = Modifier.testTag("lab_control_$i").semantics { contentDescription = variable.title }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { checked = true }, enabled = prediction, modifier = Modifier.testTag("lab_check")) { Text("Comprobar") }
            TextButton(onClick = {
                positions = lab.variables.map { it.start }.toIntArray()
                running = false
                elapsed = 0.0
                prediction = false
                checked = false
            }) { Text("Restablecer") }
        }
        LabComparisonDraft(lab, age, reviewing) { settings ->
            positions = settings.toIntArray()
            running = false
            elapsed = 0.0
            checked = false
        }
        if (checked) {
            val explanation = lab.check(input)
            Text(explanation, modifier = Modifier.testTag("lab_explanation"))
            NarrationControl(explanation, label = "Escuchar explicación")
        }
    }
    if (onExit != null) Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp).then(Modifier.scienceScroll()).testTag("science_experiment"),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content
    ) else Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
private fun Modifier.scienceScroll(): Modifier = this.verticalScroll(androidx.compose.foundation.rememberScrollState())

@Composable
private fun LabDiagram(lab: ScienceLab, input: List<Double>, elapsed: () -> Double, description: String, drag: (Float, Float) -> Unit) {
    val currentDrag by rememberUpdatedState(drag)
    val draggable = lab == ScienceLab.FUNCTION || lab == ScienceLab.GEOMETRY || lab == ScienceLab.OPTICS
    val gesture = if (draggable) Modifier.pointerInput(lab) {
        detectDragGestures { change, _ ->
            change.consume()
            currentDrag((change.position.x / size.width).coerceIn(0f, 1f), (change.position.y / size.height).coerceIn(0f, 1f))
        }
    } else Modifier
    Canvas(
        Modifier.fillMaxWidth().height(205.dp).clip(RoundedCornerShape(16.dp)).background(ink).then(gesture)
            .semantics { contentDescription = description }.testTag("lab_diagram")
    ) {
        val (a, b) = input
        val c = input.getOrElse(2) { 0.0 }
        fun point(x: Double, y: Double) = Offset(size.width * x.toFloat(), size.height * y.toFloat())
        fun line(x1: Double, y1: Double, x2: Double, y2: Double, color: Color = mist, width: Float = 2.dp.toPx()) {
            drawLine(color, point(x1, y1), point(x2, y2), width)
        }
        when (lab) {
            ScienceLab.MOTION -> {
                val sample = lab.sample(input, elapsed())
                val height = sample[1].value
                val max = sample[5].value
                val current = .85 - height / max * .69
                for (i in 1..8) line(.16, i * .1, .93, i * .1, grid)
                line(.12, .85, .94, .85)
                line(.52, .16, .52, .85, grid)
                drawCircle(gold, 11.dp.toPx(), point(.52, current))
                val direction = sign(sample[2].value)
                if (direction != 0.0) {
                    val end = current - .12 * direction
                    line(.63, current, .63, end, aqua)
                    line(.60, end + direction * .04, .63, end, aqua)
                    line(.66, end + direction * .04, .63, end, aqua)
                }
                drawEnergyBar(.08, sample[3].value / (sample[3].value + sample[4].value), aqua)
                drawEnergyBar(.10, sample[4].value / (sample[3].value + sample[4].value), gold)
            }
            ScienceLab.CIRCUIT -> {
                val parallel = input[3] == 1.0
                fun resistor(x: Double, y: Double, color: Color) {
                    drawRect(ink, point(x - .1, y - .055), Size(size.width * .2f, size.height * .11f))
                    drawRect(color, point(x - .1, y - .055), Size(size.width * .2f, size.height * .11f), style = Stroke(2.dp.toPx()))
                }
                if (parallel) {
                    line(.14, .20, .44, .20); line(.56, .20, .86, .20)
                    line(.44, .13, .44, .27, gold); line(.56, .16, .56, .24, gold)
                    line(.14, .20, .14, .80); line(.86, .20, .86, .80)
                    line(.14, .51, .86, .51); line(.14, .80, .86, .80)
                    resistor(.50, .51, aqua)
                    resistor(.50, .80, gold)
                } else {
                    line(.14, .20, .86, .20); line(.86, .20, .86, .80); line(.14, .80, .86, .80)
                    line(.14, .20, .14, .43); line(.14, .57, .14, .80)
                    line(.09, .44, .19, .44, gold); line(.11, .55, .17, .55, gold)
                    resistor(.42, .20, aqua)
                    resistor(.65, .20, gold)
                }
            }
            ScienceLab.WAVE -> {
                for (i in 1..9) line(i * .1, .08, i * .1, .92, grid)
                line(.04, .5, .96, .5, mist)
                val path = Path()
                val time = elapsed()
                (0..200).forEach { i ->
                    val x = i / 200.0
                    val value = point(.04 + .92 * x, .5 - .077 * lab.waveAt(input, x * 6.0, time))
                    if (i == 0) path.moveTo(value.x, value.y) else path.lineTo(value.x, value.y)
                }
                drawPath(path, aqua, style = Stroke(3.dp.toPx()))
            }
            ScienceLab.OPTICS -> {
                drawRect(Color(0xFF234B60), point(0.0, .5), Size(size.width, size.height / 2))
                line(.5, .05, .5, .95, grid)
                line(.03, .5, .97, .5)
                val rotation = a * PI / 180
                val dx = .4 * sin(rotation)
                val dy = .42 * cos(rotation)
                line(.5 - dx, .5 - dy, .5, .5, gold, 3.dp.toPx())
                line(.5, .5, .5 + dx, .5 - dy, gold.copy(alpha = .55f), 3.dp.toPx())
                lab.sample(input).getOrNull(1)?.let {
                    val angle = it.value * PI / 180
                    line(.5, .5, .5 + .4 * sin(angle), .5 + .42 * cos(angle), aqua, 3.dp.toPx())
                }
            }
            ScienceLab.REACTION -> {
                val measured = lab.sample(input)
                val amounts = listOf(measured[1].value, measured[2].value, measured[0].value)
                listOf(mist, gold, aqua).forEachIndexed { group, color ->
                    drawRect(grid, point(.03 + group * .325, .14), Size(size.width * .29f, size.height * .72f), style = Stroke(1.dp.toPx()))
                    repeat(amounts[group].toInt()) { i ->
                        val origin = point(.08 + group * .325 + (i % 3) * .078, .23 + (i / 3) * .16)
                        drawCircle(color, 4.dp.toPx(), origin)
                        drawCircle(color, 4.dp.toPx(), origin + Offset(6.dp.toPx(), 0f))
                        if (group == 2) drawCircle(gold, 4.dp.toPx(), origin + Offset(3.dp.toPx(), 6.dp.toPx()))
                    }
                }
            }
            ScienceLab.FUNCTION -> {
                for (i in 1..11) {
                    val x = i / 12.0
                    line(x, 0.0, x, 1.0, if (i == 6) mist else grid)
                    line(0.0, x, 1.0, x, if (i == 6) mist else grid)
                }
                fun y(x: Double) = .5 - (a * x + b) / 36
                line(0.0, y(-6.0), 1.0, y(6.0), aqua, 3.dp.toPx())
                drawCircle(gold, 7.dp.toPx(), point((c + 6) / 12, y(c).coerceIn(0.0, 1.0)))
            }
            ScienceLab.GEOMETRY -> {
                for (i in 1..12) line(i / 13.0, 0.0, i / 13.0, 1.0, grid)
                for (i in 1..8) line(0.0, i / 9.0, 1.0, i / 9.0, grid)
                val bottom = .92
                val height = bottom - b / 10
                val peak = (c + 1) / 14
                val left = 1.0 / 14
                val right = (a + 1) / 14
                val path = Path().apply {
                    val vertices = listOf(point(left, bottom), point(right, bottom), point(peak, height))
                    moveTo(vertices[0].x, vertices[0].y)
                    vertices.drop(1).forEach { lineTo(it.x, it.y) }
                    close()
                }
                drawPath(path, aqua.copy(alpha = .28f)); drawPath(path, aqua, style = Stroke(2.dp.toPx()))
                line(peak, height, peak, bottom, gold)
                drawCircle(gold, 7.dp.toPx(), point(peak, height))
            }
            ScienceLab.FRACTION -> {
                val fractions = listOf(a to b, c to input[3])
                val wholes = ceil(fractions.maxOf { (numerator, denominator) -> numerator / denominator }).toInt().coerceAtLeast(1)
                val wholeWidth = .88 / wholes
                fractions.forEachIndexed { row, (colored, div) ->
                    val cellWidth = wholeWidth / div
                    val cellPixels = (size.width * cellWidth).toFloat()
                    val gap = min(1.dp.toPx(), cellPixels * .18f)
                    val layer = if (row == 0) aqua else gold
                    repeat(wholes * div.toInt()) { i ->
                        val left = .06 + cellWidth * i
                        drawRect(if (i < colored) layer else grid, point(left, .20 + row * .37),
                            Size(cellPixels - gap, size.height * .18f))
                    }
                    for (whole in 0..wholes) {
                        val x = .06 + whole * wholeWidth
                        line(x, .17 + row * .37, x, .41 + row * .37, mist, 1.dp.toPx())
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawEnergyBar(position: Double, fraction: Double, color: Color) {
    drawRect(color, Offset(size.width * position.toFloat(), size.height * (.81f - .6f * fraction.toFloat())),
        Size(size.width * .011f, size.height * .6f * fraction.toFloat()))
}
