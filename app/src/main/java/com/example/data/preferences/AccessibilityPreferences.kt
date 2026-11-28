package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.a11yDataStore: DataStore<Preferences> by preferencesDataStore(name = "menti_a11y_prefs")

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "Sistema"),
    LIGHT("light", "Claro"),
    DARK("dark", "Oscuro");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class FontStyleOption(val key: String, val label: String, val description: String) {
    MODERN("modern", "Moderna (Outfit + Jakarta)", "Estilo juvenil y equilibrado"),
    READABLE("readable", "Alta legibilidad (Lexend)", "Espaciado diseñado para lectura cómoda"),
    SYSTEM("system", "Sistema Android", "Tipografía predeterminada del dispositivo");

    companion object {
        fun fromKey(key: String?): FontStyleOption = entries.firstOrNull { it.key == key } ?: MODERN
    }
}

data class AccessibilitySettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val highContrast: Boolean = false,
    val fontStyle: FontStyleOption = FontStyleOption.MODERN,
    val fontScale: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    val accentTheme: String = "indigo"
)

class AccessibilityPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
    }

    private fun normalizedScale(value: Float) = if (value.isFinite()) value.coerceIn(0.85f, 1.35f) else 1f
    private fun normalizedAccent(value: String?) = value?.takeIf { it in setOf("indigo", "emerald", "sunset") } ?: "indigo"

    val settingsFlow: Flow<AccessibilitySettings> = context.applicationContext.a11yDataStore.data.map { prefs ->
        AccessibilitySettings(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            fontStyle = FontStyleOption.fromKey(prefs[Keys.FONT_STYLE]),
            fontScale = normalizedScale(prefs[Keys.FONT_SCALE] ?: 1.0f),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            accentTheme = normalizedAccent(prefs[Keys.ACCENT_THEME])
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.applicationContext.a11yDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.applicationContext.a11yDataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setFontStyle(style: FontStyleOption) {
        context.applicationContext.a11yDataStore.edit { it[Keys.FONT_STYLE] = style.key }
    }

    suspend fun setFontScale(scale: Float) {
        context.applicationContext.a11yDataStore.edit { it[Keys.FONT_SCALE] = normalizedScale(scale) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.applicationContext.a11yDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun reset() {
        context.applicationContext.a11yDataStore.edit { prefs ->
            prefs.remove(Keys.THEME_MODE)
            prefs.remove(Keys.HIGH_CONTRAST)
            prefs.remove(Keys.FONT_STYLE)
            prefs.remove(Keys.FONT_SCALE)
            prefs.remove(Keys.HAPTICS_ENABLED)
            prefs.remove(Keys.ACCENT_THEME)
        }
    }

    suspend fun setAccentTheme(theme: String) {
        context.applicationContext.a11yDataStore.edit { it[Keys.ACCENT_THEME] = normalizedAccent(theme) }
    }
}
