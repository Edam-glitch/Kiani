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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.example.domain.pedagogy.PedagogicalStrategy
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
import com.example.ui.components.NarrationControl
import com.example.ui.components.ObjectiveAnswerRules
import com.example.ui.components.MochiAudio
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.components.PetAvatarView
import com.example.ui.components.triggerOptionalHaptic
import com.example.ui.theme.MentiAmber
import com.example.ui.viewmodel.LessonSessionUiState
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
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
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
                LinearWavyProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f),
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

                state.error != null && state.lesson == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No pudimos generar la lección", style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(onClick = onClose, shapes = ButtonDefaults.shapes()) {
                            Text("Volver a mi ruta")
                        }
                    }
                }

                state.outcome != null -> {
                    LessonOutcomeView(
                        outcome = state.outcome,
                        pet = pet,
                        passingGrade = passingGrade,
                        onDone = onClose
                    )
                }

                state.lesson != null && state.showingIntro -> {
                    LessonMicroIntroView(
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
    lesson: com.example.data.model.GeneratedLesson,
    pet: VirtualPet?,
    onStartPractice: () -> Unit
) {
    val strategy = PedagogicalStrategy.entries.firstOrNull {
        it.key.equals(lesson.strategyUsed.trim(), ignoreCase = true)
    }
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
                    Text("CLASE CON MOCHI", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(lesson.microIntroTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    strategy?.let {
                        Text(it.displayName, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                PetAvatarView(pet = pet, size = 90.dp)
            }
        }

        NarrationControl(
            text = listOf(lesson.microIntroTitle, lesson.microIntroBody, lesson.colombianExample, lesson.petEncouragement)
                .filter { it.isNotBlank() }.joinToString("\n\n"),
            label = "Escuchar a Mochi"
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

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = onStartPractice,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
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
    onToggleAlternativeExample: () -> Unit,
    onEvaluateOpenAnswer: (String) -> Unit,
    onAdvance: (Boolean, Double, String?) -> Unit
) {
    val context = LocalContext.current

    // Local interactive state keyed by activity.id + stepNumber so each activity resets cleanly
    var selectedChoice by remember(activity.id, stepNumber) { mutableStateOf("") }
    var textAnswer by remember(activity.id, stepNumber) { mutableStateOf("") }
    val orderedSteps = remember(activity.id, stepNumber) { mutableStateListOf<Int>() }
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            PetAvatarView(pet = pet, size = 64.dp, animateFloat = false)
            Column(
                modifier = Modifier.weight(1f).testTag("lesson_mochi_teacher"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Mochi · Tu profesor", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                Text(
                    text = activity.prompt,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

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

        // Read only the visible prompt and choices; never the answer key or hidden feedback.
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
        }.joinToString("\n\n")
        NarrationControl(text = speech, label = "Escuchar el reto de Mochi")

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
                            checked && isRightOpt -> MaterialTheme.colorScheme.tertiaryContainer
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
                                .semantics { selected = isSelected }
                        ) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)) {
                                    Text(if (checked && isRightOpt) "✓" else ('A' + idx).toString(), modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontWeight = FontWeight.Bold)
                                }
                                Text(opt, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f),
                                    color = when {
                                        checked && isRightOpt -> MaterialTheme.colorScheme.onTertiaryContainer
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
                    onValueChange = { textAnswer = it },
                    readOnly = checked,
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
                                onClick = { textAnswer = chipWord },
                                enabled = !checked,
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
                            orderedSteps.forEachIndexed { idx, optionIndex ->
                                val step = activity.options[optionIndex]
                                Surface(
                                    onClick = { orderedSteps.remove(optionIndex) },
                                    enabled = !checked,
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
                val remaining = activity.options.indices.filter { it !in orderedSteps }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    remaining.forEach { optionIndex ->
                        OutlinedButton(
                            onClick = { orderedSteps.add(optionIndex) },
                            enabled = !checked,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("order_available_$optionIndex")
                        ) {
                            Text(activity.options[optionIndex], modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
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
                                verified -> MaterialTheme.colorScheme.tertiaryContainer
                                checked && linked != null -> MaterialTheme.colorScheme.errorContainer
                                selected -> MaterialTheme.colorScheme.primaryContainer
                                linked != null -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            Surface(onClick = { selectedLeftPair = pair.left }, enabled = !checked,
                                shape = RoundedCornerShape(16.dp), color = fill,
                                border = BorderStroke(if(selected) 2.dp else 1.dp, if(selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().testTag("match_left_$index")
                                    .semantics {
                                        this.selected = selected
                                        if (linked != null) stateDescription = "Unido a $linked"
                                    }) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(pair.left, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                                        color = if (verified) MaterialTheme.colorScheme.onTertiaryContainer else if (checked && linked != null) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface)
                                    if (linked != null) Text("${if (verified) "✓" else if (checked) "×" else "↔"} ${index+1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (verified) MaterialTheme.colorScheme.onTertiaryContainer else if (checked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer)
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
                                linkedCorrect -> MaterialTheme.colorScheme.tertiaryContainer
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
                                modifier = Modifier.fillMaxWidth().testTag("match_right_$index")
                                    .semantics {
                                        if (linkedLeft != null) stateDescription = "Unido a $linkedLeft"
                                    }) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(rightText, style = MaterialTheme.typography.bodyMedium,
                                        color = if (linkedCorrect) MaterialTheme.colorScheme.onTertiaryContainer else if (checked && linkedLeft != null) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface)
                                    if (linkNumber > 0) Text("${if (linkedCorrect) "✓" else if (checked) "×" else "↔"} $linkNumber", style = MaterialTheme.typography.labelMedium,
                                        color = if (linkedCorrect) MaterialTheme.colorScheme.onTertiaryContainer else if (checked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer)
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
                    onValueChange = { textAnswer = it },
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
                        Text("Mochi está preparando tu retroalimentación…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Pedagogical Hint + Alternative Example controls
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(
                onClick = onRequestHint,
                enabled = activity.hint.isNotBlank(),
                modifier = Modifier.testTag("lesson_hint_button")
            ) {
                Icon(imageVector = Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (extraHintsAvailable > 0) "Pista ($extraHintsAvailable)" else "Pista")
            }
            TextButton(
                onClick = onToggleAlternativeExample,
                enabled = activity.alternativeExample.isNotBlank(),
                modifier = Modifier.testTag("lesson_alt_example_button")
            ) {
                Icon(imageVector = Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Ver otro ejemplo")
            }
        }

        if (state.showHint) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Pista: ${activity.hint}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (state.showAlternativeExample && activity.alternativeExample.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Otro ejemplo: ${activity.alternativeExample}",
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
                color = if (positive) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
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
                                color = if (positive) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                    Text(
                        text = if (openGrade != null) {
                            "Evaluación IA: ${String.format(Locale.US, "%.1f", openGrade.scoreOutOfFive)} / 5.0"
                        } else if (positive) {
                            "¡Excelente comprensión!"
                        } else {
                            "Buen intento · Aprendamos juntos"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (positive) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer
                    )
                    val feedback = openGrade?.feedback
                        ?: activity.explanation.ifBlank { "Respuesta esperada: ${activity.correctAnswer}" }
                    LearningRichText(
                        content = feedback,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (positive) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer
                    )
                    if (!openGrade?.improvementTip.isNullOrBlank()) {
                        Text(
                            text = "Consejo: ${openGrade?.improvementTip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (positive) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    val narratedFeedback = listOfNotNull(
                        feedback,
                        openGrade?.improvementTip?.takeIf { it.isNotBlank() }
                    ).joinToString("\n\n")
                    NarrationControl(text = narratedFeedback, label = "Escuchar la corrección de Mochi")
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

        if (state.error != null) {
            Text(
                text = state.error,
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
                                orderedSteps.map { activity.options[it].trim() } == expected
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
                enabled = readyToCheck && !state.evaluatingOpenAnswer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("lesson_check_button")
            ) {
                Text(
                    text = if (activity.kind == ActivityKind.OPEN_ENDED) "Evaluar con IA" else "Comprobar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Button(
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
                    .heightIn(min = 54.dp)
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
        PetAvatarView(
            pet = pet,
            size = 120.dp,
            previewEmoteId = if (outcome.passed) "v2_emote_22" else "v2_emote_01"
        )

        Text(
            text = if (outcome.passed) "¡Una meta más juntos!" else "Cada intento cuenta",
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ColombianGradeBadge(grade = outcome.grade, passingGrade = passingGrade)
            MasteryBadge(status = outcome.newMasteryStatus)
        }

        NarrationControl(
            text = "Tu calificación es ${String.format(Locale.US, "%.1f", outcome.grade)}. " +
                "Ganaste ${outcome.xpEarned} puntos de experiencia y ${outcome.coinsEarned} Koins. " +
                "Próximo repaso en ${outcome.nextReviewDays} días.",
            label = "Escuchar mi resultado con Mochi"
        )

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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("${outcome.nextReviewDays}d", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Próx. repaso", style = MaterialTheme.typography.labelSmall)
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

        Button(
            onClick = onDone,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag("lesson_outcome_done_button")
        ) {
            Text("Continuar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
