package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.AccessibilityPreferences
import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.FontStyleOption
import com.example.data.preferences.ThemeMode
import com.example.ui.theme.buildMentiTypography
import com.example.ui.theme.resolveKianiColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccessibilityCompletionTest {
    private fun contrast(a: Color, b: Color): Float {
        val x = a.luminance()
        val y = b.luminance()
        return (maxOf(x,y) + .05f) / (minOf(x,y) + .05f)
    }

    @Test fun foregroundsRemainReadableAcrossAllAccentAndContrastModes() {
        for (dark in listOf(false,true)) for (high in listOf(false,true))
            for (accent in listOf("indigo","emerald","sunset")) {
                val colors = resolveKianiColors(AccessibilitySettings(highContrast = high, accentTheme = accent),dark)
                val pairs = listOf(colors.primary to colors.onPrimary, colors.secondary to colors.onSecondary,
                    colors.background to colors.onBackground, colors.surface to colors.onSurface,
                    colors.surfaceVariant to colors.onSurfaceVariant)
                pairs.forEach { (a,b) ->
                    assertTrue("$accent dark=$dark contrast=$high: ${contrast(a,b)}",contrast(a,b) >= 4.5f)
                }
            }
    }

    @Test fun eachTypographyRoleUsesSelectedScale() {
        for (style in FontStyleOption.entries) {
            val base = buildMentiTypography(style,1f)
            val large = buildMentiTypography(style,1.3f)
            val pairs = listOf(base.displayLarge to large.displayLarge, base.displayMedium to large.displayMedium,
                base.displaySmall to large.displaySmall, base.headlineLarge to large.headlineLarge,
                base.headlineMedium to large.headlineMedium, base.headlineSmall to large.headlineSmall,
                base.titleLarge to large.titleLarge, base.titleMedium to large.titleMedium,
                base.titleSmall to large.titleSmall, base.bodyLarge to large.bodyLarge,
                base.bodyMedium to large.bodyMedium, base.bodySmall to large.bodySmall,
                base.labelLarge to large.labelLarge, base.labelMedium to large.labelMedium,
                base.labelSmall to large.labelSmall)
            pairs.forEach { (normal, scaled) -> assertEquals(normal.fontSize.value * 1.3f, scaled.fontSize.value, .01f) }
        }
    }

    @Test fun preferencesPersistNormalizeAndResetWithoutAccount() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AccessibilityPreferences(context)
        try {
            prefs.reset()
            prefs.setThemeMode(ThemeMode.DARK)
            prefs.setHighContrast(true)
            prefs.setFontStyle(FontStyleOption.READABLE)
            prefs.setFontScale(1.3f)
            prefs.setHapticsEnabled(false)
            prefs.setAccentTheme("emerald")
            assertEquals(AccessibilitySettings(ThemeMode.DARK,true,FontStyleOption.READABLE,1.3f,false,"emerald"),
                AccessibilityPreferences(context).settingsFlow.first())
            prefs.setFontScale(Float.NaN)
            prefs.setAccentTheme("invalid")
            val normalized = prefs.settingsFlow.first()
            assertEquals(1f,normalized.fontScale,0f)
            assertEquals("indigo",normalized.accentTheme)
            prefs.reset()
            assertEquals(AccessibilitySettings(),prefs.settingsFlow.first())
        } finally { prefs.reset() }
    }
}
