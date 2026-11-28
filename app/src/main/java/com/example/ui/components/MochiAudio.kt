package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.*
import kotlin.random.Random
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

object MochiAudio {
    // Keep at most two waiting effects; stale taps should not play seconds later.
    private val executor = ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS,
        ArrayBlockingQueue<Runnable>(2), ThreadPoolExecutor.DiscardOldestPolicy())
    private fun prefs(context: Context) = context.getSharedPreferences("mochi_audio", Context.MODE_PRIVATE)
    fun volume(context: Context) = prefs(context).getFloat("volume", .55f)
    fun muted(context: Context) = prefs(context).getBoolean("muted", true)
    fun setVolume(context: Context, value: Float) { prefs(context).edit().putFloat("volume",value.coerceIn(0f,1f)).apply() }
    fun setMuted(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean("muted", value).apply()
        if (value) executor.queue.clear() else preload(context)
    }
    fun preload(context: Context) {
        if (!muted(context) && volume(context) > 0f) MochiSampleAudio.preload(context)
    }
    fun play(context: Context, event: String) {
        val app = context.applicationContext
        val requestedVolume = volume(app)
        if (muted(app) || requestedVolume <= 0f) return
        if (MochiSampleAudio.play(app, event, requestedVolume)) return
        executor.execute {
            val gain = volume(app)
            if (muted(app) || gain <= 0f) return@execute
            val notes = when(event) {
                "pet" -> listOf(650f,920f,710f)
                "gift" -> listOf(540f,850f,1100f)
                "eat" -> listOf(290f,240f,310f)
                "bath" -> listOf(800f,1100f,680f,940f)
                "gym" -> listOf(330f,520f,660f)
                "swing" -> listOf(520f,720f,920f,720f)
                "sleep" -> listOf(450f,320f,210f)
                "play" -> listOf(700f,960f,780f,1050f)
                "surprise" -> listOf(420f,980f)
                "grumpy" -> listOf(310f,230f)
                else -> listOf(580f,760f)
            }
            val rate = 22050
            val length = if(event == "sleep") 2400 else 1500
            val pcm = ShortArray(notes.size*(length+350))
            val variation = Random.nextDouble(.93,1.07)
            notes.forEachIndexed { index, note ->
                var phase = 0.0
                for(i in 0 until length) {
                    val t = i.toDouble()/length
                    val envelope = sin(PI*t).pow(1.4)
                    phase += 2*PI*note*variation*(.82+.30*sin(PI*t))/rate
                    val sample = sin(phase)+.18*sin(phase*2)+.07*sin(phase*3)
                    pcm[index*(length+350)+i]=(sample*envelope*gain*8500).toInt().toShort()
                }
            }
            var track: AudioTrack? = null
            try {
                track = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(pcm.size*2).setTransferMode(AudioTrack.MODE_STATIC).build()
                track.write(pcm,0,pcm.size)
                track.play()
                Thread.sleep(pcm.size*1000L/rate+40)
            } catch (_: Exception) {} finally { runCatching { track?.release() } }
        }
    }
}
