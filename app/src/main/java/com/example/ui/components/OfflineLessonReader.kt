package com.example.ui.components

import androidx.activity.compose.BackHandler
import com.example.domain.pedagogy.KaleMediaMode
import com.example.domain.pedagogy.KaleMediaPlanner
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.KaleProfileAdvice
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** The caller scopes the reader to the active profile. Never persist profile advice. */
@Composable
internal fun rememberLessonMedia(
    courseId: String?,
    advice: (suspend (String) -> KaleProfileAdvice?)?
): KaleMediaMode? {
    if (courseId == null || advice == null) return null
    var media by remember(courseId) { mutableStateOf<KaleMediaMode?>(null) }
    LaunchedEffect(courseId) {
        media = try {
            val profile = advice(courseId)
            val course = PracticeCourse.entries.firstOrNull { it.id == courseId }
            val strategy = profile?.strategy
            if (course == null || strategy == null) profile?.media else {
                val method = KaleMethod.fromStrategy(strategy, course, hasManga = false)
                KaleMediaPlanner.plan(course, method, hasManga = false, preferred = profile.media).primary
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }
    return media
}

@Composable
internal fun OfflineLessonReader(id: String, onExit: () -> Unit, modifier: Modifier = Modifier,
    returnLabel: String? = null,
    onCompletedExit: () -> Unit = onExit,
    preferredMedia: KaleMediaMode? = null,
    narrationSpeed: MutableState<Float>? = null,
    recallFirst: Boolean = false,
    onPausePractice: ((String) -> Unit)? = null,
    onMockExam: (() -> Unit)? = null,
    pendingReviewTitle: String? = null,
    onPracticeWithMochi: (() -> Unit)? = null
) {
    val supportsGuide = id in guidedLessons
    val original = remember(id) { OfflineLearningLibrary.open(id) } ?: return
    var errors by rememberSaveable(id) { mutableStateOf(IntArray(original.questions.size) { -1 }) }
    val lesson = remember(original, errors) { original.withReviewHints(errors) }
    var stage by rememberSaveable(id) { mutableIntStateOf(-1) }
    var selected by rememberSaveable(id, stage) { mutableIntStateOf(-1) }
    var checked by rememberSaveable(id, stage) { mutableStateOf(false) }
    var correct by rememberSaveable(id) { mutableIntStateOf(0) }
    var missed by rememberSaveable(id) { mutableStateOf(intArrayOf()) }
    var order by rememberSaveable(id) { mutableStateOf(IntArray(lesson.questions.size) { it }) }
    var initialMisses by rememberSaveable(id) { mutableStateOf(intArrayOf()) }
    var revealed by rememberSaveable(id, recallFirst) { mutableStateOf(false) }
    val recalling = recallFirst && stage < 0 && !revealed
    val retrying = initialMisses.isNotEmpty()
    var guided by rememberSaveable(id) { mutableStateOf(false) }
    val total = order.size
    fun beginReview(withTeacher: Boolean) {
        order = lesson.retryOrder(missed)
        if (!retrying) initialMisses = order
        guided = withTeacher
        missed = intArrayOf()
        correct = 0
        stage = 0
    }
    val leave: () -> Unit = {
        if (stage >= total && missed.isEmpty()) {
            onCompletedExit()
        } else {
            if (stage >= 0) {
                val label = when {
                    stage >= total && missed.size == 1 -> "Repasar 1 reto pendiente"
                    stage >= total -> "Repasar ${missed.size} retos pendientes"
                    guided -> "Continuar con Mochi Profesor · Reto ${stage + 1} de $total"
                    retrying -> "Continuar repaso · Reto ${stage + 1} de $total"
                    else -> "Continuar práctica · Reto ${stage + 1} de $total"
                }
                onPausePractice?.invoke(label)
            }
            onExit()
        }
    }
    if (returnLabel != null) BackHandler(onBack = leave)
    val speed = narrationSpeed ?: rememberSaveable(id) { mutableStateOf(.95f) }
    Column(modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            if (returnLabel != null) {
                TextButton(onClick = leave, modifier = Modifier.testTag("lesson_return")) { Text(returnLabel) }
            } else {
                Text("Clase de la biblioteca", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        Text(lesson.card.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(progress = { stage.coerceIn(0, total).toFloat() / total }, modifier = Modifier.fillMaxWidth())
        val scroll = rememberScrollState()
        LaunchedEffect(id, stage, checked, recalling) { scroll.scrollTo(0) }
        Column(Modifier.weight(1f).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                recalling -> RecallPrompt(lesson.card.recall, id, speed)
                stage < 0 -> {
                    var manualOrder by rememberSaveable(id) { mutableStateOf<Boolean?>(null) }
                    val format = lessonOrder(preferredMedia, manualOrder)
                    if (format != null && format != KaleMediaMode.INTERACTIVE && format != KaleMediaMode.MANGA) {
                        Text("Formato de la clase: ${format.label}",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.testTag("lesson_format"))
                    }
                    val exampleFirst = format == KaleMediaMode.EXAMPLE || format == KaleMediaMode.NARRATED_EXAMPLE
                    TextButton(
                        onClick = { manualOrder = !exampleFirst },
                        modifier = Modifier.testTag("lesson_swap_order")
                    ) {
                        Text(if (exampleFirst) "Ver primero el concepto" else "Ver primero el ejemplo")
                    }
                    if (manualOrder != null && preferredMedia != null) {
                        TextButton(
                            onClick = { manualOrder = null },
                            modifier = Modifier.testTag("lesson_restore_order")
                        ) { Text("Volver al orden sugerido por Mochi") }
                    }
                    val introVoice = remember(id) { NarrationGroup() }
                    val narration: @Composable () -> Unit = {
                        NarrationControl(text = lesson.speech(format), group = introVoice, label = "Escuchar clase",
                            speedState = speed, alwaysOfferTranscript = true, transcriptLabel = "Leer la narración de la clase")
                    }
                    val readFirst = preferredMedia == KaleMediaMode.TEXT || preferredMedia == KaleMediaMode.EXAMPLE
                    if (!readFirst) narration()
                    for ((title, content) in lesson.sections(format)) {
                        val color = if (content == lesson.example) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        Surface(shape = RoundedCornerShape(22.dp), color = color) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(content, style = MaterialTheme.typography.bodyLarge)
                                if (id == "budget" && content == lesson.example) BudgetExample(speed, group = introVoice)
                                if (id == "savings" && content == lesson.example) SavingsExample(speed, group = introVoice)
                                if (id == "fractions" && content == lesson.example) ArepaExample(speed, group = introVoice)
                                if (id == "equations" && content == lesson.example) TicketEquation(speed, group = introVoice)
                                if (id == "water_cycle" && content == lesson.example) WaterCycleExample(speed, group = introVoice)
                                if (id == "ecosystem" && content == lesson.example) GardenChain(speed, group = introVoice)
                                if (id == "main-idea" && content == lesson.example) ReadingEvidence(speed, group = introVoice)
                                if (id == "problem_solving" && content == lesson.example) RouteComparison(speed, group = introVoice)
                                if (content == lesson.example) DecisionPractice(id, speed, group = introVoice)
                            }
                        }
                    }
                    if (readFirst) narration()
                }
                stage < total -> {
                    val q = lesson.questions[order[stage]]
                    Text("Reto ${stage + 1} de $total", style = MaterialTheme.typography.labelLarge)
                    if (retrying) {
                        Text("Reto original ${order[stage] + 1}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (checked) {
                        Text(
                            if (selected == q.correctIndex) "¡Bien hecho!" else "Revisemos el concepto",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    } else {
                        Text(q.prompt, style = MaterialTheme.typography.titleLarge)
                    }
                    val voice = remember(id, stage) { NarrationGroup() }
                    var showConcept by rememberSaveable(id, stage, checked) { mutableStateOf(guided) }
                    if (!checked) {
                        if (retrying && !showConcept) {
                            q.reviewHint?.let { hint ->
                                NarrationControl(
                                    text = hint, speedState = speed, group = voice,
                                    label = "Escuchar pista de repaso",
                                    alwaysOfferTranscript = true, transcriptLabel = "Leer pista de repaso",
                                    tagPrefix = "retry_hint_${order[stage]}"
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                voice.stop()
                                showConcept = !showConcept
                            },
                            modifier = Modifier.testTag("lesson_toggle_concept")
                        ) { Text(if (showConcept) "Ocultar concepto" else "Consultar concepto") }
                    }
                    fun contextualSpeech(script: String) =
                        if (retrying) retrySpeech(stage + 1, total, order[stage] + 1, script) else script
                    val readingReview = guided && id == "main-idea" && !checked && showConcept
                    val readingPassage = if (readingReview) q.passage ?: lesson.questions.first().passage else null
                    if (!checked && showConcept) {
                        if (guided) {
                            val instruction = reviewActivity(id, order[stage], errors[order[stage]])
                            Text("Mochi Profesor · $instruction",
                                modifier = Modifier.testTag("lesson_teacher_step"),
                                style = MaterialTheme.typography.titleMedium)
                        }
                        val hint = q.reviewHint.takeIf { retrying }
                        hint?.let { Text(it, modifier = Modifier.testTag("lesson_retry_hint")) }
                        Text(lesson.intro, modifier = Modifier.testTag("lesson_concept"),
                            style = MaterialTheme.typography.bodyLarge)
                        val comparison = if (retrying && id == "fractions") {
                            when (order[stage]) {
                                0 -> FractionComparison.QUARTERS
                                1 -> FractionComparison.NINTHS
                                2 -> FractionComparison.SIXTHS
                                else -> null
                            }
                        } else null
                        var stacked by rememberSaveable(id, stage) { mutableStateOf(false) }
                        if (comparison != null) FractionSheets(stacked, comparison) { stacked = !stacked }
                        val equationReview = guided && id == "equations"
                        if (guided && id == "budget") {
                            androidx.compose.runtime.key(order[stage]) { BudgetExample(speed, voice) }
                        }
                        if (guided && id == "savings") {
                            androidx.compose.runtime.key(order[stage]) { SavingsExample(speed, voice, guided = true) }
                        }
                        if (guided && id in guidedDecisions) {
                            androidx.compose.runtime.key(order[stage]) { DecisionPractice(id, speed, voice) }
                        }
                        if (guided && id == "water_cycle") {
                            androidx.compose.runtime.key(order[stage]) {
                                WaterCycleExample(speed, initialPanel = order[stage], group = voice)
                            }
                        }
                        if (guided && id == "ecosystem") {
                            GardenChain(speed, reviewStep = order[stage], group = voice)
                        }
                        if (readingReview) {
                            readingPassage?.let { Text(it, Modifier.testTag("lesson_passage"), style = MaterialTheme.typography.bodyLarge) }
                            androidx.compose.runtime.key(order[stage]) { ReadingEvidence(speed, voice) }
                        }
                        if (guided && id == "problem_solving") {
                            androidx.compose.runtime.key(order[stage]) { RouteComparison(speed, voice, guided = true) }
                        }
                        if (equationReview) {
                            androidx.compose.runtime.key(order[stage]) {
                                TicketEquation(speed, initialStep = order[stage], group = voice)
                            }
                        }
                        val script = listOfNotNull(
                            lesson.conceptWithContext(q, retrying, lesson.conceptSpeech()),
                            readingPassage.takeIf { q.passage == null },
                            comparison?.description(stacked)
                        ).joinToString(" ")
                        NarrationControl(text = contextualSpeech(script), speedState = speed,
                            label = "Escuchar concepto", group = voice,
                            alwaysOfferTranscript = comparison != null || guided,
                            transcriptLabel = if (comparison != null) "Leer concepto y comparación" else "Leer la narración")
                    } else {
                        NarrationControl(text = contextualSpeech(q.speech(checked)), speedState = speed, group = voice,
                            label = if (checked) "Escuchar explicación" else "Escuchar reto")
                    }
                    if (checked) {
                        Text(q.explanation, style = MaterialTheme.typography.bodyMedium)
                        Text(q.prompt, style = MaterialTheme.typography.titleLarge)
                    }
                    if (!readingReview) q.passage?.let { passage ->
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(passage, modifier = Modifier.padding(14.dp).testTag("lesson_passage"),
                                style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    q.choices.forEachIndexed { index, option ->
                        val right = checked && index == q.correctIndex
                        val wrong = checked && selected == index && !right
                        Surface(onClick = {
                            voice.stop()
                            selected = index
                        }, enabled = !checked,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(if(selected == index) 2.dp else 1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = when {
                                right -> MaterialTheme.colorScheme.tertiaryContainer
                                wrong -> MaterialTheme.colorScheme.errorContainer
                                selected == index -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }, modifier = Modifier.fillMaxWidth().testTag("offline_option_$index")) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (right) Icon(Icons.Rounded.CheckCircle, contentDescription = "Respuesta correcta")
                                else RadioButton(selected = selected == index, onClick = null)
                                Text(option, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            }
                        }
                    }

                }
                else -> {
                    Text(if (retrying) "Repaso completado" else "Práctica completada", style = MaterialTheme.typography.headlineSmall)
                    Text("$correct de $total respuestas correctas", style = MaterialTheme.typography.titleLarge)
                    if (retrying) {
                        Text(lesson.initialPracticeResult(initialMisses),
                            modifier = Modifier.testTag("lesson_initial_result"))
                        Text(lesson.retrySummary(initialMisses, missed),
                            modifier = Modifier.testTag("lesson_retry_progress"))
                    }
                    val advice = lesson.reviewAdvice(missed)
                    advice?.let { Text(it, modifier = Modifier.testTag("lesson_review_advice")) }
                    val recommendation = lesson.retryOrder(missed).firstOrNull()?.takeIf { supportsGuide }?.let { index ->
                        val activity = reviewActivity(id, index, errors[index])
                        "Mochi Evaluador · Empieza por el reto ${index + 1} con Mochi Profesor. $activity"
                    }
                    recommendation?.let { Text(it, Modifier.testTag("lesson_evaluator_recommendation")) }
                    val reviewNotice = if (onPracticeWithMochi != null && pendingReviewTitle != null) {
                        "Aún tienes pendiente el repaso de $pendingReviewTitle. Completa la evaluación con Mochi para actualizar tu agenda."
                    } else null
                    val resultVoice = remember(id) { NarrationGroup() }
                    NarrationControl(
                        group = resultVoice,
                        text = listOfNotNull(lesson.resultSpeech(total, initialMisses, missed), advice, recommendation, reviewNotice).joinToString(" "),
                        speedState = speed,
                        label = "Escuchar resultado y progreso",
                        alwaysOfferTranscript = true,
                        transcriptLabel = "Leer resultado y progreso",
                        modifier = Modifier.testTag("lesson_result_audio")
                    )
                    if (!retrying) Text("Puedes repetir esta práctica las veces que quieras. No modifica tus notas ni tus Koins.")
                    if (missed.isNotEmpty()) {
                        if (supportsGuide) {
                            OutlinedButton(
                                onClick = { beginReview(true) },
                                modifier = Modifier.fillMaxWidth().testTag("lesson_teacher_review")
                            ) { Text("Repasar con Mochi Profesor") }
                        }
                        Button(
                            onClick = { beginReview(false) },
                            modifier = Modifier.fillMaxWidth().testTag("lesson_retry_missed")
                        ) { Text("Repetir solo los retos fallados") }
                    }
                    if (missed.isNotEmpty() && returnLabel != null) {
                        Text("Al volver se conservarán los retos pendientes de esta práctica.")
                        TextButton(
                            onClick = onCompletedExit,
                            modifier = Modifier.testTag("lesson_discard_review")
                        ) { Text("Salir y descartar este repaso") }
                    }
                    if (onPracticeWithMochi != null) {
                        reviewNotice?.let { Text(it, modifier = Modifier.testTag("lesson_pending_review")) }
                        Button(
                            onClick = {
                                leave()
                                onPracticeWithMochi()
                            },
                            modifier = Modifier.fillMaxWidth().testTag("lesson_practice_mochi")
                        ) {
                            Text(if (reviewNotice != null) "Hacer el repaso pendiente con Mochi" else "Practicar con Mochi")
                        }
                    }
                    if (onMockExam != null) {
                        TextButton(
                            onClick = {
                                leave()
                                onMockExam()
                            },
                            modifier = Modifier.fillMaxWidth().testTag("lesson_mock_exam")
                        ) { Text("Hacer un simulacro sin nota") }
                    }
                    for (index in missed) {
                        val question = lesson.questions.getOrNull(index) ?: continue
                        Text("Repasa el reto ${index + 1}", style = MaterialTheme.typography.titleMedium)
                        question.passage?.let { Text(it) }
                        Text(question.prompt)
                        Text("Respuesta correcta: ${question.choices[question.correctIndex]}")
                        Text(question.explanation)
                        NarrationControl(text = question.reviewSpeech(), group = resultVoice,
                            speedState = speed, label = "Escuchar repaso del reto ${index + 1}")
                    }
                }
            }
        }
        Button(
            onClick = {
                when {
                    recalling -> revealed = true
                    stage < 0 -> stage = 0
                    stage >= total -> leave()
                    !checked && selected >= 0 -> {
                        checked = true
                        if (selected == lesson.questions[order[stage]].correctIndex) correct++
                        else {
                            val index = order[stage]
                            missed = missed + index
                            if (supportsGuide) errors = errors.copyOf().also { it[index] = selected }
                        }
                    }
                    checked -> stage++
                }
            },
            enabled = stage < 0 || stage >= total || selected >= 0,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("offline_next")
        ) {
            Text(when {
                recalling -> "Ver concepto y ejemplo"
                stage < 0 -> "Comenzar práctica"
                stage >= total -> returnLabel ?: "Volver a biblioteca"
                checked -> "Continuar"
                else -> "Comprobar"
            })
        }
    }
}

@Composable
private fun BudgetExample(speed: MutableState<Float>, group: NarrationGroup? = null) {
    var extra by rememberSaveable { mutableStateOf(false) }
    val income = OpenMaicVerifiedBudget.income
    val expenses = OpenMaicVerifiedBudget.expenses
    val remaining = income - expenses
    val reserve = OpenMaicVerifiedBudget.initialReserve + (if (extra) 50 else 0)
    val available = remaining - reserve
    Text("¿Qué cambia si reservas 50 más?", style = MaterialTheme.typography.titleSmall)
    Text("De $income de ingresos, $expenses cubren gastos. Así se reparten los $remaining restantes.")
    val colors = MaterialTheme.colorScheme
    Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text("Reserva: $reserve")
        Surface(Modifier.fillMaxWidth(reserve / remaining.toFloat()).height(10.dp), color = colors.primary) {}
        Text("Disponible: $available")
        Surface(Modifier.fillMaxWidth(available / remaining.toFloat()).height(10.dp), color = colors.tertiary) {}
    }
    OutlinedButton(onClick = { extra = !extra }) {
        Text(if (extra) "Volver al ejemplo" else "Reservar 50 más")
    }
    NarrationControl(
        text = "Después de los gastos quedan $remaining. Reservas $reserve y tienes $available disponibles.",
        label = "Escuchar reparto", group = group, speedState = speed, transcriptLabel = "Leer reparto", tagPrefix = "balance",
        alwaysOfferTranscript = true
    )
}

@Composable
private fun SavingsExample(speed: MutableState<Float>, group: NarrationGroup, guided: Boolean = false) {
    val original = OpenMaicVerifiedSavings.balances
    var reduced by rememberSaveable { mutableStateOf(false) }
    val balances = if (!reduced) original else remember {
        generateSequence(original.first()) { saved ->
            if (saved >= original.last()) null else minOf(saved + 20, original.last())
        }.toList()
    }
    var week by rememberSaveable { mutableIntStateOf(0) }
    val saved = balances[week]
    val goal = balances.last()
    val finished = week == balances.lastIndex
    Text("Ahorro para la bicicleta", style = MaterialTheme.typography.titleSmall)
    Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text(if (week == 0) "Ahorro inicial" else "Semana $week · Aporte: ${saved - balances[week - 1]}")
        Text("Ahorrado: $saved de $goal")
        Box(Modifier.fillMaxWidth()) {
            Surface(Modifier.fillMaxWidth().height(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {}
            Surface(Modifier.fillMaxWidth(saved / goal.toFloat()).height(10.dp), color = MaterialTheme.colorScheme.primary) {}
        }
        Text(if (finished) "¡Meta alcanzada!" else "Faltan ${goal - saved}")
    }
    if (guided) {
        OutlinedButton(onClick = { reduced = !reduced; week = 0 }) {
            Text(if (reduced) "Reiniciar con 30 por semana" else "Reiniciar con 20 por semana")
        }
    }
    OutlinedButton(onClick = { week = (week + 1) % balances.size }) {
        Text(if (finished) "Volver al inicio del ahorro" else "Avanzar una semana")
    }
    val contribution = if (week == 0) "Ahorro inicial." else
        "Semana $week. Aportaste ${saved - balances[week - 1]}."
    val status = if (finished) "¡Meta alcanzada!" else "Te faltan ${goal - saved}."
    NarrationControl(
        text = "$contribution Llevas $saved de $goal. $status",
        label = "Escuchar ahorro", group = group, speedState = speed, transcriptLabel = "Leer ahorro", tagPrefix = "balance",
        alwaysOfferTranscript = true
    )
}

@Composable
private fun TicketEquation(speed: MutableState<Float>, initialStep: Int = 0, group: NarrationGroup? = null) {
    val fee = OpenMaicVerifiedEquations.ticketFee
    val total = OpenMaicVerifiedEquations.ticketTotal
    val subtotal = total - fee
    val price = subtotal / 3
    var step by rememberSaveable(initialStep) { mutableIntStateOf(initialStep) }
    val (operation, result, explanation) = when (step) {
        0 -> Triple("x + x + x + $fee", "3x + $fee = $total",
            "Tres entradas del mismo precio más un cargo de $fee cuestan $total. ¿Cómo eliminas el cargo?")
        1 -> Triple("3x + $fee − $fee = $total − $fee", "3x = $subtotal",
            "Restamos $fee a ambos lados. Las tres entradas cuestan $subtotal en total.")
        2 -> Triple("3x ÷ 3 = $subtotal ÷ 3", "x = $price",
            "Dividimos ambos lados entre tres. Cada entrada cuesta $price.")
        else -> Triple("3 × $price + $fee = $total", "$total = $total",
            "Sustituimos equis por $price. Tres veces $price más $fee da $total. La igualdad se cumple.")
    }
    Text("¿Cuánto cuesta cada entrada?", style = MaterialTheme.typography.titleMedium)
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(operation, style = MaterialTheme.typography.titleMedium)
            Text(result, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
    Text(explanation, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    OutlinedButton(onClick = { step = (step + 1) % 4 }) {
        Text(when (step) {
            0 -> "Restar $fee a ambos lados"
            1 -> "Dividir ambos lados entre 3"
            2 -> "Comprobar el precio"
            else -> "Reiniciar ecuación"
        })
    }
    NarrationControl(text = explanation, speedState = speed, label = "Escuchar paso", group = group,
        transcriptLabel = "Leer paso", tagPrefix = "ticket", alwaysOfferTranscript = true)
}

@Composable
private fun WaterCycleExample(speed: MutableState<Float>, initialPanel: Int = 0, group: NarrationGroup? = null) {
    val comic = WaterJourneyComic.content
    var index by rememberSaveable(initialPanel) { mutableIntStateOf(initialPanel) }
    val panel = comic.panels[index]
    val caption = (listOfNotNull(panel.narration) + panel.dialogues.map { it.text }).joinToString(" ")
    Text(comic.title, style = MaterialTheme.typography.titleMedium)
    Text("El agua de un lago también se evapora como la del charco. Sigue su recorrido con Mochi.")
    WaterJourneyArt(panel)
    val position = "Viñeta ${index + 1} de ${comic.panels.size}"
    Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text(position, style = MaterialTheme.typography.labelLarge)
        Text(caption)
    }
    OutlinedButton(onClick = { index = (index + 1) % comic.panels.size }) {
        Text(if (index == comic.panels.lastIndex) "Repetir recorrido" else "Siguiente viñeta")
    }
    NarrationControl(
        text = "$position. ${panel.sceneDescription} $caption",
        label = "Escuchar viñeta", speedState = speed, transcriptLabel = "Leer viñeta",
        tagPrefix = "water_panel", group = group, alwaysOfferTranscript = true
    )
}

@Composable
internal fun RecallPrompt(
    recallPrompt: com.example.domain.pedagogy.LessonRecall,
    id: String,
    speed: MutableState<Float>? = null
) {
    var showHint by rememberSaveable(id) { mutableStateOf(false) }
    Text(recallPrompt.question, modifier = Modifier.testTag("lesson_recall"))
    Text("Puedes pensarlo o decirlo en voz alta. No se registra ni se califica.")
    TextButton(onClick = { showHint = !showHint },
        modifier = Modifier.testTag("lesson_toggle_hint")) {
        Text(if (showHint) "Ocultar pista" else "Ver una pista")
    }
    if (showHint) Text(recallPrompt.hint, modifier = Modifier.testTag("lesson_hint")
        .semantics { liveRegion = LiveRegionMode.Polite })
    val script = if (showHint && recallPrompt == OpenMaicVerifiedFractions.card.recall) {
        var stacked by rememberSaveable(id) { mutableStateOf(false) }
        FractionSheets(stacked) { stacked = !stacked }
        if (stacked) "${recallPrompt.question} Hojas superpuestas. $STACKED_SHEETS_DESCRIPTION"
        else recallPrompt.speech(true)
    } else recallPrompt.speech(showHint)
    NarrationControl(text = script.spokenNotation(),
        alwaysOfferTranscript = true,
        label = if (showHint) "Escuchar pregunta y pista" else "Escuchar pregunta",
        speedState = speed)
}

internal fun reviewActivity(id: String, index: Int, choice: Int): String = when (id) {
    "equations" -> "Usa el ejemplo de las entradas como balanza. Explica qué haces en ambos lados."
    "problem_solving" -> "En el ejemplo puedes gastar hasta 8 y debes llegar antes de las nueve. Cambia el coste y el retraso para comprobar ambos límites."
    "main-idea" -> "Comprueba qué acciones aparecen en el relato. Después explica qué tenían en común sin enumerarlas todas."
    "ecosystem" -> "Sigue las flechas del jardín. Explica de dónde obtiene energía cada organismo y qué ocurre cuando pasa al siguiente."
    "water_cycle" -> "Observa la viñeta de Mochi. ¿Dónde estaba el agua antes y dónde está ahora? Describe si cambió de estado."
    "first_aid" -> "Simula el aviso de un cable caído. Mantente lejos del cable y de la persona. Llama a emergencias desde un lugar seguro y describe solo lo que ves."
    "citizenship" -> "La biblioteca del barrio estudia abrir los sábados. Decide cómo escuchar al vecindario, comparar horarios y comprobar el resultado."
    "digital_safety" -> "Practica con el aviso de la beca. Explica cómo verificarlo y cómo proteger al grupo."
    "savings" -> when (index) {
        0 -> if (choice == 1) "Observa el ahorro inicial. ¿Qué parte del precio ya está cubierta?"
            else "Cuando ahorras más, ¿aumenta o disminuye lo que falta?"
        1 -> if (choice == 0) "Avanza cuatro semanas en el ejemplo de la bicicleta. ¿Ya alcanzaste la meta?"
            else "Busca la primera semana en que alcanzas la meta. ¿Necesitas seguir aportando?"
        else -> if (choice == 0) "Prueba con 20 por semana. ¿Qué ocurre con el plazo?"
            else "Prueba con 20 por semana para respetar el nuevo límite sin recortar gastos necesarios."
    }
    "budget" -> "Prueba con el presupuesto de ejemplo. Observa cuánto queda disponible al aumentar la reserva."
    else -> "Compara las hojas y explica qué cantidad se mantiene antes de responder."
}

private val guidedDecisions = setOf("digital_safety", "citizenship", "first_aid")
private val guidedLessons = setOf("fractions", "equations", "budget", "savings", "water_cycle", "ecosystem", "main-idea", "problem_solving") + guidedDecisions

/** Keep the reviewed questions and scoring intact. Only the next review cue changes. */
internal fun OfflineLearningLibrary.Lesson.withReviewHints(errors: IntArray): OfflineLearningLibrary.Lesson {
    if (card.id !in guidedLessons) return this
    return copy(questions = questions.mapIndexed { index, question ->
        val choice = question.choices.getOrNull(errors.getOrNull(index) ?: -1)
        if (errors.getOrNull(index) == question.correctIndex) return@mapIndexed question
        val hint = if (card.id == "water_cycle") when (choice) {
            "Infiltración" -> "El patio es impermeable. Si el agua no atraviesa el suelo, ¿hacia dónde señalan las flechas del lago?"
            "Congelación" -> "Al congelarse el agua forma hielo. ¿Qué pasa en la superficie del lago cuando recibe energía del sol?"
            "Precipitación" -> "Las gotas de la nube todavía no caen. ¿Cómo pasó el vapor a formar esas gotas?"
            "Evaporación" -> "Al evaporarse, el agua líquida se vuelve vapor. En la nube ocurre el cambio inverso. ¿Cómo se llama?"
            "Una camiseta se seca" -> "Al secarse la tela, el agua pasa al aire. Busca el recorrido desde una nube hasta el suelo."
            "Se empaña un espejo" -> "Las gotas se forman sobre el espejo. ¿Qué opción muestra agua que cae de una nube, incluso en estado sólido?"
            else -> null
        } else when (choice) {
            "Usa el logotipo del servicio" -> "Un logotipo se puede copiar. ¿Qué te pide entregar el supuesto agente?"
            "Escribe en horario laboral" -> "La hora del mensaje no identifica al agente. Busca una petición que ponga en riesgo tu acceso."
            "Llamar al número del correo" -> "¿Quién eligió ese teléfono? Busca un canal que conocías antes de recibir el aviso."
            "Responder al mismo correo" -> "La respuesta vuelve a quien envió el aviso. ¿Cómo consultarías el cobro por tu cuenta?"
            "Reenviarlo a todo el grupo" -> "El enlace también llegaría al grupo. Busca una herramienta del correo para avisar al proveedor."
            "Responder al remitente" -> "El remitente recibiría tu respuesta. ¿Qué opción avisa directamente al proveedor del correo?"
            "Contar las ausencias como votos a favor" -> "Una ausencia no expresa una opinión. ¿Cómo recogerías la propuesta de alguien que trabaja durante la reunión?"
            "Decidir solo entre quienes llegaron primero" -> "Llegar primero depende del horario de cada persona. Busca una forma de participar antes de la reunión."
            "El tamaño del edificio" -> "El espacio indica cuántas personas caben. ¿Qué registro muestra cuántas entraron cada sábado?"
            "La cantidad de mensajes del grupo" -> "Una persona puede escribir varias veces sin visitar la biblioteca. ¿Cómo contarías las visitas de los sábados?"
            "Ocultar su propuesta" -> "¿Qué dificultad del horario podría pasar inadvertida si el barrio desconoce la propuesta?"
            "Publicar sus datos personales" -> "Protege la privacidad de la vecina. ¿Qué razones puedes comparar sin revelar su identidad?"
            "Tocar el cable para comprobarlo" -> "El cable puede tener corriente aunque no veas chispas. No lo toques. Mantente lejos y llama a emergencias desde un lugar seguro."
            "Acercarte para tomar una fotografía" -> "Acercarte te expone a una descarga. Mantén la distancia y avisa a emergencias sin perder tiempo tomando fotos."
            "Una suposición sobre la causa" -> "Describe lo que ves desde un lugar seguro. ¿Qué punto de referencia ayudaría al equipo a llegar?"
            "La historia del barrio" -> "El equipo necesita encontrar el sitio ahora. Indica la calle, una referencia cercana y el peligro visible."
            "Inventar una respuesta aproximada" -> "Una suposición puede confundir al equipo. Explica qué dato desconoces y sigue las instrucciones desde un lugar seguro."
            "Entrar en la zona de riesgo" -> "Mantente fuera de la zona de peligro. Explica al operador qué no puedes comprobar sin exponerte."
            "Ave" -> "El ave necesita comer orugas. ¿Qué organismo fabrica azúcares con la luz del sol?"
            "Oruga" -> "La oruga consume hojas. Sigue la flecha hacia atrás para encontrar quién produce ese alimento."
            "Al fabricar luz solar" -> "La luz viene del Sol. ¿Cómo llega a la oruga la energía que la planta almacenó en sus hojas?"
            "Al producir minerales" -> "Los minerales no aportan energía alimentaria a la oruga. Observa qué come en el jardín."
            "Se multiplica indefinidamente" -> "La oruga usa energía para vivir. ¿Puede el ave recibir más energía de la que contenía su alimento?"
            "Desaparece toda de inmediato" -> "El ave obtiene energía al comer la oruga. ¿En qué forma se libera parte de la energía al ambiente?"
            "Había varios residuos" -> "Los residuos son un detalle. ¿Qué propósito compartían la limpieza y el cuidado de las zonas verdes?"
            "Se clasificaron materiales" -> "Esa frase cuenta una sola tarea. Busca una idea que también incluya las demás acciones del barrio."
            "Contradice el mensaje" -> "¿Clasificar materiales dificulta la limpieza o ayuda a organizarla?"
            "Es necesariamente el título" -> "Localiza la frase dentro del relato. ¿Qué hicieron los vecinos además de clasificar materiales?"
            "Sí, siempre" -> "Omite la clasificación de materiales. ¿Todavía puedes explicar para qué se reunieron los vecinos?"
            "Solo si tiene más de una oración" -> "Prueba a resumir en una oración y luego en dos. ¿Qué mensaje se conserva en ambas versiones?"
            "Cuesta 9 y llega a las ocho" -> "Llegas con tiempo. ¿Cuánto dinero te faltaría si solo llevas 8?"
            "Cuesta 5 y llega a las nueve" -> "El dinero alcanza. Compara llegar a las nueve en punto con llegar antes de las nueve."
            "La que llega a las ocho y cincuenta" -> "Te quedan diez minutos. ¿Qué otra ruta toleraría un retraso de veinte minutos?"
            "La que llega a las ocho y cuarenta" -> "Te quedan veinte minutos. ¿Hay una llegada que deje el doble de margen?"
            "Mirar solo el precio" -> "Prueba un retraso de diez minutos. ¿Qué ruta deja de servir aunque el precio siga igual?"
            "Dar por hecho que tarda lo mismo" -> "Un cambio de ruta puede añadir esperas y otro pasaje. ¿Qué dos datos necesitas actualizar?"
            "1100" -> "Sumaste el límite de la tarjeta al salario. Separa el dinero prestado del que recibes por trabajar."
            "500" -> "Un límite de crédito sin usar no es un gasto. Identifica cuánto recibes por tu trabajo."
            "180" -> "Ya descontaste los gastos. Ahora separa la reserva antes de decidir cuánto gastar."
            "230" -> "La reserva sale del saldo restante. Observa qué ocurre con el disponible cuando apartas más."
            "Comprar por 120 y pedir prestados 30" -> "Pedir prestado genera deuda. Resta el gasto necesario y ajusta la compra al dinero restante."
            "Sacar 30 de la reserva" -> "Mantén la reserva intacta. ¿Cuánto puedes gastar después de cubrir el imprevisto?"
            "Sumar 5 a ambos lados" -> "Sumar cinco conserva la igualdad, pero aumenta el término que quieres quitar. ¿Qué operación lo lleva a cero?"
            "Restar 5 solo a la izquierda" -> "Si quitas cinco de un plato de la balanza, ¿qué debes quitar del otro para mantener el equilibrio?"
            "3,5" -> "Para deshacer una resta, busca la operación opuesta. ¿Qué debes hacer con el tres antes de dividir?"
            "20" -> "Llegaste al valor de cuatro veces la incógnita. ¿Cómo obtienes el valor de una sola?"
            "2 × (9 + 4) = 26" -> "El paréntesis duplica también el envío. ¿Qué parte del pedido se cobra una sola vez?"
            "9 + 4 = 13" -> "Contaste un solo cuaderno. Reúne el precio de los dos antes de agregar el envío."
            "3/4" -> "Colorea tres de cuatro partes iguales. ¿Queda la misma cantidad coloreada que sin colorear?"
            "2/3" -> "Si dos partes de tres están marcadas, ¿cuántas quedan libres? Compara ambas cantidades."
            "Tienen los mismos números" -> "Los números escritos son distintos. Compara la superficie que cubren sobre dos hojas iguales."
            "1/4" -> "Imagina media arepa. Divide cada mitad en dos partes iguales y cuenta cuántos cuartos cubren la mitad inicial."
            "2/9" -> "Cambiaste solo el denominador. Si cada tercio se divide en tres, ¿cuántos trozos salen de los dos tercios marcados?"
            "6/3" -> "Cambiaste solo el numerador. Multiplica también el denominador por tres para conservar la cantidad."
            "5/6" -> "Prueba con una multiplicación. Usa el mismo factor arriba y abajo en lugar de sumar tres."
            "Sus denominadores son iguales" -> "Compara el 6 y el 2. Dibuja dos barras iguales y marca la mitad de cada una con divisiones diferentes."
            else -> null
        }
        if (hint == null) question else question.copy(reviewHint = hint)
    })
}
