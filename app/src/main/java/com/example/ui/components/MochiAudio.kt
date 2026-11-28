package com.example.ui.components

import android.content.Context

/** Sample-only audio. A missing or still-loading effect stays silent. */
object MochiAudio {
    private fun prefs(context: Context) = context.getSharedPreferences("mochi_audio", Context.MODE_PRIVATE)
    fun volume(context: Context) = prefs(context).getFloat("volume", .35f).coerceIn(0f, 1f)
    // Preserve explicitly saved user preferences; fresh installs start with gentle sound.
    fun muted(context: Context) = prefs(context).getBoolean("muted", false)
    fun setVolume(context: Context, value: Float) {
        prefs(context).edit().putFloat("volume", value.coerceIn(0f, 1f)).apply()
        preload(context)
    }
    fun setMuted(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean("muted", value).apply()
        if (value) MochiSampleAudio.stopAll() else preload(context)
    }
    fun preload(context: Context) {
        if (!muted(context) && volume(context) > 0f) MochiSampleAudio.preload(context)
    }
    fun play(context: Context, event: String) {
        val app = context.applicationContext
        val gain = volume(app)
        if (!muted(app) && gain > 0f) MochiSampleAudio.play(app, event, gain)
    }
}
