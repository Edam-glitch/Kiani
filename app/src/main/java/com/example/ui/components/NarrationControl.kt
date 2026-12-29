package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.ScrollState
import kotlin.math.roundToInt
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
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
    fun rank(voice: Voice): Int {
        if (voice.locale.language != "es" || voice.isNetworkConnectionRequired ||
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

private val narrationCoordinator = NarrationCoordinator()

internal interface NarrationPlayer {
    val preparing: Boolean
    val playing: Boolean
    val message: String?
    fun play(text: String, speed: Float)
    fun stop()
    fun close()
}

internal val LocalNarrationFactory =
    androidx.compose.runtime.staticCompositionLocalOf<(Context) -> NarrationPlayer> { ::NarrationSession }

private class NarrationSession(private val context: Context) : NarrationPlayer {
    private val stopSession: () -> Unit = ::stop
    private val main = Handler(Looper.getMainLooper())
    private val startup = NarrationStartup(
        schedule = { timer, delay -> main.postDelayed(timer, delay) },
        remove = { main.removeCallbacks(it) }
    )
    private var engine: TextToSpeech? = null
    private var ready = false
    private var closed = false
    private var request = 0L
    private var pending: Pair<String, Float>? = null
    private var finalId = ""
    override var preparing by mutableStateOf(false)
        private set
    override var playing by mutableStateOf(false)
        private set
    override var message by mutableStateOf<String?>(null)
        private set

    override fun play(text: String, speed: Float) {
        if (closed || text.isBlank()) return
        stop()
        narrationCoordinator.acquire(stopSession)
        message = null
        pending = text to speed
        if (ready) startPending()
        else {
            preparing = true
            val accept = startup.begin(::unavailable, ::initialized)
            try {
                engine = TextToSpeech(context) { status -> main.post {
                    accept(status)
                } }
            } catch (_: RuntimeException) {
                unavailable()
            }
        }
    }

    private fun initialized(status: Int) {
        try {
            configure(status)
        } catch (_: RuntimeException) {
            unavailable()
        }
    }

    private fun configure(status: Int) {
        val tts = engine
        if (status != TextToSpeech.SUCCESS || tts == null) {
            unavailable(); return
        }
        val activated = selectLocalVoice(tts.voices.orEmpty(), NarrationPolicy::rank) {
            tts.setVoice(it) == TextToSpeech.SUCCESS
        }
        if (!activated) {
            unavailable(); return
        }
        tts.setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) { main.post {
                if (!closed && playing && utteranceId == finalId) {
                    playing = false
                    finalId = ""
                    narrationCoordinator.release(stopSession)
                }
            } }
            @Deprecated("Required by Android TTS")
            override fun onError(utteranceId: String?) { main.post {
                if (!closed && playing && utteranceId?.startsWith("kiani-$request-") == true) {
                    playbackFailed()
                }
            } }
        })
        ready = true
        preparing = false
        startPending()
    }

    private fun startPending() {
        try {
            enqueue()
        } catch (_: RuntimeException) {
            playbackFailed()
        }
    }

    private fun playbackFailed() {
        stop()
        releaseEngine()
        message = "No se pudo reproducir la narración. Puedes leer el texto o volver a intentarlo."
    }

    private fun enqueue() {
        val (text, speed) = pending ?: return
        pending = null
        val tts = engine ?: return unavailable()
        val chunks = NarrationPolicy.chunks(text, minOf(3000, TextToSpeech.getMaxSpeechInputLength()))
        if (chunks.isEmpty()) return stop()
        tts.setSpeechRate(speed)
        tts.setPitch(1f)
        val id = ++request
        finalId = "kiani-$id-${chunks.lastIndex}"
        playing = true
        for ((index, chunk) in chunks.withIndex()) {
            val status = tts.speak(chunk, if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                Bundle(), "kiani-$id-$index")
            if (status != TextToSpeech.SUCCESS) {
                playbackFailed(); break
            }
        }
    }

    private fun releaseEngine() {
        val previous = engine
        engine = null
        ready = false
        runCatching { previous?.shutdown() }
    }

    private fun unavailable() {
        narrationCoordinator.release(stopSession)
        startup.cancel()
        releaseEngine()
        preparing = false
        pending = null
        message = "No se pudo activar una voz local en español. Puedes revisar los ajustes de voz de Android o leer el texto aquí."
    }

    override fun stop() {
        narrationCoordinator.release(stopSession)
        startup.cancel()
        request++
        pending = null
        finalId = ""
        if (preparing || (playing && runCatching { engine?.stop() }.getOrNull() != TextToSpeech.SUCCESS)) {
            releaseEngine()
        }
        playing = false
        preparing = false
    }

    override fun close() {
        closed = true
        stop()
        releaseEngine()
    }
}

internal class NarrationGroup {
    private var current: NarrationPlayer? = null

    fun select(player: NarrationPlayer) {
        if (current !== player) stop()
        current = player
    }

    fun stop() {
        current?.stop()
        current = null
    }

    fun release(player: NarrationPlayer) {
        if (current === player) current = null
    }
}

/** On-demand local speech. Never sends hidden answer keys, and never autoplays. */
@Composable
internal fun NarrationControl(
    text: String,
    modifier: Modifier = Modifier,
    label: String = "Escuchar",
    speedState: MutableState<Float>? = null,
    transcriptLabel: String = "Leer la narración",
    tagPrefix: String = "narration",
    alwaysOfferTranscript: Boolean = false,
    group: NarrationGroup? = null
) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val factory = LocalNarrationFactory.current
    val session = remember(context, lifecycle, text, factory, group) { factory(context) }
    val speed: MutableState<Float> = speedState ?: rememberSaveable { mutableStateOf(.95f) }
    DisposableEffect(session, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                group?.release(session)
                session.stop()
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            group?.release(session)
            session.close()
        }
    }
    if (text.isBlank()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = {
                    if (session.playing || session.preparing) {
                        group?.release(session)
                        session.stop()
                    } else if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        group?.select(session)
                        session.play(text, speed.value)
                    }
                },
                modifier = Modifier.testTag("${tagPrefix}_control")
            ) {
                if (session.preparing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(if (session.playing) Icons.Rounded.Stop else Icons.Rounded.VolumeUp, contentDescription = null,
                    modifier = Modifier.size(20.dp))
                Text(if (session.playing || session.preparing) "  Detener" else "  $label")
            }
            FilterChip(modifier = Modifier.testTag("${tagPrefix}_speed"), selected = false, enabled = !session.playing && !session.preparing, onClick = {
                // Another control can still be narrating at the previous shared rate.
                group?.stop()
                speed.value = when(speed.value) { .8f -> .95f; .95f -> 1.15f; else -> .8f }
            }, label = { Text(when(speed.value) { .8f -> "0,8×"; .95f -> "Normal"; else -> "1,15×" }) })
        }
        val message = session.message
        if (alwaysOfferTranscript || message != null) {
            NarrationFallback(message, text, transcriptLabel, tagPrefix)
        }
    }
}

internal class TranscriptPosition(offset: Int = 0, var previousMax: Int = Int.MAX_VALUE) {
    val scroll = ScrollState(offset)
    var previousOffset = offset
}

@Composable
internal fun TranscriptBody(text: String, position: TranscriptPosition, tagPrefix: String) {
    val scroll = position.scroll
    LaunchedEffect(position) {
        // Measurement can clamp the old offset before we observe a narrower scroll range.
        snapshotFlow { scroll.maxValue to scroll.value }.collect { (limit, offset) ->
            if (limit == Int.MAX_VALUE) return@collect
            val old = position.previousMax
            position.previousMax = limit
            if (old in 1 until Int.MAX_VALUE && old != limit) {
                val progress = position.previousOffset.toDouble() / old
                scroll.scrollTo((progress * limit).roundToInt())
            }
            position.previousOffset = scroll.value
        }
    }
    Text(text, modifier = Modifier.verticalScroll(scroll).testTag("${tagPrefix}_script"))
}

@Composable
internal fun NarrationFallback(message: String?, text: String, label: String = "Leer la narración",
                               tagPrefix: String = "narration") {
    // Save only an identifier for open dialogs, never a copy of the narration.
    fun scriptId(): ByteArray = java.security.MessageDigest.getInstance("SHA-256")
        .digest("${tagPrefix.length}:$tagPrefix$text".toByteArray(Charsets.UTF_8))
    // Keep the offset outside the dialog's separate composition.
    var reading by rememberSaveable(text, tagPrefix,
        saver = listSaver<MutableState<TranscriptPosition?>, Any>(
            save = { state ->
                state.value?.let { listOf(scriptId(), it.scroll.value, it.scroll.maxValue) } ?: emptyList()
            },
            restore = { saved ->
                val offset = saved.getOrNull(1) as? Int
                if (offset != null && offset >= 0 && scriptId().contentEquals(saved[0] as? ByteArray)) {
                    mutableStateOf<TranscriptPosition?>(TranscriptPosition(offset, saved.getOrNull(2) as? Int ?: Int.MAX_VALUE))
                } else null
            }
        )
    ) { mutableStateOf<TranscriptPosition?>(null) }
    if (message != null) Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    TextButton(onClick = { reading = TranscriptPosition() }, modifier = Modifier.testTag("${tagPrefix}_read")) {
        Text(label)
    }
    reading?.let { position ->
        AlertDialog(
            onDismissRequest = { reading = null },
            title = { Text("Texto de la narración") },
            text = { TranscriptBody(text, position, tagPrefix) },
            confirmButton = { TextButton(onClick = { reading = null }) { Text("Cerrar") } }
        )
    }
}
