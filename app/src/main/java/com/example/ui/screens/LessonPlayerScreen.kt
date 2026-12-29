package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityKind
import com.example.data.model.LessonActivity
import com.example.data.model.VirtualPet
import com.example.data.repository.AssessmentOutcome
import com.example.ui.components.ColombianGradeBadge
import com.example.ui.components.MasteryBadge
import com.example.ui.components.MentiCard
import com.example.ui.components.LearningRichText
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.ui.components.RecallPrompt
import com.example.ui.components.OfflineLearningLibrary
import com.example.ui.components.NarrationControl
import com.example.ui.components.RecoveryExplanation
import com.example.domain.pedagogy.privateReflection
import com.example.ui.components.resultSpeech
import com.example.ui.components.reviewTiming
import com.example.ui.components.spokenNotation
import com.example.ui.components.ObjectiveAnswerRules
import com.example.ui.components.MochiAudio
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.components.PetAvatarView
import com.example.ui.components.triggerOptionalHaptic
import com.example.ui.theme.MentiAmber
import com.example.ui.viewmodel.LessonSessionUiState
import com.example.ui.viewmodel.resultReview
import java.util.Locale

@Composable
fun LessonPlayerScreen(
    state: LessonSessionUiState,
    pet: VirtualPet?,
    extraHintsAvailable: Long,
    passingGrade: Double,
    hapticsEnabled: Boolean,
    onBeginActivities: () -> Unit,
    onRequestHint: () -> Unit,
    onToggleAlternativeExample: () -> Unit,
    onEvaluateOpenAnswer: (String) -> Unit,
    onAdvanceActivity: (wasCorrect: Boolean, scoreFraction: Double, weakConcept: String?) -> Unit,
    onClose: () -> Unit,
    onRetrySave: (() -> Unit)? = null,
    onExtraHint: (() -> Unit)? = null
) {
    BackHandler { if (!state.extraHintPending) onClose() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top Close + Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    enabled = !state.extraHintPending,
                    modifier = Modifier.testTag("lesson_close_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Salir de la lección")
                }

                val total = state.lesson?.activities?.size?.coerceAtLeast(1) ?: 1
                val progress = when {
                    state.outcome != null -> 1f
                    state.showingIntro -> 0.08f
                    else -> ((state.currentActivityIndex + 1).toFloat() / total.toFloat()).coerceIn(0.1f, 1f)
                }
                val animatedProgress by animateFloatAsState(progress, tween(450), label = "lesson progress")
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                if (state.lesson != null && state.outcome == null) {
                    Text(
                        text = "${state.lesson.estimatedMinutes} min",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when {
                state.loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PetAvatarView(pet = pet, size = 100.dp)
                        Spacer(modifier = Modifier.height(20.dp))
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Preparando tu próxima aventura",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Elegimos ejemplos y actividades según lo que ya comprendes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                state.error != null && (state.lesson == null || onRetrySave != null) -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (state.lesson == null) "No pudimos generar la lección" else if (state.savedOutcome != null) "Práctica guardada" else "Guardado pendiente", style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        if (state.lesson != null && onRetrySave != null) {
                            Button(onClick = onRetrySave) { Text(if (state.savedOutcome != null) "Actualizar progreso" else "Reintentar guardado") }
                        }
                        Button(onClick = onClose, shape = RoundedCornerShape(16.dp)) {
                            Text("Volver a mi ruta")
                        }
                    }
                }

                state.outcome != null -> {
                    LessonOutcomeView(
                        outcome = state.outcome,
                        pet = pet,
                        passingGrade = passingGrade,
                        reviewSummary = state.resultReview(),
                        guided = state.lesson?.evaluationType == com.example.data.model.EvaluationType.MINITEST_ADAPTATIVO,
                        onDone = onClose
                    )
                }

                state.lesson != null && state.showingIntro -> {
                    val lesson = state.lesson
                    val attempt = state.attemptId
                    val recall = if (lesson.evaluationType == com.example.data.model.EvaluationType.REPASO_ESPACIADO &&
                        lesson.activities.firstOrNull()?.id == "local_0")
                        OfflineLearningLibrary.open(lesson.topicId)?.card?.recall else null
                    val reviewed = rememberSaveable { mutableStateOf<String?>(null) }
                    if (recall != null && attempt != null && reviewed.value != attempt) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Antes de repasar", style = MaterialTheme.typography.headlineSmall)
                            androidx.compose.runtime.key(attempt) { RecallPrompt(recall, attempt) }
                            Button(onClick = { reviewed.value = attempt },
                                modifier = Modifier.fillMaxWidth().testTag("recall_show_lesson")) {
                                Text("Ver explicación")
                            }
                        }
                    } else LessonMicroIntroView(
                        attempt = attempt,
                        pending = state.initialReviewIndices,
                        lesson = state.lesson,
                        pet = pet,
                        onStartPractice = onBeginActivities
                    )
                }

                state.lesson != null -> {
                    val activity = state.lesson.activities.getOrNull(state.currentActivityIndex)
                    if (activity != null) {
                        LessonActivityView(
                            activity = activity,
                            pet = pet,
                            stepNumber = state.currentActivityIndex + 1,
                            totalSteps = state.lesson.activities.size,
                            state = state,
                            extraHintsAvailable = extraHintsAvailable,
                            hapticsEnabled = hapticsEnabled,
                            onRequestHint = onRequestHint,
                            onExtraHint = onExtraHint,
                            onToggleAlternativeExample = onToggleAlternativeExample,
                            onEvaluateOpenAnswer = onEvaluateOpenAnswer,
                            onAdvance = onAdvanceActivity
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonMicroIntroView(
    attempt: String?,
    pending: List<Int>,
    lesson: com.example.data.model.GeneratedLesson,
    pet: VirtualPet?,
    onStartPractice: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                text = "${lesson.evaluationType.label} · ${lesson.estimatedMinutes} min",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Clase con Mochi", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(lesson.microIntroTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Comprende · Practica · Recuerda", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                PetAvatarView(pet = pet, size = 90.dp)
            }
        }

        if (lesson.learningObjective.isNotBlank()) {
            Text("Objetivo", style = MaterialTheme.typography.titleSmall)
            LearningRichText(content = lesson.learningObjective, style = MaterialTheme.typography.bodyMedium)
        }
        val speed = rememberSaveable { mutableStateOf(.95f) }
        NarrationControl(
            speedState = speed,
            text = listOf(lesson.microIntroTitle, lesson.learningObjective, lesson.microIntroBody, lesson.colombianExample)
                .filter { it.isNotBlank() }.joinToString("\n\n").spokenNotation(),
            label = "Escuchar clase"
        )
        MentiCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Idea clave",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                LearningRichText(content = lesson.microIntroBody, style = MaterialTheme.typography.bodyLarge)
            }
        }

        if (lesson.colombianExample.isNotBlank()) {
            MentiCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "En contexto colombiano",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LearningRichText(content = lesson.colombianExample, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PetAvatarView(pet = pet, size = 64.dp)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "“${lesson.petEncouragement}”",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (attempt != null && lesson.activities.firstOrNull()?.id?.startsWith("local_") == true) {
            val task = remember(lesson.topicId) { privateReflection(lesson.topicId) }
            if (task != null) androidx.compose.runtime.key(attempt, lesson.topicId) {
                RecoveryExplanation(task, speed, narrationTag = "lesson_reflection")
            }
        }

        if (pending.isNotEmpty()) {
            val order = pending.joinToString(", ") { (it + 1).toString() }
            Text(
                text = "Primero repasarás los retos pendientes de la lección ($order). " +
                    "La explicación opcional no cambia tu nota ni tus Koins.",
                modifier = Modifier.testTag("lesson_pending_order"),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = onStartPractice,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("lesson_start_practice_button")
        ) {
            Text(
                text = "¡A practicar! (${lesson.activities.size} actividades)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonActivityView(
    activity: LessonActivity,
    pet: VirtualPet?,
    stepNumber: Int,
    totalSteps: Int,
    state: LessonSessionUiState,
    extraHintsAvailable: Long,
    hapticsEnabled: Boolean,
    onRequestHint: () -> Unit,
    onExtraHint: (() -> Unit)? = null,
    onToggleAlternativeExample: () -> Unit,
    onEvaluateOpenAnswer: (String) -> Unit,
    onAdvance: (Boolean, Double, String?) -> Unit
) {
    val strategy = when (activity.kind) {
        ActivityKind.MATCH_PAIRS -> "Une primero la pareja más clara. Descarta esa opción antes de comparar las demás."
        ActivityKind.ORDER_STEPS -> "Busca el paso que puedes hacer sin completar ningún otro. Luego revisa qué paso depende de él."
        ActivityKind.TRUE_FALSE -> "Busca un caso que contradiga la frase. Si lo encuentras, la afirmación es falsa."
        ActivityKind.OPEN_ENDED -> "Escribe tu idea principal y añade un dato del reto que la respalde. Explica cómo se relacionan."
        ActivityKind.FILL_BLANK -> "Lee la frase completa con tu palabra y comprueba si conserva el sentido del texto."
        else -> "Compara dos opciones. Señala qué palabra cambia entre ellas y busca en el enunciado un dato que descarte una."
    }
    val context = LocalContext.current

    // Local interactive state keyed by activity.id + stepNumber so each activity resets cleanly
    var selectedChoice by remember(activity.id, stepNumber) { mutableStateOf("") }
    // Scope Android saved state to this prompt and attempt, even after recreation.
    var textAnswer by if (activity.kind == ActivityKind.OPEN_ENDED) {
        androidx.compose.runtime.key(state.attemptId, activity.id, stepNumber, activity.prompt) {
            rememberSaveable { mutableStateOf("") }
        }
    } else {
        remember(activity.id, stepNumber) { mutableStateOf("") }
    }
    val orderedSteps = remember(activity.id, stepNumber) { mutableStateListOf<String>() }
    val matchedPairs = remember(activity.id, stepNumber) { mutableStateMapOf<String, String>() }
    var selectedLeftPair by remember(activity.id, stepNumber) { mutableStateOf<String?>(null) }

    var checked by remember(activity.id, stepNumber) { mutableStateOf(false) }
    var isCorrect by remember(activity.id, stepNumber) { mutableStateOf(false) }

    val shuffledRights = remember(activity.id, stepNumber) {
        activity.matchPairs.map { it.right }.shuffled()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = activity.kind.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            Text(
                text = "Actividad $stepNumber de $totalSteps",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            text = activity.prompt,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        if (activity.contextCard.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = activity.contextCard,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        val readExplanation = checked && state.latestOpenGrade == null &&
            activity.kind == ActivityKind.MULTIPLE_CHOICE && activity.explanation.isNotBlank()
        // Read only visible content; never the answer key or hidden feedback.
        val speech = buildList {
            add(activity.prompt)
            if (activity.contextCard.isNotBlank()) add(activity.contextCard)
            when (activity.kind) {
                ActivityKind.MATCH_PAIRS -> {
                    add("Conceptos: " + activity.matchPairs.joinToString(". ") { it.left })
                    add("Opciones: " + shuffledRights.joinToString(". "))
                }
                ActivityKind.TRUE_FALSE -> add(activity.options.ifEmpty { listOf("Verdadero", "Falso") }.joinToString(". "))
                else -> if (activity.options.isNotEmpty()) add(activity.options.joinToString(". "))
            }
            if (state.showHint) add("Pista. ${activity.hint}")
            if (state.showExtraHint) add(strategy)
            if (readExplanation) add("Explicación. ${activity.explanation}")
            if ((state.showAlternativeExample || (readExplanation && !isCorrect)) &&
                activity.alternativeExample.isNotBlank()) add("Otro ejemplo. ${activity.alternativeExample}")
        }.joinToString("\n\n")
        NarrationControl(text = speech.spokenNotation(),
            alwaysOfferTranscript = state.showHint,
            transcriptLabel = if (state.showHint) "Leer reto y pista" else "Leer el reto",
            label = if (readExplanation) "Escuchar reto y explicación" else "Escuchar reto")

        // Render interactive control according to ActivityKind
        when (activity.kind) {
            ActivityKind.MULTIPLE_CHOICE,
            ActivityKind.CASE_SCENARIO,
            ActivityKind.TRUE_FALSE -> {
                val opts = activity.options.ifEmpty { listOf("Verdadero", "Falso") }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    opts.forEachIndexed { idx, opt ->
                        val isSelected = selectedChoice == opt
                        val isRightOpt = ObjectiveAnswerRules.matchesText(opt, activity.correctAnswer)
                        val bg = when {
                            checked && isRightOpt -> Color(0xFFD1FAE5)
                            checked && isSelected && !isRightOpt -> MaterialTheme.colorScheme.errorContainer
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val animatedBg by animateColorAsState(bg, tween(220), label = "answer color")
                        Surface(
                            onClick = { if (!checked) selectedChoice = opt },
                            enabled = !checked,
                            shape = RoundedCornerShape(18.dp),
                            color = animatedBg,
                            border = BorderStroke(
                                width = if (isSelected || (checked && isRightOpt)) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("activity_option_$idx")
                        ) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)) {
                                    Text(if (checked && isRightOpt) "✓" else ('A' + idx).toString(), modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontWeight = FontWeight.Bold)
                                }
                                Text(opt, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f),
                                    color = when {
                                        checked && isRightOpt -> Color(0xFF065F46)
                                        checked && isSelected -> MaterialTheme.colorScheme.onErrorContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    })
                            }
                        }
                    }
                }
            }

            ActivityKind.FILL_BLANK -> {
                OutlinedTextField(
                    value = textAnswer,
                    onValueChange = { if (!checked) textAnswer = it },
                    label = { Text("Completa la respuesta") },
                    placeholder = { Text("Escribe la palabra o expresión...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fill_blank_input")
                )
                if (activity.options.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activity.options.forEach { chipWord ->
                            OutlinedButton(
                                onClick = { if (!checked) textAnswer = chipWord },
                                shape = CircleShape
                            ) {
                                Text(chipWord)
                            }
                        }
                    }
                }
            }

            ActivityKind.ORDER_STEPS -> {
                Text(
                    text = "Toca los elementos en el orden correcto:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                // Selected order box
                MentiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (orderedSteps.isEmpty()) {
                            Text(
                                text = "Tu secuencia aparecerá aquí...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            orderedSteps.forEachIndexed { idx, step ->
                                Surface(
                                    onClick = { if (!checked) orderedSteps.remove(step) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${idx + 1}. $step",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                // Remaining items
                val remaining = activity.options.filter { it !in orderedSteps }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    remaining.forEach { item ->
                        OutlinedButton(
                            onClick = { if (!checked) orderedSteps.add(item) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(item, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                        }
                    }
                }
            }

            ActivityKind.MATCH_PAIRS -> {
                Text("Une cada concepto con su pareja.", style = MaterialTheme.typography.titleMedium)
                Text("Toca una tarjeta de la izquierda y después una de la derecha. Puedes cambiar cualquier unión antes de comprobar.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Conceptos", style = MaterialTheme.typography.labelMedium)
                    Text("${matchedPairs.size} de ${activity.matchPairs.size} unidos", style = MaterialTheme.typography.labelMedium)
                }
                LinearProgressIndicator(progress = { if (activity.matchPairs.isEmpty()) 0f else matchedPairs.size.toFloat()/activity.matchPairs.size },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activity.matchPairs.forEachIndexed { index, pair ->
                            val selected = selectedLeftPair == pair.left
                            val linked = matchedPairs[pair.left]
                            val verified = checked && linked != null && ObjectiveAnswerRules.matchesText(linked, pair.right)
                            val fill = when {
                                verified -> Color(0xFFD1FAE5)
                                checked && linked != null -> MaterialTheme.colorScheme.errorContainer
                                selected -> MaterialTheme.colorScheme.primaryContainer
                                linked != null -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            Surface(onClick = { selectedLeftPair = pair.left }, enabled = !checked,
                                shape = RoundedCornerShape(16.dp), color = fill,
                                border = BorderStroke(if(selected) 2.dp else 1.dp, if(selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().testTag("match_left_$index")) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(pair.left, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                                        color = if (verified) Color(0xFF065F46) else if (checked && linked != null) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface)
                                    if (linked != null) Text("${if (verified) "✓" else if (checked) "×" else "↔"} ${index+1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (verified) Color(0xFF065F46) else if (checked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            }
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        shuffledRights.forEachIndexed { index, rightText ->
                            val linkedLeft = matchedPairs.entries.firstOrNull { it.value == rightText }?.key
                            val linkNumber = activity.matchPairs.indexOfFirst { it.left == linkedLeft } + 1
                            val linkedCorrect = checked && activity.matchPairs.any { it.left == linkedLeft && ObjectiveAnswerRules.matchesText(rightText, it.right) }
                            val fill = when {
                                linkedCorrect -> Color(0xFFD1FAE5)
                                checked && linkedLeft != null -> MaterialTheme.colorScheme.errorContainer
                                linkedLeft != null -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            Surface(onClick = {
                                selectedLeftPair?.let { left ->
                                    val next = ObjectiveAnswerRules.link(matchedPairs.toMap(), left, rightText)
                                    matchedPairs.clear()
                                    matchedPairs.putAll(next)
                                    selectedLeftPair = null
                                }
                            }, enabled = !checked && selectedLeftPair != null,
                                shape = RoundedCornerShape(16.dp), color = fill,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().testTag("match_right_$index")) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(rightText, style = MaterialTheme.typography.bodyMedium,
                                        color = if (linkedCorrect) Color(0xFF065F46) else if (checked && linkedLeft != null) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface)
                                    if (linkNumber > 0) Text("${if (linkedCorrect) "✓" else if (checked) "×" else "↔"} $linkNumber", style = MaterialTheme.typography.labelMedium,
                                        color = if (linkedCorrect) Color(0xFF065F46) else if (checked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            }
                        }
                    }
                }
                if (matchedPairs.isNotEmpty() && !checked) TextButton(onClick = { matchedPairs.clear(); selectedLeftPair = null }) { Text("Deshacer uniones") }
            }

            ActivityKind.OPEN_ENDED -> {
                OutlinedTextField(
                    value = textAnswer,
                    onValueChange = { textAnswer = it.take(2000) },
                    readOnly = state.evaluatingOpenAnswer || state.latestOpenGrade != null,
                    label = { Text("Explica con tus propias palabras") },
                    placeholder = { Text("Escribe tu análisis o solución...") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_ended_input")
                )
                if (state.evaluatingOpenAnswer) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Mochi está evaluando tu comprensión…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Pedagogical Hint + Alternative Example controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(
                onClick = onRequestHint,
                enabled = !state.showHint,
                modifier = Modifier.testTag("lesson_hint_button")
            ) {
                Icon(imageVector = Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Pista")
            }
            TextButton(
                onClick = onToggleAlternativeExample,
                modifier = Modifier.testTag("lesson_alt_example_button")
            ) {
                Icon(imageVector = Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (state.showAlternativeExample) "Ocultar ejemplo" else "Ver otro ejemplo")
            }
        }

        if (state.showHint) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "💡 Pista: ${activity.hint}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (state.extraHintPending) {
            Text("Preparando la pista extra…")
        } else if (state.showExtraHint) {
            Text(strategy)
        } else if (!checked && state.showHint && onExtraHint != null && extraHintsAvailable > 0) {
            OutlinedButton(onClick = onExtraHint, modifier = Modifier.testTag("lesson_extra_hint")) {
                Text("Usar 1 pista extra (disponibles $extraHintsAvailable)")
            }
        }

        if (state.showAlternativeExample && activity.alternativeExample.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "🔎 Otro ejemplo: ${activity.alternativeExample}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Immediate Feedback Card
        val openGrade = state.latestOpenGrade
        val feedbackContext = LocalContext.current
        val feedbackVisible = checked || openGrade != null
        val feedbackPositive = openGrade?.understood ?: isCorrect
        LaunchedEffect(activity.id, stepNumber, feedbackVisible, feedbackPositive) {
            if (feedbackVisible && feedbackPositive) MochiAudio.play(feedbackContext, "correct")
        }
        AnimatedVisibility(visible = feedbackVisible) {
            val positive = openGrade?.understood ?: isCorrect
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (positive) Color(0xFFD1FAE5) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (pet != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.runtime.key(activity.id, stepNumber, positive) {
                                PetAvatarView(pet = pet, size = 82.dp,
                                    previewEmoteId = if (positive) "v2_emote_22" else "v2_emote_01")
                            }
                            Text(if (positive) "¡Lo lograste!" else "Vamos a probar de nuevo.",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (positive) Color(0xFF065F46) else MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                    Text(
                        text = if (openGrade != null) {
                            "Evaluación de Mochi: ${String.format(Locale.US, "%.1f", openGrade.scoreOutOfFive)} / 5.0"
                        } else if (positive) {
                            "¡Excelente comprensión!"
                        } else {
                            "Buen intento · Aprendamos juntos"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (positive) Color(0xFF065F46) else MaterialTheme.colorScheme.onErrorContainer
                    )
                    LearningRichText(
                        content = openGrade?.feedback ?: activity.explanation.ifBlank { "Respuesta esperada: ${activity.correctAnswer}" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (positive) Color(0xFF065F46) else MaterialTheme.colorScheme.onErrorContainer
                    )
                    if (!openGrade?.improvementTip.isNullOrBlank()) {
                        Text(
                            text = "Consejo: ${openGrade?.improvementTip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (positive) Color(0xFF065F46) else MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    if (!positive && activity.alternativeExample.isNotBlank()) {
                        Text(
                            text = "Ejemplo extra: ${openGrade?.alternativeExample?.ifBlank { activity.alternativeExample } ?: activity.alternativeExample}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        (state.evaluationError ?: state.error)?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Primary Action Button: Verify or Continue
        val readyToCheck = when (activity.kind) {
            ActivityKind.MULTIPLE_CHOICE, ActivityKind.CASE_SCENARIO, ActivityKind.TRUE_FALSE -> selectedChoice.isNotBlank()
            ActivityKind.FILL_BLANK -> textAnswer.trim().isNotBlank()
            ActivityKind.ORDER_STEPS -> orderedSteps.size == activity.options.size && orderedSteps.isNotEmpty()
            ActivityKind.MATCH_PAIRS -> ObjectiveAnswerRules.completeMatches(matchedPairs.toMap(), activity.matchPairs.map { it.left to it.right })
            ActivityKind.OPEN_ENDED -> textAnswer.trim().length >= 6
        }

        if (!checked && openGrade == null) {
            Button(
                onClick = {
                    if (activity.kind == ActivityKind.OPEN_ENDED) {
                        onEvaluateOpenAnswer(textAnswer.trim())
                    } else {
                        val right = when (activity.kind) {
                            ActivityKind.MULTIPLE_CHOICE, ActivityKind.CASE_SCENARIO, ActivityKind.TRUE_FALSE ->
                                ObjectiveAnswerRules.matchesText(selectedChoice, activity.correctAnswer)
                            ActivityKind.FILL_BLANK ->
                                ObjectiveAnswerRules.matchesText(textAnswer, activity.correctAnswer)
                            ActivityKind.ORDER_STEPS -> {
                                val expected = activity.correctAnswer.split("|").map { it.trim() }
                                orderedSteps.toList().map { it.trim() } == expected
                            }
                            ActivityKind.MATCH_PAIRS ->
                                activity.matchPairs.all { pair ->
                                    ObjectiveAnswerRules.matchesText(matchedPairs[pair.left].orEmpty(), pair.right)
                                }
                            ActivityKind.OPEN_ENDED -> false
                        }
                        isCorrect = right
                        checked = true
                        triggerOptionalHaptic(context, hapticsEnabled, if (right) 35L else 18L)
                    }
                },
                enabled = !state.extraHintPending && readyToCheck && !state.evaluatingOpenAnswer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("lesson_check_button")
            ) {
                Text(
                    text = when {
                        activity.kind != ActivityKind.OPEN_ENDED -> "Comprobar"
                        state.evaluatingOpenAnswer -> "Evaluando…"
                        state.evaluationError != null -> "Reintentar evaluación"
                        else -> "Evaluar con IA"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Button(
                enabled = !state.extraHintPending,
                onClick = {
                    val passedAct = openGrade?.understood ?: isCorrect
                    val scoreFrac = openGrade?.let { (it.scoreOutOfFive / 5.0).coerceIn(0.0, 1.0) }
                        ?: if (isCorrect) 1.0 else 0.2
                    val weak = if (!passedAct) activity.prompt.take(80) else null
                    onAdvance(passedAct, scoreFrac, weak)
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("lesson_next_button")
            ) {
                Text(
                    text = if (stepNumber < totalSteps) "Siguiente actividad" else "Ver mi resultado",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LessonOutcomeView(
    outcome: AssessmentOutcome,
    pet: VirtualPet?,
    passingGrade: Double,
    reviewSummary: String,
    guided: Boolean,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        PetAvatarView(pet = pet, size = 120.dp)

        Text(
            text = if (outcome.passed) "¡Una meta más juntos!" else "Cada intento cuenta",
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ColombianGradeBadge(grade = outcome.grade, passingGrade = passingGrade, passed = outcome.passed)
            MasteryBadge(status = outcome.newMasteryStatus)
        }

        MentiCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("+${outcome.xpEarned} XP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Experiencia", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = MentiAmber)
                        Text("+${outcome.coinsEarned}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Koins", style = MaterialTheme.typography.labelSmall)
                    }

                }

                if (outcome.rewardDetails.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    outcome.rewardDetails.forEach { line ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(text = line, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                if (outcome.petEvolvedTo != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🎉 ¡Tu mascota evolucionó permanentemente a ${outcome.petEvolvedTo.label}!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        Text(outcome.reviewTiming(), style = MaterialTheme.typography.bodyMedium)
        NarrationControl(text = outcome.resultSpeech(reviewSummary, "Koins"), label = "Escuchar resultado")

        if (reviewSummary.isNotBlank()) {
            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Repaso con Mochi", style = MaterialTheme.typography.titleSmall)
                    LearningRichText(content = reviewSummary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Button(
            onClick = onDone,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("lesson_outcome_done_button")
        ) {
            Text(if (guided) "Finalizar repaso" else "Continuar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
