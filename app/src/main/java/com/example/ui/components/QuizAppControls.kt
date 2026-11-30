package com.example.ui.components

import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Original MIT QuizApp XML drawables (KeyboardException/QuizApp, f35857e).
 * The imported geometry and pressed/disabled states are rendered directly.
 * Only the two layer colors are resolved from the approved Kiani palette.
 * Native Compose semantics and Kiani's existing assessment callbacks remain intact.
 */
@Composable
internal fun QuizAppAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val resource = when {
        !enabled -> R.drawable.quizapp_button_base_disabled
        pressed -> R.drawable.quizapp_button_green_active
        else -> R.drawable.quizapp_button_green_enabled
    }
    val face = if (enabled) colors.primary else colors.surfaceContainerHighest
    val edge = lerp(face, colors.onSurface, .25f)
    val drawable = remember(context, resource, face, edge) {
        (requireNotNull(context.getDrawable(resource)).mutate() as LayerDrawable).apply {
            (getDrawable(0) as GradientDrawable).setColor(edge.toArgb())
            (getDrawable(1) as GradientDrawable).setColor(face.toArgb())
        }
    }
    Button(
        onClick = onClick, enabled = enabled, interactionSource = interaction,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent, disabledContainerColor = Color.Transparent,
            contentColor = colors.onPrimary, disabledContentColor = colors.onSurfaceVariant
        ),
        modifier = modifier.heightIn(min = 60.dp).drawBehind {
            drawIntoCanvas { canvas ->
                drawable.setBounds(0, 0, size.width.toInt(), size.height.toInt())
                drawable.draw(canvas.nativeCanvas)
            }
        },
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
        content = content
    )
}
