package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Presentation-only contract. The caller supplies approved content for the current phase.
 * Never pass rubric, answer keys, cognitive diagnoses or calibration notes into this UI.
 * The engine must authorize delayed retrieval with recorded exposure and server time.
 */
data class MangaDialogueUi(val speaker: String, val text: String, val kind: String = "habla")
data class MangaPanelUi(
    val number: Int,
    val sceneDescription: String,
    val action: String,
    val narration: String?,
    val dialogues: List<MangaDialogueUi>,
    val soundEffects: List<String> = emptyList(),
    val imageKey: String? = null
)
data class MangaOptionUi(val id: String, val text: String)
enum class MangaPhase { LEARN_THEN_QUESTION, QUESTION_ONLY }

data class MangaDiagnosticContent(
    val activityId: String,
    val activityVersion: String,
    val title: String,
    val instructions: String,
    val panels: List<MangaPanelUi>,
    val question: String,
    val questionContext: String,
    val options: List<MangaOptionUi>,
    val phase: MangaPhase,
    val isPreference: Boolean = false
) {
    init {
        require(activityId.isNotBlank() && activityVersion.isNotBlank())
        require(title.isNotBlank() && question.isNotBlank())
        require(options.size in 3..5 && options.all { it.id.isNotBlank() && it.text.isNotBlank() })
        require(options.map { it.id }.distinct().size == options.size)
        require(panels.map { it.number } == (1..panels.size).toList())
        require(phase != MangaPhase.LEARN_THEN_QUESTION || panels.isNotEmpty())
        require(phase != MangaPhase.QUESTION_ONLY || panels.isEmpty()) {
            "Retrieval content must not carry teaching panels."
        }
    }
}

/**
 * A manga episode is a reading experience, not a quiz with a decorative header.
 * Artwork is optional: approved narration and dialogue are always readable as text.
 * onSubmit returns true only when the parent accepts the option for submission.
 * A failed asynchronous submission may be unlocked by changing retryRevision.
 */
@Composable
fun MangaDiagnosticReader(
    content: MangaDiagnosticContent,
    sessionId: String,
    onSubmit: (optionId: String) -> Boolean,
    modifier: Modifier = Modifier,
    submitting: Boolean = false,
    retryRevision: Int = 0,
    imageFor: @Composable (String) -> Painter? = { null },
    customArt: (@Composable (MangaPanelUi) -> Unit)? = null,
    initialPanel: Int = 0,
    resumeQuestion: Boolean = false,
    onQuestionChange: ((Boolean) -> Unit)? = null,
    narrationSpeed: androidx.compose.runtime.MutableState<Float>? = null,
    onPanelChange: (Int) -> Unit = {}
) {
    val key = "${sessionId}:${content.activityId}:${content.activityVersion}:${content.phase}"
    var panelIndex by rememberSaveable(key) {
        mutableIntStateOf(initialPanel.coerceIn(0, content.panels.lastIndex.coerceAtLeast(0)))
    }
    var questionVisible by rememberSaveable(key) {
        mutableStateOf(content.phase == MangaPhase.QUESTION_ONLY || (resumeQuestion && onQuestionChange != null))
    }
    var selectedId by rememberSaveable(key) { mutableStateOf<String?>(null) }
    var accepted by rememberSaveable(key, retryRevision) { mutableStateOf(false) }
    val panel = content.panels.getOrNull(panelIndex)
    Column(
        modifier = modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (questionVisible) (if (content.isPreference) "Tu preferencia" else "Tu reto") else "Manga educativo",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(content.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() })
        Text("Lee a tu ritmo", style = MaterialTheme.typography.labelMedium)
        val spoken = if (!questionVisible && panel != null) {
            listOfNotNull(panel.sceneDescription, panel.narration)
                .plus(panel.dialogues.map { "${it.speaker}: ${it.text}" }).joinToString(". ")
        } else {
            listOf(content.question, content.questionContext)
                .plus(content.options.map { it.text }).filter { it.isNotBlank() }.joinToString(". ")
        }
        NarrationControl(text = spoken, speedState = narrationSpeed, label = if (questionVisible) "Escuchar reto" else "Escuchar viñeta")
        if (!questionVisible && panel != null) {
            LinearProgressIndicator(
                progress = { (panelIndex + 1).toFloat() / content.panels.size },
                modifier = Modifier.fillMaxWidth().height(8.dp)
            )
            Text("Viñeta ${panelIndex + 1} de ${content.panels.size}", style = MaterialTheme.typography.labelLarge)
            AnimatedContent(
                targetState = panel,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f),
                label = "mangaPanel"
            ) { visiblePanel ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (visiblePanel.number == 1 && content.instructions.isNotBlank()) {
                        Text(content.instructions, style = MaterialTheme.typography.bodyMedium)
                    }
                    MangaPanelCard(visiblePanel, imageFor, customArt)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        if (panelIndex > 0) {
                            panelIndex--
                            onPanelChange(panelIndex)
                        }
                    },
                    enabled = panelIndex > 0,
                    modifier = Modifier.weight(1f).testTag("manga_previous")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Anterior")
                }
                Button(
                    onClick = {
                        if (panelIndex < content.panels.lastIndex) {
                            panelIndex++
                            onPanelChange(panelIndex)
                        }
                        else {
                            questionVisible = true
                            onQuestionChange?.invoke(true)
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("manga_next")
                ) {
                    Text(if (panelIndex == content.panels.lastIndex) "Ir al reto" else "Siguiente")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        } else {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("manga_question"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onQuestionChange != null && content.phase == MangaPhase.LEARN_THEN_QUESTION && panel != null) {
                    TextButton(
                        enabled = !accepted && !submitting,
                        onClick = { questionVisible = false; onQuestionChange(false) },
                        modifier = Modifier.testTag("manga_review_panels")
                    ) { Text("Revisar viñetas") }
                }
                if (content.phase == MangaPhase.QUESTION_ONLY && content.instructions.isNotBlank()) {
                    Text(content.instructions, style = MaterialTheme.typography.bodyMedium)
                }
                if (content.isPreference) {
                    Text("No hay una respuesta correcta o incorrecta.", color = MaterialTheme.colorScheme.secondary)
                }
                Text(content.question, style = MaterialTheme.typography.titleLarge)
                if (content.questionContext.isNotBlank()) Text(content.questionContext)
                content.options.forEach { option ->
                    val selected = selectedId == option.id
                    Surface(
                        onClick = { selectedId = option.id },
                        enabled = !submitting && !accepted,
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("manga_option_${option.id}")
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(option.text, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            Button(
                onClick = {
                    val id = selectedId
                    if (id != null && !accepted && !submitting) {
                        accepted = true
                        if (!onSubmit(id)) accepted = false
                    }
                },
                enabled = selectedId != null && !accepted && !submitting,
                modifier = Modifier.fillMaxWidth().testTag("manga_submit")
            ) {
                Text(if (accepted || submitting) "Registrando respuesta…" else "Confirmar respuesta")
            }
        }
    }
}

@Composable
private fun MangaPanelCard(panel: MangaPanelUi, imageFor: @Composable (String) -> Painter?, customArt: (@Composable (MangaPanelUi) -> Unit)?) {
    val art = if (panel.imageKey != null) imageFor(panel.imageKey) else null
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("manga_panel_${panel.number}"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (customArt != null) {
                customArt(panel)
            } else if (art != null) {
                Image(
                    painter = art,
                    contentDescription = panel.sceneDescription,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    contentScale = ContentScale.Fit
                )
            } else {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Escena narrada · ilustración pendiente", style = MaterialTheme.typography.labelMedium)
                        }
                        Text(panel.sceneDescription, style = MaterialTheme.typography.bodyMedium)
                        if (panel.action.isNotBlank()) Text(panel.action, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            panel.narration?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
            panel.dialogues.forEachIndexed { index, dialogue ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (index % 2 == 0) Arrangement.Start else Arrangement.End) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(0.94f),
                        shape = RoundedCornerShape(18.dp),
                        color = if (dialogue.kind == "pensamiento") MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(dialogue.speaker + if (dialogue.kind == "pensamiento") " · piensa" else "", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(dialogue.text, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            if (panel.soundEffects.isNotEmpty()) {
                Text(panel.soundEffects.joinToString(" · "), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
