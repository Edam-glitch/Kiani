package com.example.data.sync

import android.content.Context
import com.example.data.model.EducationLevels
import android.content.SharedPreferences
import com.example.data.preferences.AccessibilityPreferences
import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.FontStyleOption
import com.example.data.preferences.ThemeMode
import com.example.domain.pedagogy.KalePresentationChoice
import com.example.domain.pedagogy.KalePaceChoice
import com.example.domain.pedagogy.KaleChallengeChoice
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.PracticeSchedule
import com.example.ui.components.MochiAudio
import com.example.ui.components.WaterJourneyComic
import kotlinx.coroutines.flow.first
import org.json.JSONObject

/** Export only closed, typed practice markers for the active local profile. */
internal class ScopedPracticeBackup(
    private val context: Context,
    private val accessibility: AccessibilityPreferences = AccessibilityPreferences(context)
) {
    private val math = context.getSharedPreferences("kiani_math_review", Context.MODE_PRIVATE)
    private val manga = context.getSharedPreferences("kiani_manga_reading", Context.MODE_PRIVATE)

    private fun mathKeys(id: String) = PracticeCourse.entries.flatMap { course ->
        val scope = course.progressScope(id)
        listOf("due", "level", "completed", "best").map { "$scope:$it" } +
            listOf("$scope:presentation", "$scope:pace", "$scope:challenge")
    }.toSet()

    private fun mangaKeys(id: String): Set<String> {
        val comic = WaterJourneyComic.content
        val key = "$id:${comic.activityId}:${comic.activityVersion}"
        return setOf(key, "$key:read")
    }

    // Portable keys always name the level, even when local legacy keys do not.
    private fun portableKeys(id: String) = EducationLevels.labels.keys.flatMap { grade ->
        mathKeys("$id:grade:$grade")
    }.toSet()

    private fun practiceSnapshot(id: String): JSONObject {
        val grade = math.getString("$id:review_grade", null)
        val result = capture(math, portableKeys(id))
        val local = capture(math, mathKeys(id))
        for (key in local.keys()) {
            val target = if (grade != null && grade in EducationLevels.labels.keys)
                "$id:grade:$grade" + key.removePrefix(id) else key
            result.put(target, local.get(key))
        }
        return result
    }

    fun snapshot(id: String): JSONObject = JSONObject()
        .put("math", practiceSnapshot(id))
        .put("manga", capture(manga, mangaKeys(id)))

    suspend fun snapshotSettings(id: String): JSONObject {
        val settings = accessibility.settingsFor(id).first()
        return JSONObject()
            .put("theme", settings.themeMode.key)
            .put("contrast", settings.highContrast)
            .put("font", settings.fontStyle.key)
            .put("scale", settings.fontScale.toDouble())
            .put("haptics", settings.hapticsEnabled)
            .put("accent", settings.accentTheme)
            .put("volume", MochiAudio.volume(context).toDouble())
            .put("muted", MochiAudio.muted(context))
    }

    private data class DeviceSettings(val accessibility: AccessibilitySettings, val volume: Float, val muted: Boolean)

    private fun readSettings(json: JSONObject): DeviceSettings {
        require(json.keys().asSequence().toSet() ==
            setOf("theme", "contrast", "font", "scale", "haptics", "accent", "volume", "muted"))
        val theme = ThemeMode.entries.single { it.key == json.get("theme") }
        val font = FontStyleOption.entries.single { it.key == json.get("font") }
        val scale = (json.get("scale") as Number).toFloat()
        val volume = (json.get("volume") as Number).toFloat()
        val accent = json.get("accent") as String
        require(scale in 0.85f..1.35f && volume in 0f..1f && accent in setOf("indigo", "emerald", "sunset"))
        return DeviceSettings(
            AccessibilitySettings(theme, json.get("contrast") as Boolean, font, scale,
                json.get("haptics") as Boolean, accent),
            volume,
            json.get("muted") as Boolean
        )
    }

    private fun capture(source: SharedPreferences, keys: Set<String>) = JSONObject().also { result ->
        val values = source.all
        keys.forEach { key -> values[key]?.let { value -> result.put(key, value) } }
    }

    fun validate(id: String, payload: JSONObject) {
        require(payload.keys().asSequence().toSet() == setOf("math", "manga"))
        for ((name, keys) in listOf("math" to (mathKeys(id) + portableKeys(id)), "manga" to mangaKeys(id))) {
            val entries = payload.getJSONObject(name)
            require(entries.keys().asSequence().all { key ->
                if (key !in keys) return@all false
                val value = entries.get(key)
                when {
                    key.endsWith(":read") -> value is Boolean
                    key.endsWith(":presentation") -> value is String &&
                        KalePresentationChoice.entries.any { it.key == value }
                    key.endsWith(":pace") -> value is String &&
                        KalePaceChoice.entries.any { it.key == value }
                    key.endsWith(":challenge") -> value is String &&
                        KaleChallengeChoice.entries.any { it.key == value }
                    key.endsWith(":due") -> value is Number && value.toDouble() == value.toLong().toDouble() &&
                        value.toLong() in 0..10_000_000
                    else -> value is Number && value.toDouble() == value.toInt().toDouble() &&
                        value.toInt() in 0..10_000_000
                }
            })
        }
    }

    fun restore(id: String, payload: JSONObject) {
        validate(id, payload)
        synchronized(PracticeSchedule) {
            restoreReviews(id, payload.getJSONObject("math"))
        }
        fillMissing(manga, payload.getJSONObject("manga"))
    }

    private fun restoreReviews(id: String, entries: JSONObject) {
        val restored = JSONObject()
        val initial = math.getString("$id:review_grade", null)
        val prefix = "$id:grade:$initial:"
        for (key in entries.keys()) {
            val target = if (initial != null && key.startsWith(prefix))
                "$id:" + key.removePrefix(prefix) else key
            restored.put(target, entries.get(key))
        }
        // Publish the binding and dates together before a screen can claim the old keys.
        if (initial == null && entries.keys().asSequence().any { it.startsWith("$id:grade:") }) {
            restored.put("$id:review_grade", "")
        }
        fillMissing(math, restored)
    }

    fun validateSettings(payload: JSONObject) {
        readSettings(payload)
    }

    suspend fun restoreSettings(id: String, payload: JSONObject) {
        val settings = readSettings(payload)
        accessibility.restoreMissing(settings.accessibility, id)
        MochiAudio.restoreMissing(context, settings.volume, settings.muted)
    }

    private fun fillMissing(destination: SharedPreferences, entries: JSONObject) {
        val missing = entries.keys().asSequence().filterNot(destination::contains).toList()
        if (missing.isEmpty()) return
        val editor = destination.edit()
        for (key in missing) {
            val value = entries.get(key)
            when {
                value is Boolean -> editor.putBoolean(key, value)
                key.endsWith(":presentation") || key.endsWith(":pace") ||
                    key.endsWith(":challenge") || key.endsWith(":review_grade") -> editor.putString(key, value as String)
                key.endsWith(":due") -> editor.putLong(key, (value as Number).toLong())
                else -> editor.putInt(key, (value as Number).toInt())
            }
        }
        check(editor.commit())
    }
}
