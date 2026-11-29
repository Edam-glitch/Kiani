package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.VirtualPet

/** Kiani's own study trail: the real companion, real progress, no decorative metrics. */
@Composable
internal fun KianiStudyJourney(
    pet: VirtualPet?, title: String, detail: String, completed: Int, total: Int,
    onContinue: () -> Unit, onVisit: () -> Unit,
    continueTag: String = "guest_discover", continueLabel: String = "Continuar aprendiendo",
    visitTag: String? = null, visitLabel: String = "Visitar a Mochi"
) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.extraLarge, color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Tu próxima clase", style = MaterialTheme.typography.labelLarge)
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(detail, style = MaterialTheme.typography.bodyMedium)
            Box(Modifier.fillMaxWidth().height(142.dp), contentAlignment = Alignment.CenterEnd) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val trail = Path().apply {
                        moveTo(w * .06f, h * .82f)
                        cubicTo(w * .20f, h * .82f, w * .19f, h * .26f, w * .42f, h * .38f)
                        cubicTo(w * .55f, h * .46f, w * .52f, h * .76f, w * .78f, h * .57f)
                    }
                    drawPath(trail, colors.onPrimaryContainer.copy(alpha = .20f), style = Stroke(width = 5.dp.toPx()))
                    listOf(Offset(w * .06f, h * .82f), Offset(w * .42f, h * .38f)).forEachIndexed { i, point ->
                        drawCircle(colors.primary, 13.dp.toPx(), point)
                        drawCircle(colors.onPrimary, (if (completed > i) 6 else 3).dp.toPx(), point)
                    }
                    drawCircle(colors.surface.copy(alpha = .65f), h * .46f, Offset(w * .80f, h * .52f))
                }
                PetAvatarView(pet = pet, size = 130.dp, animateFloat = true)
            }
            if (pet != null) Text("Aprende junto a ${pet.name}", style = MaterialTheme.typography.labelLarge)
            Text("$completed de $total clases completadas", style = MaterialTheme.typography.labelLarge)
            LinearWavyProgressIndicator(progress = { (completed.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(), color = colors.primary, trackColor = colors.surface)
            Button(onClick = onContinue, shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(continueTag)) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(continueLabel)
            }
            TextButton(onClick = onVisit, modifier = Modifier.align(Alignment.End).then(if (visitTag == null) Modifier else Modifier.testTag(visitTag))) { Text(visitLabel) }
        }
    }
}
