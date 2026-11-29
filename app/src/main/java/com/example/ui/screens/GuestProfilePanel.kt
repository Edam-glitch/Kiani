package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.scale
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import com.example.ui.components.PetAvatarView
import com.example.ui.components.KianiCelebration
import com.example.ui.components.KianiUiAudio
import com.example.ui.components.jetsurvey.SurveyQuestionsScreen
import com.example.ui.components.jetsurvey.SurveyTopAppBar
import com.example.ui.components.jetsurvey.SurveyBottomBar
import com.example.ui.components.jetsurvey.QuestionWrapper
import com.example.ui.components.triggerOptionalHaptic
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.EducationLevels
import com.example.data.preferences.GuestProgress
import com.example.data.preferences.GuestStudentProfile
import com.example.domain.pedagogy.GuestDiagnostic
import com.example.data.model.LearningApproach

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GuestProfilePanel(progress: GuestProgress, onChange: ((GuestProgress) -> GuestProgress) -> Unit, onOpenLearning: (() -> Unit)? = null, cloudBackupAvailable: Boolean = false, pet: com.example.data.model.VirtualPet? = null) {
    val soundContext = LocalContext.current
    var soundEnabled by remember { mutableStateOf(!com.example.ui.components.MochiAudio.muted(soundContext)) }
    val profile = progress.student
    var nickname by remember(profile) { mutableStateOf(profile.nickname) }
    var ageText by remember(profile) { mutableStateOf(profile.age?.toString().orEmpty()) }
    var level by remember(profile) { mutableStateOf(profile.educationLevel) }
    val age = ageText.toIntOrNull()
    val validAge = age != null && age in EducationLevels.MIN_AGE..EducationLevels.MAX_AGE
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
            Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PetAvatarView(pet = pet, size = 64.dp, animateFloat = false)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Mi perfil", style = MaterialTheme.typography.labelLarge)
                    Text(profile.nickname.ifBlank { "Estudiante" }, style = MaterialTheme.typography.headlineSmall)
                    Text(EducationLevels.label(profile.educationLevel.orEmpty()), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("${progress.completed.size}", style = MaterialTheme.typography.headlineMedium)
                Text("Clases completadas", style = MaterialTheme.typography.bodySmall)
            }
            Column(Modifier.weight(1f)) {
                Text("${progress.koins}", style = MaterialTheme.typography.headlineMedium)
                Text("Koins", style = MaterialTheme.typography.bodySmall)
            }
        }
        HorizontalDivider()
        Text("Preferencias de la aplicación", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Sonidos de interacción", modifier = Modifier.weight(1f))
            Switch(checked = soundEnabled, onCheckedChange = { enabled ->
                soundEnabled = enabled
                com.example.ui.components.MochiAudio.setMuted(soundContext, !enabled)
                if (enabled) KianiUiAudio.preload(soundContext)
            })
        }
        Text(if (cloudBackupAvailable) "Tu perfil educativo se guarda en este celular. Solo se incluye en la copia de Google cuando la confirmas. No necesitamos tu nombre real." else "Tu perfil educativo se guarda solo en este celular. No necesitamos tu nombre real.")
        HorizontalDivider()
        Text("Datos de estudio", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(value = nickname, onValueChange = { nickname = it.take(80) },
            label = { Text("Apodo") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("guest_profile_nickname"))
        OutlinedTextField(value = ageText, onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
            label = { Text("Edad") }, singleLine = true, isError = !validAge,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("guest_profile_age"))
        if (!validAge) Text("Introduce una edad entre ${EducationLevels.MIN_AGE} y ${EducationLevels.MAX_AGE}.",
            color = MaterialTheme.colorScheme.error)
        Text("Nivel educativo", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            EducationLevels.labels.forEach { (key, label) ->
                FilterChip(selected = level == key, onClick = { KianiUiAudio.play(soundContext, "select"); level = key }, label = { Text(label) },
                    modifier = Modifier.testTag("guest_profile_level_$key"))
            }
        }
        com.example.ui.components.KianiActionButton(onClick = {
            KianiUiAudio.play(soundContext, "confirm")
            val next = GuestStudentProfile.fromInput(nickname, age, level)
            onChange { it.updateStudent(next) }
        }, enabled = validAge && nickname.trim().length >= 2 && (level?.let { it in EducationLevels.labels } == true), modifier = Modifier.fillMaxWidth().testTag("guest_profile_save")) { Text("Guardar perfil") }
        Text("Perfil guardado: " + profile.nickname.ifBlank { "Estudiante" } + " · " +
            EducationLevels.label(profile.educationLevel.orEmpty()), style = MaterialTheme.typography.bodySmall)
        if (profile.age != age || profile.educationLevel != level) {
            Text("Cambiar la edad o el nivel al guardar reinicia el diagnóstico.", style = MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
        GuestDiagnosticPanel(progress, onChange, onOpenLearning)
    }
}

@Composable
internal fun GuestDiagnosticPanel(progress: GuestProgress, onChange: ((GuestProgress) -> GuestProgress) -> Unit, onOpenLearning: (() -> Unit)?, startImmediately: Boolean = false, hapticsEnabled: Boolean = true, entryFlow: Boolean = false, onExit: (() -> Unit)? = null) {
    var confirmRestart by remember { mutableStateOf(false) }
    val answers = progress.diagnosticAnswers
    val recommendation = remember(answers) { GuestDiagnostic.recommendation(answers) }
    val question = remember(progress.student, answers, progress.diagnosticRound) { GuestDiagnostic.next(progress.student, answers, progress.diagnosticRound) }
    var started by rememberSaveable(startImmediately) { mutableStateOf(startImmediately) }
    val context = LocalContext.current
    if (recommendation != null) {
        Text("Tus preferencias de aprendizaje", style = MaterialTheme.typography.headlineSmall)
        Text("Estrategias que podemos probar",
            style = MaterialTheme.typography.titleMedium)
        recommendation.strategies.forEach { Text(it) }
        onOpenLearning?.let { open -> Button(onClick = open, modifier = Modifier.fillMaxWidth(), shapes = ButtonDefaults.shapes()) { Text("Aplicar en mis clases") } }
        Text(recommendation.explanation, style = MaterialTheme.typography.bodyMedium)
    } else if (question != null && (started || answers.isNotEmpty())) {
        key(question.stepIndex, question.questionText) {
            var selected by rememberSaveable { mutableStateOf<String?>(null) }
            val estimated = question.totalSteps.coerceAtLeast(question.stepIndex + 1)
            val willFinish = selected?.let { id ->
                val simulated = progress.submitDiagnostic(question.stepIndex, id)
                GuestDiagnostic.recommendation(simulated.diagnosticAnswers) != null
            } == true
            val next: () -> Unit = {
                selected?.let { id ->
                    triggerOptionalHaptic(context, hapticsEnabled, 25L)
                    KianiUiAudio.play(context, "confirm")
                    onChange { it.submitDiagnostic(question.stepIndex, id) }
                }
            }
            val previous: (() -> Unit)? = if (answers.isEmpty()) null else {
                {
                    KianiUiAudio.play(context, "tap")
                    onChange { current ->
                        if (current.diagnosticAnswers.size == question.stepIndex) current.copy(diagnosticAnswers = current.diagnosticAnswers.dropLast(1)) else current
                    }
                }
            }
            val questionContent: @Composable () -> Unit = {
                QuestionWrapper(title = question.questionText, directions = question.scenarioContext,
                    scrollable = entryFlow) {
                    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        question.options.forEach { option ->
                            val chosen = selected == option.id
                            val scale by animateFloatAsState(if (chosen) 1.015f else 1f, spring(), label = "preference selection")
                            Surface(
                                modifier = Modifier.fillMaxWidth().scale(scale).selectable(
                                    selected = chosen, role = Role.RadioButton, onClick = {
                                        if (!chosen) {
                                            triggerOptionalHaptic(context, hapticsEnabled, 18L)
                                            KianiUiAudio.play(context, "select")
                                        }
                                        selected = option.id
                                    }).testTag("guest_diagnostic_${option.id}"),
                                shape = MaterialTheme.shapes.large,
                                border = androidx.compose.foundation.BorderStroke(if (chosen) 2.dp else 1.dp, if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                color = if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (chosen) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            ) {
                                Box {
                                    Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp).heightIn(min = 32.dp),
                                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        RadioButton(selected = chosen, onClick = null)
                                        Text(option.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    }
                                    KianiCelebration(if (chosen) 1 else 0, Modifier.matchParentSize())
                                }
                            }
                        }
                    }
                }
            }
            if (entryFlow) {
                SurveyQuestionsScreen(question.stepIndex, estimated, selected != null, onExit, previous, next, willFinish, questionContent)
            } else {
                SurveyTopAppBar(question.stepIndex, estimated)
                questionContent()
                SurveyBottomBar(willFinish || question.stepIndex + 1 >= estimated, selected != null, previous, next)
            }
        }
    } else if (question != null) {
        if (entryFlow) {
            LaunchedEffect(Unit) { KianiUiAudio.play(context, "celebrate") }
            AlertDialog(
                onDismissRequest = { started = true },
                icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = { Text("¡Perfil listo!") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
                            PetAvatarView(pet = null, size = 110.dp, animateFloat = false)
                            KianiCelebration(1, Modifier.matchParentSize(), large = true)
                        }
                        Text("Ahora queremos conocer cómo prefieres aprender. Elige lo que harías tú: no hay respuestas correctas o incorrectas, ni calificación.")
                    }
                },
                confirmButton = {
                    com.example.ui.components.KianiActionButton(onClick = { KianiUiAudio.play(context, "confirm"); started = true }, modifier = Modifier.testTag("guest_diagnostic_start")) { Text("Empezar") }
                }
            )
        } else {
            Text("Tus preferencias de aprendizaje", style = MaterialTheme.typography.headlineSmall)
            Text("Cuéntanos cómo prefieres estudiar. No es un examen.")
            com.example.ui.components.KianiActionButton(onClick = { KianiUiAudio.play(context, "confirm"); started = true }, modifier = Modifier.fillMaxWidth().testTag("guest_diagnostic_start")) {
                Text("Comenzar cuestionario")
            }
        }
    }
    if (question == null && recommendation == null) {
        Text("No pudimos continuar el cuestionario. Reinícialo para volver a intentarlo.", color = MaterialTheme.colorScheme.error)
    }
    if ((!entryFlow && answers.isNotEmpty()) || (question == null && recommendation == null)) TextButton(onClick = { confirmRestart = true }) { Text("Reiniciar diagnóstico") }
    if (confirmRestart) AlertDialog(onDismissRequest = { confirmRestart = false },
        title = { Text("¿Reiniciar diagnóstico?") },
        text = { Text("Se borrarán las respuestas de orientación. No se perderán tus clases, Koins ni accesorios.") },
        confirmButton = { TextButton(onClick = {
            confirmRestart = false
            started = startImmediately
            onChange { it.restartDiagnostic() }
        }) { Text("Reiniciar") } },
        dismissButton = { TextButton(onClick = { confirmRestart = false }) { Text("Cancelar") } })
}
