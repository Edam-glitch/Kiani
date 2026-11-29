package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Native Material button with a shallow tactile edge; no custom gesture or semantics. */
@Composable
internal fun KianiActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val edge = if (enabled) lerp(scheme.primary, scheme.onPrimaryContainer, .32f) else scheme.outlineVariant
    Button(
        onClick = onClick, enabled = enabled, interactionSource = interaction,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.padding(bottom = 4.dp).heightIn(min = 56.dp).drawBehind {
            if (!pressed) drawRoundRect(edge, topLeft = Offset(0f, 4.dp.toPx()),
                size = size, cornerRadius = CornerRadius(18.dp.toPx()))
        },
        content = content
    )
}

/** One real class in the path. No invented locks or milestones. */
@Composable
internal fun KianiTrailNode(
    title: String, category: String, detail: String, status: String,
    completed: Boolean, recommended: Boolean, index: Int,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val nodeColor = when { recommended -> colors.primary; completed -> colors.secondaryContainer; else -> colors.surfaceContainerHighest }
    val iconColor = when { recommended -> colors.onPrimary; completed -> colors.onSecondaryContainer; else -> colors.onSurface }
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), color = colors.surface,
        shape = MaterialTheme.shapes.large) {
        Row(Modifier.padding(vertical = 10.dp, horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.width(76.dp).height(92.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val x = size.width * .5f
                    drawLine(colors.outlineVariant, Offset(x,0f), Offset(x,size.height), strokeWidth = 3.dp.toPx())
                }
                Surface(shape = RoundedCornerShape(24.dp), color = nodeColor,
                    modifier = Modifier.offset(x = if (index % 2 == 0) (-5).dp else 5.dp).size(62.dp).drawBehind {
                        drawRoundRect(lerp(nodeColor, colors.onSurface, .20f), topLeft = Offset(0f, 4.dp.toPx()),
                            size = size, cornerRadius = CornerRadius(24.dp.toPx()))
                    }) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(if (completed) Icons.Rounded.CheckCircle else if (recommended) Icons.Rounded.PlayArrow else Icons.Rounded.School,
                            contentDescription = null, tint = iconColor, modifier = Modifier.size(30.dp))
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(category, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(detail, style = MaterialTheme.typography.bodyMedium)
                Text(status, style = MaterialTheme.typography.labelLarge, color = colors.primary)
            }
        }
    }
}
