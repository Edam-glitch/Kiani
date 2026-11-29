package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.GuestProgress
import com.example.data.preferences.GuestStudentProfile
import com.example.domain.pedagogy.GuestDiagnostic

/** Existing progress is retained; incomplete profiles must finish setup before entering. */
internal enum class LocalEntryPhase { PROFILE, DIAGNOSTIC, HATCH, HOME }

internal fun localEntryPhase(progress: GuestProgress): LocalEntryPhase = when {
    progress.student.nickname.isBlank() || progress.student.age == null ||
        progress.student.educationLevel == null || !progress.student.valid() -> LocalEntryPhase.PROFILE
    GuestDiagnostic.recommendation(progress.diagnosticAnswers) == null -> LocalEntryPhase.DIAGNOSTIC
    !progress.mochi.hatched -> LocalEntryPhase.HATCH
    else -> LocalEntryPhase.HOME
}

@Composable
internal fun LocalEntrySetupScreen(
    progress: GuestProgress,
    hapticsEnabled: Boolean,
    error: String?,
    onChange: ((GuestProgress) -> GuestProgress) -> Unit,
    onExit: () -> Unit
) {
    val phase = localEntryPhase(progress)
    if (phase == LocalEntryPhase.PROFILE) {
        Column(Modifier.fillMaxSize()) {
            TextButton(onClick = onExit, modifier = Modifier.safeDrawingPadding()) { Text("Volver al inicio") }
            Box(Modifier.weight(1f)) {
                OnboardingScreen(
                    hapticsEnabled = hapticsEnabled,
                    onComplete = { nickname, age, _, grade ->
                        onChange { it.updateStudent(GuestStudentProfile.fromInput(nickname, age, grade)) }
                    },
                    saveError = error,
                    includeGender = false
                )
            }
        }
    } else if (phase == LocalEntryPhase.DIAGNOSTIC) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp)
                .testTag("local_entry_diagnostic"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = onExit) { Text("Volver al inicio") }
            Text("Tu punto de partida", style = MaterialTheme.typography.headlineSmall)
            Text("Antes de comenzar, completa estos retos para orientar tus primeras clases. Sin límite de tiempo.")
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            GuestDiagnosticPanel(progress, onChange, null, startImmediately = true)
        }
    }
}
