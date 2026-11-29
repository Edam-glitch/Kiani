package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale

internal object NarrationPolicy {
    fun rank(voice: Voice, language: String = "es"): Int {
        if (voice.locale.language != language || voice.isNetworkConnectionRequired ||
            voice.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) return -1
        val region = when (voice.locale.country) {
            "CO" -> 30
            "MX", "US", "AR", "CL", "PE", "419" -> 20
            else -> 0
        }
        return voice.quality * 100 + region
    }

    fun chunks(text: String, limit: Int): List<String> {
        require(limit >= 64)
        val result = mutableListOf<String>()
        var remaining = text.trim()
        while (remaining.length > limit) {
            var cut = remaining.lastIndexOfAny(charArrayOf('.', '!', '?', '\n'), limit - 1) + 1
            if (cut < limit / 2) cut = remaining.lastIndexOf(' ', limit - 1)
            if (cut <= 0) cut = limit
            if (cut < remaining.length && Character.isHighSurrogate(remaining[cut-1])) cut--
            result.add(remaining.substring(0, cut).trim())
            remaining = remaining.substring(cut).trimStart()
        }
        if (remaining.isNotBlank()) result.add(remaining)
        return result.filter { it.isNotBlank() }
    }
}

private class NarrationSession(private val context: Context, private val language: String) {
    private val main = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var ready = false
    private var closed = false
    private var request = 0L
    private var pending: Pair<String, Float>? = null
    private var finalId = ""
    private var queuedChunks: List<String> = emptyList()
    private var currentChunk = 0
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val speechAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private var focusHeld = false
    private var focusGeneration = 0L
    private var focusRequest: AudioFocusRequest? = null
    private var focusListener: AudioManager.OnAudioFocusChangeListener? = null

    @Suppress("DEPRECATION")
    private fun acquireFocus(): Boolean {
        releaseFocus()
        val generation = ++focusGeneration
        val listener = AudioManager.OnAudioFocusChangeListener { change -> main.post {
            if (generation == focusGeneration && focusHeld && playing && change in listOf(AudioManager.AUDIOFOCUS_LOSS,
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)) {
                pause() // Require explicit resume after calls or competing audio.
            }
        } }
        focusListener = listener
        val result = if (Build.VERSION.SDK_INT >= 26) {
            val newRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(speechAttributes)
                .setWillPauseWhenDucked(true)
                .setOnAudioFocusChangeListener(listener, main).build()
            focusRequest = newRequest
            audioManager.requestAudioFocus(newRequest)
        } else audioManager.requestAudioFocus(listener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        focusHeld = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!focusHeld) { focusRequest = null; focusListener = null }
        return focusHeld
    }

    @Suppress("DEPRECATION")
    private fun releaseFocus() {
        focusGeneration++
        if (focusHeld) {
            focusHeld = false
            if (Build.VERSION.SDK_INT >= 26) focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            else focusListener?.let { audioManager.abandonAudioFocus(it) }
        }
        focusRequest = null
        focusListener = null
    }
    var paused by mutableStateOf(false)
        private set
    var preparing by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    fun play(text: String, speed: Float) {
        if (closed || text.isBlank()) return
        stop()
        message = null
        pending = text to speed
        if (ready) startPending()
        else {
            preparing = true
            val initializationId = request
            engine = TextToSpeech(context) { status -> main.post {
                if (!closed && preparing && initializationId == request) initialized(status)
            } }
        }
    }

    private fun initialized(status: Int) {
        val tts = engine
        if (status != TextToSpeech.SUCCESS || tts == null) {
            unavailable(); return
        }
        val voice = runCatching {
            tts.voices.orEmpty().filter { NarrationPolicy.rank(it, language) >= 0 }
                .maxByOrNull { NarrationPolicy.rank(it, language) }
        }.getOrNull()
        if (voice == null || tts.setVoice(voice) != TextToSpeech.SUCCESS) {
            unavailable(); return
        }
        tts.setAudioAttributes(speechAttributes)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { main.post {
                if (!closed && utteranceId?.startsWith("kiani-$request-") == true) currentChunk = utteranceId.substringAfterLast('-').toIntOrNull() ?: currentChunk
            } }
            override fun onDone(utteranceId: String?) { main.post {
                if (!closed && utteranceId == finalId) { playing = false; paused = false; queuedChunks = emptyList(); finalId = ""; releaseFocus() }
            } }
            @Deprecated("Required by Android TTS")
            override fun onError(utteranceId: String?) { main.post {
                if (!closed && utteranceId?.startsWith("kiani-$request-") == true) {
                    stop(); message = "No se pudo reproducir la narración."
                }
            } }
        })
        ready = true
        preparing = false
        startPending()
    }

    private fun startPending() {
        val (text, speed) = pending ?: return
        pending = null
        val tts = engine ?: return
        val chunks = NarrationPolicy.chunks(text, minOf(3000, TextToSpeech.getMaxSpeechInputLength()))
        if (chunks.isEmpty()) return
        if (!acquireFocus()) {
            message = "El audio no está disponible. Intenta escuchar de nuevo."
            return
        }
        queuedChunks = chunks
        currentChunk = 0
        tts.setSpeechRate(speed)
        tts.setPitch(1f)
        val id = ++request
        finalId = "kiani-$id-${chunks.lastIndex}"
        playing = true
        for ((index, chunk) in chunks.withIndex()) {
            val status = tts.speak(chunk, if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                Bundle(), "kiani-$id-$index")
            if (status != TextToSpeech.SUCCESS) {
                stop(); message = "No se pudo reproducir la narración."; break
            }
        }
    }

    fun pause() {
        if (!playing) return
        request++
        finalId = ""
        engine?.stop()
        releaseFocus()
        playing = false
        paused = true
    }

    fun resume(speed: Float) {
        if (!paused) return
        val remaining = queuedChunks.drop(currentChunk).joinToString(" ")
        paused = false
        play(remaining, speed)
    }

    private fun unavailable() {
        engine?.shutdown()
        engine = null
        ready = false
        preparing = false
        pending = null
        val locale = if (language == "en") "en inglés" else "en español"
        message = "No hay una voz $locale sin conexión instalada. Puedes descargar una en los ajustes de voz de Android."
    }

    fun stop() {
        request++
        releaseFocus()
        pending = null
        paused = false
        queuedChunks = emptyList()
        currentChunk = 0
        finalId = ""
        playing = false
        if (preparing) {
            engine?.shutdown()
            engine = null
            ready = false
        } else engine?.stop()
        preparing = false
    }

    fun close() {
        closed = true
        stop()
        engine?.shutdown()
        engine = null
        ready = false
    }
}

/** On-demand local speech. Never sends hidden answer keys, and never autoplays. */
@Composable
internal fun NarrationControl(text: String, modifier: Modifier = Modifier, label: String = "Escuchar", language: String = "es") {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val session = remember(context, language) { NarrationSession(context, language) }
    var speed by rememberSaveable { mutableStateOf(.95f) }
    DisposableEffect(session, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) session.stop()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); session.close() }
    }
    LaunchedEffect(text) { session.stop() }
    if (text.isBlank()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = { when { session.preparing -> session.stop(); session.playing -> session.pause(); session.paused -> session.resume(speed); else -> session.play(text, speed) } },
                modifier = Modifier.testTag("narration_control")
            ) {
                if (session.preparing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(if (session.playing) Icons.Rounded.Stop else Icons.Rounded.VolumeUp, contentDescription = null,
                    modifier = Modifier.size(20.dp))
                Text(when { session.preparing -> "  Cancelar"; session.playing -> "  Pausar"; session.paused -> "  Reanudar"; else -> "  $label" })
            }
            if (session.paused || session.playing) OutlinedButton(onClick = { session.stop() }) { Text("Detener") }
            FilterChip(selected = false, enabled = !session.playing && !session.preparing, onClick = {
                speed = when(speed) { .8f -> .95f; .95f -> 1.15f; else -> .8f }
            }, label = { Text(when(speed) { .8f -> "0,8×"; .95f -> "Normal"; else -> "1,15×" }) })
        }
        session.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
