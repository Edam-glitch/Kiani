package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Base64
import android.util.AtomicFile
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Small, vendored CC0 sound set. Decoding and loading happen away from the UI.
 * Playback never downloads anything and never waits for samples to finish loading.
 * Audio assets are Base64 only because the repository text connector preserves
 * text files; their decoded bytes are the original Ogg Vorbis recordings.
 */
internal object MochiSampleAudio {
    // Exact decoded lengths of the three vendored v1 assets.
    private val sampleSizes = mapOf("click_001" to 4876L, "confirmation_001" to 8968L, "select_001" to 5468L)

    internal fun hasOggHeader(input: java.io.InputStream): Boolean =
        input.read() == 0x4f && input.read() == 0x67 &&
            input.read() == 0x67 && input.read() == 0x53

    private val worker = Executors.newSingleThreadExecutor()
    private val started = AtomicBoolean(false)
    private val samples = ConcurrentHashMap<String, Int>()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()
    @Volatile private var pool: SoundPool? = null

    fun preload(context: Context) {
        if (!started.compareAndSet(false, true)) return
        val app = context.applicationContext
        worker.execute {
            var pendingPool: SoundPool? = null
            try {
                val soundPool = SoundPool.Builder().setMaxStreams(3)
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
                pendingPool = soundPool
                soundPool.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) loaded.add(sampleId)
                }
                val dir = File(app.cacheDir, "mochi-cc0-audio-v1").apply { mkdirs() }
                for ((name, expectedSize) in sampleSizes) {
                    // Cache only these bundled samples; never touch student files.
                    runCatching {
                        val file = File(dir, "$name.ogg")
                        val atomic = AtomicFile(file)
                        // openRead restores an interrupted prior AtomicFile transaction.
                        val valid = runCatching {
                            atomic.openRead().use { input ->
                                file.length() == expectedSize && hasOggHeader(input)
                            }
                        }.getOrDefault(false)
                        if (!valid) {
                            val bytes = app.assets.open("mochi/audio/$name.ogg.b64").bufferedReader().use {
                                Base64.decode(it.readText(), Base64.DEFAULT)
                            }
                            require(bytes.size.toLong() == expectedSize)
                            require(hasOggHeader(bytes.inputStream()))
                            val output = atomic.startWrite()
                            try {
                                output.write(bytes)
                                atomic.finishWrite(output)
                            } catch (e: Exception) {
                                atomic.failWrite(output)
                                throw e
                            }
                        }
                        val id = soundPool.load(file.absolutePath, 1)
                        if (id > 0) samples[name] = id
                    }
                }
                if (samples.isNotEmpty()) {
                    pool = soundPool
                    pendingPool = null // ownership transferred to the process-wide pool
                }
            } catch (_: Exception) {
                // The synthetic audio path remains available on devices unable to load samples.
            } finally {
                pendingPool?.let { abandoned ->
                    runCatching { abandoned.setOnLoadCompleteListener(null) }
                    runCatching { abandoned.release() }
                    samples.clear()
                    loaded.clear()
                }
            }
        }
    }

    fun play(context: Context, event: String, volume: Float): Boolean {
        val name = when(event) {
            "room", "menu" -> "select_001"
            "tap", "drag_start" -> "click_001"
            "correct", "reward", "purchase" -> "confirmation_001"
            else -> return false
        }
        preload(context)
        val id = samples[name] ?: return false
        if (id !in loaded) return false
        return runCatching {
            (pool?.play(id, volume, volume, 1, 0, 1f) ?: 0) != 0
        }.getOrDefault(false)
    }
}
