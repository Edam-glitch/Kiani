package com.example.jetsnack.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.MentiTheme

/** Kiani bridge: retain all original active palette roles, including accessibility. */
object JetsnackTheme {
    val colors: KianiJetsnackColors
        @Composable get() {
            val s = MaterialTheme.colorScheme
            // Interactive text must contrast with the interactive gradient (primary).
            // Mapping it to onSurfaceVariant made JetsnackButton labels low-contrast.
            return KianiJetsnackColors(s.surface, s.outline, s.onSurface, s.onSurfaceVariant,
                s.onPrimary, s.onSurfaceVariant, listOf(s.primary, s.primary),
                listOf(s.surfaceVariant, s.surfaceVariant))
        }
}

data class KianiJetsnackColors(
    val uiBackground: Color, val uiBorder: Color,
    val textPrimary: Color, val textSecondary: Color,
    val textInteractive: Color, val textHelp: Color,
    val interactivePrimary: List<Color>, val interactiveSecondary: List<Color>
)

@Composable
fun JetsnackTheme(content: @Composable () -> Unit) = MentiTheme(content = content)
