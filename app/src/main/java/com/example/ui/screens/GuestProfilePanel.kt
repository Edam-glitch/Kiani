package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.EducationLevels
import com.example.data.preferences.GuestProgress
import com.example.data.preferences.GuestStudentProfile

@Composable
internal fun GuestProfilePanel(progress: GuestProgress, onChange: ((GuestProgress) -> GuestProgress) -> Unit) {
    val profile = progress.student
    var nickname by remember(profile) { mutableStateOf(profile.nickname) }
    var ageText by remember(profile) { mutableStateOf(profile.age?.toString().orEmpty()) }
    var level by remember(profile) { mutableStateOf(profile.educationLevel) }
    val age = ageText.toIntOrNull()
    val validAge = ageText.isBlank() || (age != null && age in EducationLevels.MIN_AGE..EducationLevels.MAX_AGE)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Mi perfil", style = MaterialTheme.typography.titleLarge)
        Text("Tu perfil educativo es opcional y se guarda solo en este celular. No necesitamos tu nombre real.")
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
            onChange { it.copy(student = next) }
        }, enabled = validAge, modifier = Modifier.fillMaxWidth().testTag("guest_profile_save")) { Text("Guardar perfil") }
        Text("Perfil guardado: " + profile.nickname.ifBlank { "Estudiante" } + " · " +
            EducationLevels.label(profile.educationLevel.orEmpty()), style = MaterialTheme.typography.bodySmall)
        Text("Clases completadas: ${progress.completed.size} · Koins: ${progress.koins}")
        Text("El diagnóstico y las recomendaciones personalizadas se incorporarán en una fase posterior.", style = MaterialTheme.typography.bodySmall)
    }
}
