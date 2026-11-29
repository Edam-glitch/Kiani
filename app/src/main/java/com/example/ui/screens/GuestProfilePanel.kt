package com.example.ui.screens

import androidx.compose.foundation.layout.*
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

@Composable
internal fun GuestProfilePanel(progress: GuestProgress, onChange: ((GuestProgress) -> GuestProgress) -> Unit, onOpenLearning: (() -> Unit)? = null, cloudBackupAvailable: Boolean = false) {
    val profile = progress.student
    var nickname by remember(profile) { mutableStateOf(profile.nickname) }
    var ageText by remember(profile) { mutableStateOf(profile.age?.toString().orEmpty()) }
    var level by remember(profile) { mutableStateOf(profile.educationLevel) }
    val age = ageText.toIntOrNull()
    val validAge = ageText.isBlank() || (age != null && age in EducationLevels.MIN_AGE..EducationLevels.MAX_AGE)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Mi perfil", style = MaterialTheme.typography.titleLarge)
        Text(if (cloudBackupAvailable) "Tu perfil educativo se guarda en este celular. Solo se incluye en la copia de Google cuando la confirmas. No necesitamos tu nombre real." else "Tu perfil educativo es opcional y se guarda solo en este celular. No necesitamos tu nombre real.")
        OutlinedTextField(value = nickname, onValueChange = { nickname = it.take(80) },
            label = { Text("Apodo") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("guest_profile_nickname"))
        OutlinedTextField(value = ageText, onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
            label = { Text("Edad (opcional)") }, singleLine = true, isError = !validAge,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("guest_profile_age"))
        if (!validAge) Text("Introduce una edad entre ${EducationLevels.MIN_AGE} y ${EducationLevels.MAX_AGE}, o deja el campo vacío.",
            color = MaterialTheme.colorScheme.error)
        Text("Nivel educativo", style = MaterialTheme.typography.titleMedium)
        FilterChip(selected = level == null, onClick = { level = null }, label = { Text("No especificado") })
        EducationLevels.labels.forEach { (key, label) ->
            FilterChip(selected = level == key, onClick = { level = key }, label = { Text(label) },
                modifier = Modifier.testTag("guest_profile_level_$key"))
        }
        Button(onClick = {
            val next = GuestStudentProfile.fromInput(nickname, age, level)
            onChange { it.updateStudent(next) }
        }, enabled = validAge, modifier = Modifier.fillMaxWidth().testTag("guest_profile_save")) { Text("Guardar perfil") }
        Text("Perfil guardado: " + profile.nickname.ifBlank { "Estudiante" } + " · " +
            EducationLevels.label(profile.educationLevel.orEmpty()), style = MaterialTheme.typography.bodySmall)
        Text("Clases completadas: ${progress.completed.size} · Koins: ${progress.koins}")
        if (profile.age != age || profile.educationLevel != level) {
            Text("Cambiar la edad o el nivel al guardar reinicia el diagnóstico.", style = MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
        GuestDiagnosticPanel(progress, onChange, onOpenLearning)
    }
}

@Composable
internal fun GuestDiagnosticPanel(progress: GuestProgress, onChange: ((GuestProgress) -> GuestProgress) -> Unit, onOpenLearning: (() -> Unit)?, startImmediately: Boolean = false) {
    var confirmRestart by remember { mutableStateOf(false) }
    val answers = progress.diagnosticAnswers
    val recommendation = remember(answers) { GuestDiagnostic.recommendation(answers) }
    val question = remember(progress.student, answers) { GuestDiagnostic.next(progress.student, answers) }
    var started by rememberSaveable(startImmediately) { mutableStateOf(startImmediately) }
    Text("Orientación de aprendizaje", style = MaterialTheme.typography.titleLarge)
    Text("Explora actividades que podrían ayudarte a aprender. No mide tu inteligencia, no te asigna un estilo fijo y no modifica tus Koins.")
    if (recommendation != null) {
        Text("Propuesta inicial: " + LearningApproach.fromKey(recommendation.primaryApproach).shortTitle,
            style = MaterialTheme.typography.titleMedium)
        val practical = answers.filter { it.categoryLabel != "Preferencia cotidiana" }
        Text("Actividades prácticas resueltas: ${practical.count { it.solvedCorrectly }} de ${practical.size}. Las preferencias se consideran por separado.", style = MaterialTheme.typography.bodySmall)
        recommendation.strengths.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        recommendation.strategies.forEach { Text("• " + it) }
        onOpenLearning?.let { open -> Button(onClick = open, modifier = Modifier.fillMaxWidth()) { Text("Aplicar en mis clases") } }
        Text(recommendation.explanation, style = MaterialTheme.typography.bodySmall)
    } else if (question != null && (started || answers.isNotEmpty())) {
        val estimated = question.totalSteps.coerceAtLeast(question.stepIndex + 1)
        Text("Pregunta ${question.stepIndex + 1} de aproximadamente $estimated", style = MaterialTheme.typography.labelLarge)
        LinearProgressIndicator(progress = { (answers.size.toFloat() / estimated).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
        Text(if (question.categoryLabel == "Preferencia cotidiana") "Preferencias: no hay respuestas incorrectas." else "Reto práctico: responde a tu ritmo, sin límite de tiempo.", style = MaterialTheme.typography.bodySmall)
        if (question.scenarioContext.isNotBlank()) Text(question.scenarioContext)
        Text(question.questionText, style = MaterialTheme.typography.titleMedium)
        question.options.forEach { option ->
            OutlinedButton(onClick = {
                onChange { it.submitDiagnostic(question.stepIndex, option.id) }
            }, modifier = Modifier.fillMaxWidth().testTag("guest_diagnostic_${option.id}")) {
                Text(option.text)
            }
        }
        Text("Tu avance se guarda después de cada respuesta.", style = MaterialTheme.typography.bodySmall)
    } else if (question != null) {
        Button(onClick = { started = true }, modifier = Modifier.fillMaxWidth().testTag("guest_diagnostic_start")) {
            Text("Comenzar diagnóstico")
        }
    }
    if (question == null && recommendation == null) {
        Text("No pudimos continuar el cuestionario. Reinícialo para volver a intentarlo.", color = MaterialTheme.colorScheme.error)
    }
    if (answers.isNotEmpty() || (question == null && recommendation == null)) TextButton(onClick = { confirmRestart = true }) { Text("Reiniciar diagnóstico") }
    if (confirmRestart) AlertDialog(onDismissRequest = { confirmRestart = false },
        title = { Text("¿Reiniciar diagnóstico?") },
        text = { Text("Se borrarán las respuestas de orientación. No se perderán tus clases, Koins ni accesorios.") },
        confirmButton = { TextButton(onClick = {
            confirmRestart = false
            started = startImmediately
            onChange { it.copy(diagnosticAnswers = emptyList()) }
        }) { Text("Reiniciar") } },
        dismissButton = { TextButton(onClick = { confirmRestart = false }) { Text("Cancelar") } })
}
