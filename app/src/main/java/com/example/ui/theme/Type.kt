package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.preferences.FontStyleOption

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
    Font(R.font.outfit, FontWeight.ExtraBold)
)

val PlusJakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val LexendFontFamily = FontFamily(
    Font(R.font.lexend, FontWeight.Normal),
    Font(R.font.lexend, FontWeight.Medium),
    Font(R.font.lexend, FontWeight.SemiBold),
    Font(R.font.lexend, FontWeight.Bold)
)

fun buildMentiTypography(
    fontStyle: FontStyleOption = FontStyleOption.MODERN,
    scale: Float = 1.0f
): Typography {
    val displayFamily = when (fontStyle) {
        FontStyleOption.MODERN -> OutfitFontFamily
        FontStyleOption.READABLE -> LexendFontFamily
        FontStyleOption.SYSTEM -> FontFamily.SansSerif
    }
    val bodyFamily = when (fontStyle) {
        FontStyleOption.MODERN -> PlusJakartaFontFamily
        FontStyleOption.READABLE -> LexendFontFamily
        FontStyleOption.SYSTEM -> FontFamily.SansSerif
    }
    val s = if (scale.isFinite()) scale.coerceIn(0.85f, 1.35f) else 1f
    val extraSpacing = if (fontStyle == FontStyleOption.READABLE) 0.4f else 0f

    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (36 * s).sp,
            lineHeight = (44 * s).sp,
            letterSpacing = (-0.5 + extraSpacing).sp
        ),
        displayMedium = TextStyle(fontFamily = displayFamily, fontWeight = FontWeight.Bold,
            fontSize = (32 * s).sp, lineHeight = (40 * s).sp, letterSpacing = extraSpacing.sp),
        displaySmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (28 * s).sp,
            lineHeight = (35 * s).sp,
            letterSpacing = (-0.2 + extraSpacing).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (24 * s).sp,
            lineHeight = (31 * s).sp,
            letterSpacing = extraSpacing.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (20 * s).sp,
            lineHeight = (27 * s).sp,
            letterSpacing = extraSpacing.sp
        ),
        headlineSmall = TextStyle(fontFamily = displayFamily, fontWeight = FontWeight.Bold,
            fontSize = (18 * s).sp, lineHeight = (25 * s).sp, letterSpacing = extraSpacing.sp),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18 * s).sp,
            lineHeight = (24 * s).sp,
            letterSpacing = extraSpacing.sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16 * s).sp,
            lineHeight = (22 * s).sp,
            letterSpacing = (0.1 + extraSpacing).sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14 * s).sp,
            lineHeight = (20 * s).sp,
            letterSpacing = (0.1 + extraSpacing).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (16 * s).sp,
            lineHeight = (24 * s).sp,
            letterSpacing = (0.2 + extraSpacing).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14 * s).sp,
            lineHeight = (21 * s).sp,
            letterSpacing = (0.2 + extraSpacing).sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12 * s).sp,
            lineHeight = (18 * s).sp,
            letterSpacing = (0.25 + extraSpacing).sp
        ),
        labelLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (14 * s).sp,
            lineHeight = (20 * s).sp,
            letterSpacing = (0.1 + extraSpacing).sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (12 * s).sp,
            lineHeight = (16 * s).sp,
            letterSpacing = (0.3 + extraSpacing).sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11 * s).sp,
            lineHeight = (15 * s).sp,
            letterSpacing = (0.3 + extraSpacing).sp
        )
    )
}
