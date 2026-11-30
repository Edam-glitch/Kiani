package com.example.ui.components

import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R

/*
 * MIT — Copyright (c) 2018 Rick.
 * Duolingo-Clone, 8afebeb0015f91c0500f057a5c05117573aa1c30.
 * Original XML and Java sources retained in third_party/duolingo-clone-2018.
 * WordTaskActivity / CustomWord: move selected items between bank and answer.
 * TapPairActivity: select tiles in two taps; Kiani owns verification and scoring.
 * TSTaskActivity: typed response, lock after verification.
 * The original drawable layers are used directly with Kiani palette colors.
 */
@Composable
private fun Modifier.cloneLayer(resource: Int, fill: Color, stroke: Color? = null): Modifier {
    val context = LocalContext.current
    val drawable = remember(context, resource, fill, stroke) {
        (requireNotNull(context.getDrawable(resource)).mutate() as LayerDrawable).apply {
            (getDrawable(0) as GradientDrawable).apply {
                setColor(fill.toArgb())
                if (stroke != null) setStroke(
                    context.resources.displayMetrics.density.toInt().coerceAtLeast(1), stroke.toArgb()
                )
            }
        }
    }
    return drawBehind {
        drawIntoCanvas { canvas ->
            drawable.setBounds(0, 0, size.width.toInt(), size.height.toInt())
            drawable.draw(canvas.nativeCanvas)
        }
    }
}

@Composable
internal fun CloneAssessmentAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    useQuizApp: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    if (useQuizApp) {
        QuizAppAction(onClick, modifier, enabled, content)
        return
    }
    val scheme = MaterialTheme.colorScheme
    val resource = if (enabled) R.drawable.clone_button_task_continue else R.drawable.clone_button_task_check
    Button(onClick = onClick, enabled = enabled,
        shape = RoundedCornerShape(50.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent, contentColor = scheme.onPrimary,
            disabledContentColor = scheme.onSurfaceVariant),
        modifier = modifier.heightIn(min = 60.dp).cloneLayer(resource,
            if (enabled) scheme.primary else scheme.surfaceContainerHighest),
        content = content)
}

/** Original word border + selected state, with semantic selection and native touch target. */
@Composable
internal fun CloneTaskTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    verified: Boolean? = null,
    suffix: String? = null
) {
    val scheme = MaterialTheme.colorScheme
    val fill = when (verified) {
        true -> scheme.tertiaryContainer
        false -> scheme.errorContainer
        null -> if (selected) scheme.primaryContainer else scheme.surface
    }
    val foreground = when (verified) {
        true -> scheme.onTertiaryContainer
        false -> scheme.onErrorContainer
        null -> if (selected) scheme.onPrimaryContainer else scheme.onSurface
    }
    val resource = if (selected) R.drawable.clone_custom_word_selected else R.drawable.clone_word_border
    Box(modifier.heightIn(min = 52.dp)
        .cloneLayer(resource, fill, if (selected) scheme.primary else scheme.outline)
        .selectable(selected = selected, enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = foreground)
            if (suffix != null) Text(suffix, style = MaterialTheme.typography.labelMedium, color = foreground)
        }
    }
}

/** The original two-area word bank: chosen words move into the ordered answer and back. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CloneWordBank(
    options: List<String>, selected: List<String>, locked: Boolean,
    onAdd: (String) -> Unit, onRemove: (String) -> Unit
) {
    Text("Tu respuesta", style = MaterialTheme.typography.titleMedium)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium) {
        FlowRow(Modifier.fillMaxWidth().heightIn(min = 100.dp).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (selected.isEmpty()) Text("Toca los elementos en orden.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            selected.forEachIndexed { index, word ->
                CloneTaskTile("${index + 1}. $word", true, { onRemove(word) }, enabled = !locked)
            }
        }
    }
    Text("Elementos disponibles", style = MaterialTheme.typography.labelLarge)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.filter { it !in selected }.forEach { word ->
            CloneTaskTile(word, false, { onAdd(word) }, enabled = !locked)
        }
    }
}

@Composable
internal fun CloneWrittenAnswer(
    value: String, onChange: (String) -> Unit, label: String, locked: Boolean,
    modifier: Modifier = Modifier, multiline: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    Text(label, style = MaterialTheme.typography.titleMedium)
    BasicTextField(value = value, onValueChange = onChange,
        enabled = !locked, singleLine = !multiline,
        minLines = if (multiline) 4 else 1, maxLines = if (multiline) 7 else 1,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
        cursorBrush = SolidColor(scheme.primary),
        modifier = modifier.fillMaxWidth().heightIn(min = if (multiline) 132.dp else 60.dp)
            .cloneLayer(R.drawable.clone_word_border, scheme.surface, scheme.outline)
            .semantics { contentDescription = label }.padding(14.dp))
}
