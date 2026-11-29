package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import java.util.concurrent.Executors
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/** Bundled Kenney CC0 samples. Optional sound, no downloads, no feedback queue. */
internal object KianiUiAudio {
    private val names = listOf("click4", "rollover2", "switch12")
    private val worker = Executors.newSingleThreadExecutor()
    private val started = AtomicBoolean(false)
    private val ids = ConcurrentHashMap<String, Int>()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()
    @Volatile private var pool: SoundPool? = null
    private var lastPlayed = 0L

    fun preload(context: Context) {
        if (!started.compareAndSet(false, true)) return
        val app = context.applicationContext
        worker.execute {
            runCatching {
                val p = SoundPool.Builder().setMaxStreams(2)
                    .setAudioAttributes(AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
                p.setOnLoadCompleteListener { _, id, status -> if (status == 0) loaded.add(id) }
                for (name in names) {
                    // Copy to cache so playback works regardless of APK compression.
                    val file = java.io.File(app.cacheDir, "kiani-ui-$name.wav")
                    app.assets.open("ui_audio/$name.wav").use { input ->
                        file.outputStream().use { input.copyTo(it) }
                    }
                    ids[name] = p.load(file.absolutePath, 1)
                }
                pool = p
            }.onFailure { started.set(false) }
        }
    }

    @Synchronized
    fun play(context: Context, event: String = "tap") {
        if (MochiAudio.muted(context) || MochiAudio.volume(context) <= 0f) return
        preload(context)
        val name = when (event) {
            "select" -> "rollover2"
            "confirm", "celebrate" -> "switch12"
            else -> "click4"
        }
        val id = ids[name] ?: return
        if (id !in loaded) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastPlayed < 90L) return
        lastPlayed = now
        val volume = (MochiAudio.volume(context) * .65f).coerceIn(0f, 1f)
        pool?.play(id, volume, volume, 1, 0, 1f)
    }
}
