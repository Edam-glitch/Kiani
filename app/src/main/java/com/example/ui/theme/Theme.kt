package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.ThemeMode

private val MentiLightColorScheme = lightColorScheme(
    primary = MentiIndigo,
    onPrimary = Color.White,
    primaryContainer = MentiIndigoContainer,
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = MentiMint,
    onSecondary = Color.White,
    secondaryContainer = MentiMintContainer,
    onSecondaryContainer = Color(0xFF042F2E),
    tertiary = MentiAmber,
    onTertiary = Color(0xFF2B1900),
    tertiaryContainer = MentiAmberContainer,
    onTertiaryContainer = Color(0xFF451A03),
    error = MentiCoral,
    onError = Color.White,
    errorContainer = MentiCoralContainer,
    onErrorContainer = Color(0xFF4C0519),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline
)

private val MentiDarkColorScheme = darkColorScheme(
    primary = MentiIndigoLight,
    onPrimary = Color(0xFF0F0D3D),
    primaryContainer = MentiIndigoDarkContainer,
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = MentiMintLight,
    onSecondary = Color(0xFF002D28),
    secondaryContainer = MentiMintDarkContainer,
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF2B1900),
    tertiaryContainer = MentiAmberDarkContainer,
    onTertiaryContainer = Color(0xFFFEF3C7),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = MentiCoralDarkContainer,
    onErrorContainer = Color(0xFFFFE4E6),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline
)

private val HighContrastLightColorScheme = lightColorScheme(
    primary = HcLightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6D8FF),
    onPrimaryContainer = Color.Black,
    secondary = HcLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB2F5EA),
    onSecondaryContainer = Color.Black,
    tertiary = Color(0xFF92400E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFDE68A),
    onTertiaryContainer = Color.Black,
    error = Color(0xFF9F1239),
    onError = Color.White,
    errorContainer = Color(0xFFFFCCD5),
    onErrorContainer = Color.Black,
    background = HcLightBackground,
    onBackground = HcLightOnSurface,
    surface = Color.White,
    onSurface = HcLightOnSurface,
    surfaceVariant = HcLightSurfaceVariant,
    onSurfaceVariant = Color(0xFF1E293B),
    outline = Color(0xFF0F172A)
)

private val HighContrastDarkColorScheme = darkColorScheme(
    primary = HcDarkPrimary,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF262378),
    onPrimaryContainer = Color.White,
    secondary = HcDarkSecondary,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF084B45),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFFDE047),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF5C4200),
    onTertiaryContainer = Color.White,
    error = Color(0xFFFF8FA3),
    onError = Color.Black,
    errorContainer = Color(0xFF6B0B24),
    onErrorContainer = Color.White,
    background = HcDarkBackground,
    onBackground = HcDarkOnSurface,
    surface = HcDarkSurface,
    onSurface = HcDarkOnSurface,
    surfaceVariant = HcDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFE2E8F0),
    outline = Color(0xFFFFFFFF)
)

val MentiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MentiTheme(
    accessibility: AccessibilitySettings = AccessibilitySettings(),
    content: @Composable () -> Unit
) {
    val isDark = when (accessibility.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val finalScheme = resolveKianiColors(accessibility, isDark)

    MaterialExpressiveTheme(
        colorScheme = finalScheme,
        typography = buildMentiTypography(
            fontStyle = accessibility.fontStyle,
            scale = accessibility.fontScale
        ),
        shapes = MentiShapes,
        content = content
    )
}

internal fun resolveKianiColors(accessibility: AccessibilitySettings, isDark: Boolean): androidx.compose.material3.ColorScheme {
    val baseScheme = when {
        accessibility.highContrast && isDark -> HighContrastDarkColorScheme
        accessibility.highContrast && !isDark -> HighContrastLightColorScheme
        isDark -> MentiDarkColorScheme
        else -> MentiLightColorScheme
    }

    // Explicit tonal surfaces use the approved neutral palette rather than Material defaults.
    val tonalScheme = baseScheme.copy(
        surfaceContainerLowest = baseScheme.background,
        surfaceContainerLow = lerp(baseScheme.background, baseScheme.surface, .55f),
        surfaceContainer = baseScheme.surface,
        surfaceContainerHigh = lerp(baseScheme.surface, baseScheme.surfaceVariant, .48f),
        surfaceContainerHighest = baseScheme.surfaceVariant,
        outlineVariant = baseScheme.outline.copy(alpha = 1f)
    )
    return when (accessibility.accentTheme) {
        "emerald" -> if (accessibility.highContrast) tonalScheme else tonalScheme.copy(
            primary = if (isDark) MentiMintLight else MentiMint,
            onPrimary = if (isDark) Color(0xFF002D28) else Color.White,
            secondary = if (isDark) MentiIndigoLight else MentiIndigo,
            onSecondary = if (isDark) Color(0xFF0F0D3D) else Color.White
        )
        "sunset" -> if (accessibility.highContrast) tonalScheme else tonalScheme.copy(
            primary = if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48),
            onPrimary = if (isDark) Color(0xFF4C0519) else Color.White,
            secondary = if (isDark) Color(0xFFFBBF24) else MentiAmber,
            onSecondary = Color(0xFF2B1900)
        )
        else -> tonalScheme
    }

}
