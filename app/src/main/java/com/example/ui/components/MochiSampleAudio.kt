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
    private val activeStreams = java.util.ArrayDeque<Int>()

    @Synchronized fun stopAll() {
        while (activeStreams.isNotEmpty()) pool?.stop(activeStreams.removeFirst())
    }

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
                // Original CC0 effects staged directly from the reviewed packs.
                val v2Dir = File(app.cacheDir, "mochi-cc0-audio-v2").apply { mkdirs() }
                for (entry in app.assets.list("mochi/v2-audio").orEmpty()) {
                    if (!Regex("[a-z_]+\\.ogg").matches(entry)) continue
                    runCatching {
                        val bytes = app.assets.open("mochi/v2-audio/$entry").use { it.readBytes() }
                        require(bytes.size in 4..350000 && hasOggHeader(bytes.inputStream()))
                        val file = File(v2Dir, entry)
                        val atomic = AtomicFile(file)
                        val output = atomic.startWrite()
                        try {
                            output.write(bytes)
                            atomic.finishWrite(output)
                        } catch (e: Exception) {
                            atomic.failWrite(output)
                            throw e
                        }
                        val id = soundPool.load(file.absolutePath, 1)
                        if (id > 0) samples["v2_" + entry.removeSuffix(".ogg")] = id
                    }
                }
                if (samples.isNotEmpty()) {
                    pool = soundPool
                    pendingPool = null // ownership transferred to the process-wide pool
                }
            } catch (_: Exception) {
                // Missing effects stay silent instead of synthesizing substitute sounds.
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

    @Synchronized fun play(context: Context, event: String, volume: Float): Boolean {
        val candidates = when(event) {
            "room", "menu" -> listOf("v2_room", "select_001")
            "tap", "drag_start" -> listOf("v2_tap", "click_001")
            "correct", "reward", "purchase", "gift", "surprise" -> listOf("v2_reward", "confirmation_001")
            "pet", "play", "swing", "hug" -> listOf("v2_pet")
            "bath", "scrub" -> listOf("v2_scrub")
            "study" -> listOf("v2_study")
            "gym" -> listOf("v2_step_wood")
            "sleep" -> listOf("v2_step_carpet")
            "eat" -> listOf("v2_eat")
            else -> emptyList()
        }
        preload(context)
        val id = candidates.mapNotNull { samples[it] }.firstOrNull { it in loaded } ?: return false
        return runCatching {
            val stream = pool?.play(id, volume, volume, 1, 0, 1f) ?: 0
            if (stream != 0) {
                activeStreams.addLast(stream)
                while (activeStreams.size > 6) pool?.stop(activeStreams.removeFirst())
            }
            stream != 0
        }.getOrDefault(false)
    }
}
