package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.platform.LocalContext
import com.example.BuildConfig
import com.example.data.ai.AdaptiveLessonDraft
import com.example.data.ai.LocalGuidedLesson
import com.example.data.ai.LocalLessonFormatPolicy
import com.example.data.ai.createExperimentalLocalTutor
import com.example.data.preferences.LocalLessonEvidence
import com.example.data.model.VirtualPet
import com.example.ui.components.manga.MangaStudioReader
import com.example.ui.components.manga.StudioLearningContext
import com.example.ui.components.manga.StudioLibrary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun OfflineLessonReader(id: String, onExit: () -> Unit, modifier: Modifier = Modifier, onIndependentSuccess: ((String, Boolean) -> Unit)? = null, hintsRemaining: Int = 0, onUseHint: (() -> Boolean)? = null, onPracticeResult: ((String,Int,Int,Boolean,Boolean) -> Boolean)? = null, preferredApproach: String? = null, onCompleted: ((String) -> Unit)? = null, suggestedFormat: String? = null, secondaryApproach: String? = null, experimentalAge: Int? = null, studioProfile: String? = null, studioEvidence: LocalLessonEvidence? = null, pet: VirtualPet? = null) {
    val lesson = remember(id) { OfflineLearningLibrary.open(id) } ?: return
    val interactionContext = LocalContext.current
    val supportsSimulation = id in OfflineSimulationRules.supported
    val presentations = remember(id) { OfflineStudyPresentations.available(id) }
    val formats = (if (supportsSimulation) setOf("concept", "example", "recall", "simulation") else setOf("concept", "example", "recall")) + presentations.map { it.first }
    val recommendedFormat = LocalLessonFormatPolicy.choose(formats,preferredApproach,secondaryApproach,suggestedFormat)
    var lessonFormat by rememberSaveable(id) { mutableStateOf(recommendedFormat) }
    var studioOpen by rememberSaveable(id) { mutableStateOf(false) }
    var stage by rememberSaveable(id) { mutableIntStateOf(-1) }
    var selected by rememberSaveable(id, stage) { mutableIntStateOf(-1) }
    var checked by rememberSaveable(id, stage) { mutableStateOf(false) }
    var correct by rememberSaveable(id) { mutableIntStateOf(0) }
    var missedMask by rememberSaveable(id) { mutableIntStateOf(0) }
    var retryMask by rememberSaveable(id) { mutableIntStateOf(0) }
    var reviewing by rememberSaveable(id) { mutableStateOf(false) }
    var showHelp by rememberSaveable(id, stage) { mutableStateOf(false) }
    var usedHelp by rememberSaveable(id) { mutableStateOf(false) }
    var eliminated by rememberSaveable(id, stage, reviewing) { mutableIntStateOf(-1) }
    var hintError by rememberSaveable(id, stage, reviewing) { mutableStateOf(false) }
    var resultError by rememberSaveable(id) { mutableStateOf(false) }
    val questionIndices = if (reviewing) lesson.questions.indices.filter { retryMask and (1 shl it) != 0 } else lesson.questions.indices.toList()
    val total = questionIndices.size
    val studioId = StudioLibrary.forLesson(id)
    if (studioOpen && studioId != null) {
        MangaStudioReader(studioId, studioProfile,
            StudioLearningContext(id, preferredApproach, secondaryApproach, suggestedFormat, studioEvidence, experimentalAge),
            onExit = { studioOpen = false }, modifier = modifier)
        return
    }
    val lessonScroll = rememberLazyListState()
    LaunchedEffect(id, stage, reviewing) { lessonScroll.scrollToItem(0) }
    Column(modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Disponible sin internet", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Text(lesson.card.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        LinearWavyProgressIndicator(progress = { stage.coerceIn(0, total).toFloat() / total.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = lessonScroll, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                stage < 0 -> {
                    item(key = "format_intro") {
                    MochiTeacherScene(pet, "Empezaremos con la forma de aprender que te ha servido. Puedes cambiarla cuando quieras.", heading = "Aprendamos juntos", narrate = true)
                    Spacer(Modifier.height(10.dp))
                    Text("Elige cómo practicar", style = MaterialTheme.typography.titleMedium)
                    Text("La sugerencia es flexible. Puedes probar otra forma sin cambiar tu diagnóstico.", style = MaterialTheme.typography.bodySmall)
                    }
                    items((listOf(
                        Triple("concept", "Concepto primero", "Lee la explicación y luego aplica un ejemplo."),
                        Triple("example", "Ejemplo primero", "Comienza con una situación y después revisa la idea."),
                        Triple("recall", "Reto de memoria", "Intenta recordar el tema antes de consultar la explicación.")
                    ) + (if (supportsSimulation) listOf(Triple("simulation", "Simulación interactiva", "Cambia valores y observa qué sucede.")) else emptyList()) + presentations), key = { it.first }) { (key, label, description) ->
                        Surface(onClick = { KianiUiAudio.play(interactionContext, "select"); lessonFormat = key }, shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(if (lessonFormat == key) 2.dp else 1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = if (lessonFormat == key) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth().testTag("offline_format_$key")) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = lessonFormat == key, onClick = null)
                                Column(Modifier.weight(1f)) {
                                    Text(label, fontWeight = FontWeight.Bold)
                                    Text(description, style = MaterialTheme.typography.bodySmall)
                                    if (key == recommendedFormat)
                                        Text("Sugerido", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    item(key = "lesson_extras") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (BuildConfig.DEBUG && (experimentalAge ?: 0) >= 18 && lessonFormat !in setOf("recall", "comic")) {
                        key(id,lessonFormat,experimentalAge) {
                            AdaptiveDraftPanel(id,lessonFormat,requireNotNull(experimentalAge))
                        }
                    }
                    val guide = when (lessonFormat) {
                        "simulation" -> "Prueba distintos valores y observa cómo cambia el resultado. Después explica lo que descubriste."
                        "reading" -> "Lee por partes. Al terminar cada sección, intenta explicar su idea principal con tus palabras."
                        "debate" -> "Escucha las dos posturas y distingue sus argumentos de las evidencias."
                        "visual" -> "Explora los elementos del esquema y descubre cómo se relacionan."
                        "comic" -> "Sigue las escenas del capítulo y toma decisiones a medida que avanza la historia."
                        "example" -> "Primero veremos una situación concreta. Luego encontraremos la idea que explica lo que ocurre."
                        "recall" -> "Intenta recordar la idea antes de consultar una pista. No tienes límite de tiempo."
                        else -> "Veamos la idea central y luego cómo podemos aplicarla en una situación real."
                    }
                    MochiTeacherScene(pet, guide, heading = "Nuestra forma de aprender")
                    if (lessonFormat == "simulation" && supportsSimulation) OfflineLessonSimulation(id)
                    if (presentations.any { it.first == lessonFormat }) OfflineStudyPresentation(lesson, lessonFormat) { studioOpen = true }
                    val exampleFirst = lessonFormat == "example" || lessonFormat == "simulation"
                    val order = when (lessonFormat) {
                        "recall", "reading" -> emptyList()
                        "example", "simulation" -> listOf(true,false)
                        else -> listOf(false,true)
                    }
                    if (lessonFormat == "recall") Text("Comienza el reto sin ver la explicación. Si necesitas ayuda, puedes abrirla en cualquier pregunta.")
                    else NarrationControl(text = (if (exampleFirst) lesson.example + "\n" + lesson.intro else lesson.intro + "\n" + lesson.example), label = "Escuchar clase")
                    order.forEach { example ->
                        Surface(shape = RoundedCornerShape(22.dp), color = if (example) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (example) "Un ejemplo cercano" else "El concepto", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(if (example) lesson.example else lesson.intro, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                    if (lessonFormat != "recall") GuidedPracticePanel(id)
                    }
                    }
                }
                stage < total -> {
                    val q = lesson.questions[questionIndices[stage]]
                    item(key = "question_header_$stage") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${if (reviewing) "Repaso" else "Reto"} ${stage + 1} de $total", style = MaterialTheme.typography.labelLarge)
                    MochiTeacherScene(pet, q.prompt, heading = "Tu reto")
                    NarrationControl(text = q.prompt + ". " + q.choices.joinToString(". "), label = "Escuchar reto")
                    if (!checked) {
                        TextButton(onClick = { showHelp = !showHelp; if (showHelp) usedHelp = true }) { Text(if (showHelp) "Ocultar apoyo" else "Necesito una pista") }
                        if (showHelp) {
                            Text("Recuerda el concepto", fontWeight = FontWeight.Bold)
                            Text(lesson.intro)
                            Text(lesson.example, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (onUseHint != null && q.choices.size >= 3 && eliminated < 0) {
                            OutlinedButton(enabled = hintsRemaining > 0, onClick = {
                                if (onUseHint()) {
                                    eliminated = q.choices.indices.first { it != q.correctIndex }
                                    if (selected == eliminated) selected = -1
                                    usedHelp = true
                                    hintError = false
                                } else hintError = true
                            }, modifier = Modifier.fillMaxWidth().testTag("offline_extra_hint")) { Text("Descartar una opción · $hintsRemaining pistas") }
                            if (hintError) Text("No se pudo utilizar la pista. Intenta de nuevo.", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    }
                    }
                    itemsIndexed(q.choices, key = { index, _ -> "option_${stage}_$index" }) { index, option ->
                        val right = checked && index == q.correctIndex
                        val wrong = checked && selected == index && !right
                        Surface(onClick = { KianiUiAudio.play(interactionContext, "select"); selected = index }, enabled = !checked && index != eliminated,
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
                                Text(if (index == eliminated) "$option · descartada" else option, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            }
                        }
                    }

                }
                else -> {
                    item(key = "practice_result") {
                    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PetAvatarView(pet = pet, size = 118.dp, animateFloat = false, previewEmoteId = "v2_emote_22")
                                Text("Práctica completada", style = MaterialTheme.typography.headlineSmall)
                                Text("$correct de $total respuestas correctas", style = MaterialTheme.typography.titleLarge)
                            }
                            KianiCelebration(1, Modifier.matchParentSize(), large = true)
                        }
                    }
                    Text(if (correct == total) "Puedes explorar otro tema o volver a practicar." else "Te recomendamos repasar el ejemplo y volver a intentar las preguntas con calma.")
                    }
                    if (missedMask != 0) {
                        item { Text("Repasa estas ideas", fontWeight = FontWeight.Bold) }
                        items(lesson.questions.indices.filter { missedMask and (1 shl it) != 0 }, key = { "missed_$it" }) { index ->
                            val question = lesson.questions[index]
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(question.prompt, style = MaterialTheme.typography.titleSmall)
                                Text(question.explanation, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        item { OutlinedButton(onClick = {
                            retryMask = missedMask
                            missedMask = 0
                            correct = 0
                            selected = -1
                            checked = false
                            reviewing = true
                            // Corrective review follows the displayed explanations and answer keys.
                            usedHelp = true
                            stage = 0
                        }, modifier = Modifier.fillMaxWidth().testTag("offline_targeted_review")) {
                            Text("Practicar solo las preguntas pendientes")
                        } }
                    }
                    item { Text(if (reviewing) "Este repaso guiado refuerza los errores. Para completar una misión independiente, vuelve a abrir la clase y responde todos los retos sin ayuda." else if (onCompleted == null && onPracticeResult == null) "Puedes repetir esta práctica las veces que quieras. No modifica tus notas ni tus Koins." else "Tu primera práctica se registra en este dispositivo. Las misiones diarias requieren respuestas correctas sin ayuda y se premian una sola vez al día.") }
                }
            }
        }
        if (resultError) Text("No se pudo guardar el resultado. Reintenta para conservar tu avance y tus recompensas.", color = MaterialTheme.colorScheme.error)
        if (checked && stage in 0 until total) {
            val q = lesson.questions[questionIndices[stage]]
            Column(Modifier.fillMaxWidth().heightIn(max = 200.dp).verticalScroll(rememberScrollState())) {
                MochiTeacherScene(pet, q.explanation, heading = if (selected == q.correctIndex) "¡Bien hecho!" else "Revisemos el concepto", positive = selected == q.correctIndex)
            }
        }
        QuizAppAction(
            onClick = {
                val correctNow = stage in 0 until total && !checked && selected == lesson.questions[questionIndices[stage]].correctIndex
                KianiUiAudio.play(interactionContext, if (correctNow) "celebrate" else "confirm")
                when {
                    stage < 0 -> stage = 0
                    stage >= total -> onExit()
                    !checked && selected >= 0 -> {
                        checked = true
                        val originalIndex = questionIndices[stage]
                        if (selected == lesson.questions[originalIndex].correctIndex) {
                            correct++
                        } else missedMask = missedMask or (1 shl originalIndex)
                    }
                    checked -> {
                        if (stage + 1 == total && onPracticeResult != null) {
                            if (onPracticeResult(id,correct,total,usedHelp,reviewing)) {
                                stage++
                                KianiUiAudio.play(interactionContext, "celebrate")
                                resultError = false
                            } else resultError = true
                        } else {
                            stage++
                            if (stage == total) {
                                if (correct == total && !usedHelp && !reviewing) onIndependentSuccess?.invoke(id, false)
                                if (!reviewing) onCompleted?.invoke(id)
                            }
                        }
                    }
                }
            },
            enabled = stage < 0 || stage >= total || selected >= 0,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("offline_next")
        ) {
            Text(when {
                stage < 0 -> "Comenzar práctica"
                stage >= total -> "Volver a biblioteca"
                checked -> "Continuar"
                else -> "Comprobar"
            })
        }
    }
}


/** Uses the existing local model; original lesson, quiz and reward logic remain independent. */
@Composable
private fun AdaptiveDraftPanel(id: String, format: String, age: Int) {
    val context = LocalContext.current.applicationContext
    val model = remember(context) { createExperimentalLocalTutor(context,remoteConfigured = false) }
    if (model == null) return
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<AdaptiveLessonDraft.Draft?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp),verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Clase adaptada con IA local · experimental",style = MaterialTheme.typography.titleMedium)
            Text("Genera un objetivo, explicación, ejemplo, actividad y repaso sobre este tema y formato. Solo para pruebas privadas de adultos; no sustituye el material base ni cambia tus resultados.",style = MaterialTheme.typography.bodySmall)
            OutlinedButton(enabled = !busy,onClick = {
                busy = true
                draft = null
                message = null
                job = scope.launch {
                    try {
                        draft = withContext(Dispatchers.Default) { AdaptiveLessonDraft.generate(model,age,id,format) }
                        if (draft == null) message = "No hay un borrador válido. Comprueba el modelo en Tutor Kiani o continúa con la clase original."
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { message = "No se pudo generar el borrador local. La clase original sigue disponible." }
                    finally { busy = false }
                }
            },modifier = Modifier.fillMaxWidth()) { Text("Generar clase adaptada") }
            if (busy) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                TextButton(onClick = { job?.cancel() }) { Text("Cancelar generación") }
            }
            message?.let { Text(it,style = MaterialTheme.typography.bodySmall) }
            draft?.let {
                Text("Borrador generado · comprueba la información",style = MaterialTheme.typography.labelMedium)
                Text("Objetivo de aprendizaje",fontWeight = FontWeight.Bold)
                Text(it.objective)
                Text("Explicación",fontWeight = FontWeight.Bold)
                Text(it.explanation)
                Text("Ejemplo",fontWeight = FontWeight.Bold)
                Text(it.example)
                Text("Actividad sin calificación",fontWeight = FontWeight.Bold)
                Text(it.activity)
                Text("Repaso",fontWeight = FontWeight.Bold)
                Text(it.review)
            }
        }
    }
}


/** Optional ungraded practice stays available independently of any generative model. */
@Composable
private fun GuidedPracticePanel(id: String) {
    val plan = remember(id) { LocalGuidedLesson.open(id) } ?: return
    var expanded by rememberSaveable(id) { mutableStateOf(false) }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Práctica guiada sin internet", style = MaterialTheme.typography.titleMedium)
            Text(plan.objective, style = MaterialTheme.typography.bodyMedium)
            Text("Actividad opcional, sin calificación ni Koins.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth().testTag("offline_guided_practice")) {
                Text(if (expanded) "Ocultar actividad" else "Abrir actividad")
            }
            if (expanded) {
                Text(plan.activity, style = MaterialTheme.typography.bodyLarge)
                Text("Comprueba tu comprensión", fontWeight = FontWeight.Bold)
                Text(plan.review, style = MaterialTheme.typography.bodyMedium)
                NarrationControl(text = plan.activity + ". " + plan.review, label = "Escuchar actividad")
            }
        }
    }
}
