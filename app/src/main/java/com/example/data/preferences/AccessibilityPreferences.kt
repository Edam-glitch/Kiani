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

class AccessibilityPreferences internal constructor(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.a11yDataStore)
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
    }

    private fun accentKey(owner: String?) = if (owner == null) Keys.ACCENT_THEME
        else stringPreferencesKey("accent_theme_profile_" + owner.also { require(it.isNotBlank()) })

    internal suspend fun migrateAccent(owner: String) {
        store.edit { prefs ->
            val legacy = prefs.remove(Keys.ACCENT_THEME) ?: return@edit
            val key = accentKey(owner)
            if (prefs[key] == null) prefs[key] = legacy
        }
    }

    val settingsFlow = settingsFor(null)

    internal fun settingsFor(owner: String?): Flow<AccessibilitySettings> = store.data.map { prefs ->
        AccessibilitySettings(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            fontStyle = FontStyleOption.fromKey(prefs[Keys.FONT_STYLE]),
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            accentTheme = prefs[accentKey(owner)] ?: "indigo"
        )
    }

    internal suspend fun restoreMissing(settings: AccessibilitySettings, owner: String? = null) {
        store.edit {
            if (it[Keys.THEME_MODE] == null) it[Keys.THEME_MODE] = settings.themeMode.key
            if (it[Keys.HIGH_CONTRAST] == null) it[Keys.HIGH_CONTRAST] = settings.highContrast
            if (it[Keys.FONT_STYLE] == null) it[Keys.FONT_STYLE] = settings.fontStyle.key
            if (it[Keys.FONT_SCALE] == null) it[Keys.FONT_SCALE] = settings.fontScale
            if (it[Keys.HAPTICS_ENABLED] == null) it[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
            val key = accentKey(owner)
            if (it[key] == null) it[key] = settings.accentTheme
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        store.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setFontStyle(style: FontStyleOption) {
        store.edit { it[Keys.FONT_STYLE] = style.key }
    }

    suspend fun setFontScale(scale: Float) {
        store.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        store.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setAccentTheme(theme: String, owner: String? = null) {
        require(theme in setOf("indigo", "emerald", "sunset"))
        store.edit { it[accentKey(owner)] = theme }
    }
}
