package com.example.ui.components

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
internal fun MochiAmbient(room: String, enabled: Boolean = true) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var foreground by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var muted by remember(context) { mutableStateOf(MochiAudio.muted(context)) }
    var volume by remember(context) { mutableFloatStateOf(MochiAudio.volume(context)) }
    DisposableEffect(owner, context) {
        val observer = LifecycleEventObserver { _, _ -> foreground = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        val prefs = context.getSharedPreferences("mochi_audio", Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            muted = MochiAudio.muted(context)
            volume = MochiAudio.volume(context)
        }
        owner.lifecycle.addObserver(observer)
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }
    val track = when (room) { "park" -> "park"; "bath" -> "bath"; else -> null }
    DisposableEffect(context, track, foreground, enabled, muted, volume) {
        var player: MediaPlayer? = null
        if (track != null && foreground && enabled && !muted && volume > 0f) {
            runCatching {
                val media = MediaPlayer()
                player = media
                media.setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                context.assets.openFd("mochi/v2-ambient/$track.ogg").use {
                    media.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
                media.isLooping = true
                media.setVolume(volume * .25f, volume * .25f)
                media.setOnPreparedListener { it.start() }
                media.setOnErrorListener { _, _, _ -> true }
                media.prepareAsync()
            }.onFailure { runCatching { player?.release() }; player = null }
        }
        onDispose {
            runCatching { player?.setOnPreparedListener(null); player?.release() }
        }
    }
}
