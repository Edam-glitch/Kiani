package com.example.ui.pedagogy.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.NarrationControl
import com.example.ui.pedagogy.profile.ProfileEvent.Command.*

@Composable
internal fun QuestionContent(
    page: ProfilePage.Question,
    reduced: Boolean,
    reader: ActivityReader?,
    send: (ProfileEvent) -> Unit
) {
    val card = page.activity
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {
            heading()
            paneTitle = "Actividad ${card.step + 1}"
            liveRegion = LiveRegionMode.Polite
        }) {
            Text("Actividad ${card.step + 1}", style = MaterialTheme.typography.labelLarge,
                color = colors.onPrimaryContainer)
            Text(card.topic, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                color = colors.onPrimaryContainer)
        }
        FilledTonalIconButton({ send(PAUSE) }, Modifier.size(48.dp).testTag("pause")) {
            Icon(Icons.Rounded.Pause, "Pausar el recorrido")
        }
    }
    // Count only acknowledged steps. The optional verification has no empty twelfth slot.
    if (card.step > 0) SavedSteps(card.step)
    val (guide, message) = when {
        card.step == 11 -> Guide.ENCOURAGE to "Esta es la última actividad. También puedes pasarla."
        card.step == 9 -> Guide.CURIOUS to "Puedes elegir lo que te sirve, aunque solo lo hagas a veces."
        card.step == 6 -> Guide.CURIOUS to "Puedes combinar varias formas de participar."
        card.multiple -> Guide.CURIOUS to "Me interesa tu punto de vista. Aquí no hay respuestas correctas."
        card.step == 10 -> Guide.ENCOURAGE to "Ya casi terminamos. Tú decides si quieres hacer una pausa."
        card.step == 7 -> Guide.THINKING to "Puedes volver a leer el enunciado las veces que necesites."
        card.step in listOf(1, 5) -> Guide.THINKING to "Tómate el tiempo que quieras para pensar."
        else -> Guide.ENCOURAGE to "Vamos a tu ritmo. Si quieres, puedes pasar."
    }
    Speech(guide, message, reduced)
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = colors.surface) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(card.text, Modifier.testTag("prompt"), style = MaterialTheme.typography.titleMedium)
            if (card.tiles.isNotEmpty()) Tiles(card.tiles)
            Text(card.instruction, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            if (reader != null) ReadButton(reader, card)
            else NarrationControl(card.spokenText)
        }
    }
    Column(if (card.multiple) Modifier else Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        card.options.forEachIndexed { position, option ->
            val selected = option.id in page.chosen
            val choose = { send(ProfileEvent.Choose(option.id)) }
            val interaction = if (card.multiple) {
                Modifier.toggleable(selected, role = Role.Checkbox, onValueChange = { choose() })
            } else Modifier.selectable(selected, role = Role.RadioButton, onClick = choose)
            Surface(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(if (selected) 2.dp else 1.dp,
                    if (selected) colors.primary else colors.outline),
                color = if (selected) colors.primaryContainer else colors.surface,
                contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface
            ) {
                Row(Modifier.testTag("option-$position").then(interaction).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    val icon = when {
                        card.multiple && selected -> Icons.Rounded.CheckBox
                        card.multiple -> Icons.Rounded.CheckBoxOutlineBlank
                        selected -> Icons.Rounded.RadioButtonChecked
                        else -> Icons.Rounded.RadioButtonUnchecked
                    }
                    Icon(icon, null, tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant)
                    Text(option.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
    if (card.multiple && page.chosen.isNotEmpty()) {
        val count = page.chosen.size
        Text(if (count == 1) "Una opción marcada" else "$count opciones marcadas",
            Modifier.testTag("selection-count").semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.labelLarge)
    }
    Primary("Continuar", "submit", page.chosen.isNotEmpty()) { send(SUBMIT) }
    if (page.chosen.isEmpty()) Secondary("Pasar esta pregunta", "skip") { send(SKIP) }
    else Secondary("Quitar selección", "clear") { send(CLEAR) }
}

@Composable
private fun SavedSteps(count: Int) {
    val colors = MaterialTheme.colorScheme
    val text = if (count == 1) "1 actividad guardada" else "$count actividades guardadas"
    Row(Modifier.fillMaxWidth().testTag("saved-steps").semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.CheckCircle, null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface)
        if (androidx.compose.ui.platform.LocalDensity.current.fontScale < 1.3f) {
            Row(Modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(11) { i ->
                    val done = i < count
                    Box(Modifier.size(if (done) 8.dp else 5.dp)
                        .align(Alignment.CenterVertically)
                        .background(if (done) colors.primary else colors.outline, CircleShape))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tiles(labels: List<String>) {
    // The complete question already states each value in order for screen readers.
    FlowRow(Modifier.fillMaxWidth().testTag("tiles").clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEach { label ->
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer) {
                Text(label.replace("=", " · "), Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun ReadButton(reader: ActivityReader, card: ActivityCard) {
    DisposableEffect(reader, card.id) { onDispose { reader.stop() } }
    FlowRow(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton({ reader.speak(card.spokenText) }, Modifier.heightIn(min = 48.dp).testTag("read")) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null)
            Spacer(Modifier.width(6.dp))
            Text("Leer en voz alta")
        }
        IconButton({ reader.stop() }, Modifier.size(48.dp).testTag("stop")) {
            Icon(Icons.Rounded.Stop, "Detener lectura")
        }
    }
}
