package com.example.data.sync

import android.content.Context
import android.content.SharedPreferences
import com.example.domain.pedagogy.PracticeCourse
import com.example.ui.components.WaterJourneyComic
import org.json.JSONObject

/** Export only closed, typed practice markers for the active local profile. */
internal class ScopedPracticeBackup(context: Context) {
    private val math = context.getSharedPreferences("kiani_math_review", Context.MODE_PRIVATE)
    private val manga = context.getSharedPreferences("kiani_manga_reading", Context.MODE_PRIVATE)

    private fun mathKeys(id: String) = PracticeCourse.entries.flatMap { course ->
        val scope = course.progressScope(id)
        listOf("due", "level", "completed", "best").map { "$scope:$it" }
    }.toSet()

    private fun mangaKeys(id: String): Set<String> {
        val comic = WaterJourneyComic.content
        val key = "$id:${comic.activityId}:${comic.activityVersion}"
        return setOf(key, "$key:read")
    }

    fun snapshot(id: String): JSONObject = JSONObject()
        .put("math", capture(math, mathKeys(id)))
        .put("manga", capture(manga, mangaKeys(id)))

    private fun capture(source: SharedPreferences, keys: Set<String>) = JSONObject().also { result ->
        val values = source.all
        keys.forEach { key -> values[key]?.let { value -> result.put(key, value) } }
    }

    fun validate(id: String, payload: JSONObject) {
        require(payload.keys().asSequence().toSet() == setOf("math", "manga"))
        for ((name, keys) in listOf("math" to mathKeys(id), "manga" to mangaKeys(id))) {
            val entries = payload.getJSONObject(name)
            require(entries.keys().asSequence().all { key ->
                if (key !in keys) return@all false
                val value = entries.get(key)
                when {
                    key.endsWith(":read") -> value is Boolean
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
        fillMissing(math, payload.getJSONObject("math"))
        fillMissing(manga, payload.getJSONObject("manga"))
    }

    private fun fillMissing(destination: SharedPreferences, entries: JSONObject) {
        val missing = entries.keys().asSequence().filterNot(destination::contains).toList()
        if (missing.isEmpty()) return
        val editor = destination.edit()
        for (key in missing) {
            val value = entries.get(key)
            when {
                value is Boolean -> editor.putBoolean(key, value)
                key.endsWith(":due") -> editor.putLong(key, (value as Number).toLong())
                else -> editor.putInt(key, (value as Number).toInt())
            }
        }
        check(editor.commit())
    }
}
