package com.example.ui.components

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.pedagogy.PedagogicalStrategy
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun OfflineLessonReader(
    id: String,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    initialStrategy: PedagogicalStrategy? = null,
    educationLevel: String? = null,
    onCompleted: (suspend (String, Int, Int, PedagogicalStrategy) -> Boolean)? = null
) {
    val lesson = remember(id) { OfflineLearningLibrary.open(id) } ?: return
    val scope = rememberCoroutineScope()
    val practiceSession = rememberSaveable(id) { UUID.randomUUID().toString() }
    var stage by rememberSaveable(id) { mutableIntStateOf(-1) }
    var selected by rememberSaveable(id, stage) { mutableIntStateOf(-1) }
    var checked by rememberSaveable(id, stage) { mutableStateOf(false) }
    var correct by rememberSaveable(id) { mutableIntStateOf(0) }
    var strategyKey by rememberSaveable(id) { mutableStateOf(initialStrategy?.key) }
    val strategy = strategyKey?.let(PedagogicalStrategy::fromKey)
    var setupExpanded by remember { mutableStateOf(false) }
    var conceptOpen by rememberSaveable(id, strategyKey) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveError by rememberSaveable { mutableStateOf(false) }
    val total = lesson.questions.size
    Column(modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Disponible sin internet", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Text(lesson.card.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(progress = { stage.coerceIn(0, total).toFloat() / total }, modifier = Modifier.fillMaxWidth())
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                stage < 0 -> {
                    if (strategy != null) {
                        Text("Objetivo", style = MaterialTheme.typography.titleMedium)
                        Text(lesson.card.summary)
                        Box {
                            TextButton(onClick = { setupExpanded = true }) { Text(strategy.displayName + " · Cambiar método") }
                            DropdownMenu(expanded = setupExpanded, onDismissRequest = { setupExpanded = false }) {
                                PedagogicalStrategy.entries.forEach { method ->
                                    DropdownMenuItem(text = { Text(method.displayName) }, onClick = {
                                        strategyKey = method.key
                                        setupExpanded = false
                                    })
                                }
                            }
                        }
                        Text(strategy.localTask(lesson), style = MaterialTheme.typography.bodyLarge)
                        when (educationLevel) {
                            "primaria", "secundaria" -> Text("Empieza con el ejemplo. Señala qué cambia y qué se conserva antes de responder.")
                            "tecnico", "universitario", "posgrado" -> Text("Aplica la idea a otro caso y explica qué condiciones deben cumplirse para que funcione.")
                        }
                        if (strategy.exploreBeforeReading && !conceptOpen) {
                            TextButton(onClick = { conceptOpen = true }) { Text("Ver explicación y ejemplo") }
                        }
                    }
                    if (strategy?.exploreBeforeReading != true || conceptOpen) {
                    NarrationControl(text = lesson.intro + "\n" + lesson.example, label = "Escuchar clase")
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("El concepto", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(lesson.intro, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Un ejemplo cercano", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(lesson.example, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    }
                }
                stage < total -> {
                    val q = lesson.questions[stage]
                    Text("Reto ${stage + 1} de $total", style = MaterialTheme.typography.labelLarge)
                    Text(q.prompt, style = MaterialTheme.typography.titleLarge)
                    NarrationControl(text = q.prompt + ". " + q.choices.joinToString(". "), label = "Escuchar reto")
                    q.choices.forEachIndexed { index, option ->
                        val right = checked && index == q.correctIndex
                        val wrong = checked && selected == index && !right
                        Surface(onClick = { selected = index }, enabled = !checked,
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
                    if (checked) {
                        Text(if (selected == q.correctIndex) "¡Bien hecho!" else "Revisemos el concepto", style = MaterialTheme.typography.titleMedium)
                        Text(q.explanation, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                else -> {
                    Text("Práctica completada", style = MaterialTheme.typography.headlineSmall)
                    Text("$correct de $total respuestas correctas", style = MaterialTheme.typography.titleLarge)
                    Text(if (onCompleted == null) "Puedes repetir esta práctica las veces que quieras. No modifica tus notas ni tus Koins."
                        else "Tu avance, repaso y logros se guardaron en este dispositivo. Los Koins se gestionan en el perfil sincronizado.")
                }
            }
        }
        if (saveError) Text("No pudimos guardar el avance en este dispositivo. Intenta de nuevo.", color = MaterialTheme.colorScheme.error)
        Button(
            onClick = {
                when {
                    stage < 0 -> stage = 0
                    stage >= total -> onExit()
                    !checked && selected >= 0 -> { checked = true; if (selected == lesson.questions[stage].correctIndex) correct++ }
                    checked && stage == total - 1 && onCompleted != null && strategy != null -> {
                        saving = true
                        scope.launch {
                            try {
                                saveError = !onCompleted(practiceSession, correct, total, strategy)
                                if (!saveError) stage++
                            } finally {
                                saving = false
                            }
                        }
                    }
                    checked -> stage++
                }
            },
            enabled = !saving && (stage < 0 || stage >= total || selected >= 0),
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("offline_next")
        ) {
            Text(when {
                stage < 0 -> "Comenzar práctica"
                stage >= total -> "Volver a biblioteca"
                saving -> "Guardando…"
                checked -> "Continuar"
                else -> "Comprobar"
            })
        }
    }
}
