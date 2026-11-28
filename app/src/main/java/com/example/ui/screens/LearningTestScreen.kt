package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import com.example.ui.components.PetAvatarView
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.pedagogy.DiagnosticSelections
import com.example.data.model.DiagnosticOption
import com.example.ui.components.triggerOptionalHaptic
import com.example.ui.viewmodel.DiagnosticUiState

@Composable
fun LearningTestScreen(
    state: DiagnosticUiState,
    hapticsEnabled: Boolean,
    onStart: () -> Unit,
    onSelectOption: (DiagnosticOption) -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        onStart()
    }

    val currentStep = state.answers.size
    var lastKnownTotal by remember { mutableStateOf<Int?>(null) }
    val questionTotal = state.currentQuestion?.totalSteps
    LaunchedEffect(questionTotal, currentStep) {
        if (questionTotal != null) lastKnownTotal = questionTotal
        else if (currentStep == 0) lastKnownTotal = null
    }
    val total = (questionTotal ?: lastKnownTotal)?.coerceAtLeast(currentStep + 1)
    val targetProgress = if (total != null) (currentStep.toFloat() / total).coerceIn(0f, 0.99f) else 0f
    val progress by animateFloatAsState(targetProgress, tween(280), label = "diagnostic progress")
    var selectedOptionId by remember(state.currentQuestion) { mutableStateOf<String?>(null) }
    var selectedPreferences by remember(state.currentQuestion) { mutableStateOf<Set<String>>(emptySet()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                    )
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Top Viral Quiz Progress Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Descubre cómo aprendes",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$currentStep retos",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("A tu ritmo. No es un examen de notas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(modifier = Modifier.height(16.dp))

            // Main Interactive Body
            when {
                state.error != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Hagamos otro intento",
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.error ?: "No pudimos generar la pregunta. Puedes intentar nuevamente.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Tus respuestas anteriores siguen guardadas en esta sesión.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onRetry,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("diagnostic_retry_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Volver a intentar")
                        }
                    }
                }

                state.completedAnalysis != null -> {
                    Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        PetAvatarView(pet = null, size = 104.dp)
                        Text("Tu diagnóstico inicial está listo", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Text("Actualizando tu perfil de aprendizaje…", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                        CircularProgressIndicator(modifier = Modifier.padding(16.dp).size(32.dp))
                    }
                }
                state.analyzing || state.loading || state.currentQuestion == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PetAvatarView(pet = null, size = 100.dp)
                        Spacer(Modifier.height(12.dp))
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = if (state.analyzing) {
                                "Preparando tus recomendaciones"
                            } else {
                                "Un momento, viene otro reto…"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (state.analyzing) {
                                "Revisamos las respuestas registradas para orientar tus próximas actividades."
                            } else {
                                "Mochi te acompaña mientras preparamos la actividad."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    val q = state.currentQuestion
                    AnimatedContent(
                        targetState = q,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.94f) + fadeIn()) togetherWith fadeOut()
                        },
                        modifier = Modifier.weight(1f),
                        label = "diagnosticQuestionCard"
                    ) { question ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Viral Card Prompt
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 3.dp,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = "RETO ${question.stepIndex + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = question.questionText,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (question.scenarioContext.isNotBlank() && question.scenarioContext.trim() != question.questionText.trim()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = question.scenarioContext,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val multiple = DiagnosticSelections.allowsMultiple(question)
                            if (multiple) Text("Elige hasta tres opciones que realmente utilizarías.", style = MaterialTheme.typography.bodyMedium)
                            // Options
                            val optionLetters = listOf("A", "B", "C", "D")
                            question.options.forEachIndexed { idx, opt ->
                                Surface(
                                    onClick = {
                                        if (selectedOptionId == null && question == state.currentQuestion) {
                                            triggerOptionalHaptic(context, hapticsEnabled, 24L)
                                            if (multiple) {
                                                selectedPreferences = if (opt.id in selectedPreferences) selectedPreferences - opt.id
                                                else if (selectedPreferences.size < DiagnosticSelections.MAX) selectedPreferences + opt.id
                                                else selectedPreferences
                                            } else {
                                                selectedOptionId = opt.id
                                                onSelectOption(opt)
                                            }
                                        }
                                    },
                                    enabled = selectedOptionId == null && question == state.currentQuestion,
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selectedOptionId == opt.id || opt.id in selectedPreferences) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("diagnostic_option_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = if (opt.id in selectedPreferences) "✓" else optionLetters.getOrElse(idx) { "${idx + 1}" },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                        Text(
                                            text = opt.text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            if (multiple) Button(
                                onClick = {
                                    if (selectedOptionId == null && question == state.currentQuestion) {
                                        DiagnosticSelections.combine(question, selectedPreferences)?.let {
                                            selectedOptionId = it.id
                                            onSelectOption(it)
                                        }
                                    }
                                },
                                enabled = selectedPreferences.isNotEmpty() && selectedOptionId == null && question == state.currentQuestion,
                                modifier = Modifier.fillMaxWidth().testTag("diagnostic_confirm_preferences")
                            ) { Text("Continuar") }

                            TextButton(
                                onClick = {
                                    if (selectedOptionId == null && question == state.currentQuestion && !state.loading) {
                                        selectedOptionId = "replace_question"
                                        onRetry()
                                    }
                                },
                                enabled = selectedOptionId == null && question == state.currentQuestion && !state.loading,
                                modifier = Modifier.fillMaxWidth().testTag("diagnostic_replace_question")
                            ) {
                                Text("No entendí, quiero otro reto")
                            }
                            Text(
                                "Puedes cambiar la pregunta sin perder tu avance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}
