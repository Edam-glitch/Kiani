package com.example.ui.components.manga

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.example.domain.manga.PanelRect
import com.example.domain.manga.StudioChapter
import com.example.domain.manga.StudioChapterJson
import com.example.domain.manga.StudioGeometry
import com.example.domain.manga.StudioMode
import com.example.domain.manga.StudioProgress
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.min
import kotlin.math.roundToInt

internal object StudioLibrary {
    val ids = listOf("peticion", "ecuaciones", "agua", "idea", "english")
    fun forLesson(id: String) = when (id) {
        "linear-equations" -> "ecuaciones"
        "matter-changes" -> "agua"
        "main-idea" -> "idea"
        "english-introductions" -> "english"
        else -> null
    }

    data class Edition(val chapter: StudioChapter, val ink: String, val fingerprint: String)

    fun open(context: Context, id: String): Edition {
        require(id in ids)
        val text = read(context, id, "chapter.json")
        val ink = read(context, id, "story.ink.json")
        val chapter = StudioChapterJson.parse(text)
        require(chapter.id == id)
        return Edition(chapter, ink, digest(text + "\u0000" + ink))
    }

    private fun read(context: Context, id: String, name: String): String =
        context.assets.open("manga/$id/$name").bufferedReader().use { it.readText() }.trimStart('\uFEFF')
}

private fun digest(value: String): String = MessageDigest.getInstance("SHA-256")
    .digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

internal class StudioSave(context: Context, profile: String?) {
    private val preferences = profile?.let {
        context.getSharedPreferences("manga_studio_" + digest(it).take(32), Context.MODE_PRIVATE)
    }

    fun load(edition: StudioLibrary.Edition): StudioProgress? = runCatching {
        val raw = preferences?.getString(edition.chapter.id, null) ?: return null
        if (raw.length > 16_000) return null
        val obj = JSONObject(raw)
        if (obj.getString("edition") != edition.fingerprint) return null
        val route = obj.getJSONArray("route")
        val answers = obj.getJSONObject("answers")
        StudioProgress(
            (0 until route.length()).map { route.getString(it) }, obj.getInt("cursor"),
            answers.keys().asSequence().associateWith { answers.getString(it) },
            obj.getInt("assessment"), StudioMode.valueOf(obj.getString("mode")), obj.getBoolean("paper"),
            obj.getDouble("font").toFloat().takeIf { it in .85f..1.5f } ?: 1f,
            obj.getBoolean("rtl"), obj.getBoolean("reducedMotion"), obj.getBoolean("economyArt"),
        )
    }.getOrNull()

    fun store(edition: StudioLibrary.Edition, progress: StudioProgress) {
        val encoded = JSONObject()
            .put("edition", edition.fingerprint).put("route", JSONArray(progress.route))
            .put("cursor", progress.cursor).put("answers", JSONObject(progress.answers))
            .put("assessment", progress.assessmentIndex).put("mode", progress.mode.name)
            .put("paper", progress.paper).put("font", progress.fontScale.toDouble())
            .put("rtl", progress.rtl).put("reducedMotion", progress.reducedMotion)
            .put("economyArt", progress.economyArt)
        preferences?.edit()?.putString(edition.chapter.id, encoded.toString())?.apply()
    }
}

internal class StudioArt(private val context: Context) {
    val lowMemory = context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true
    private val images = object : LruCache<String, Bitmap>(if (lowMemory) 5 * 1024 * 1024 else 16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    private val regions = LruCache<String, List<PanelRect>>(24)
    private val loadLock = Mutex()

    suspend fun page(chapter: String, number: Int, economy: Boolean): Bitmap? = withContext(Dispatchers.IO) {
        val file = "manga/$chapter/page-$number-" + (if (economy || lowMemory) "low" else "high") + ".webp"
        loadLock.withLock {
            images.get(file) ?: runCatching {
                context.assets.open(file).use { BitmapFactory.decodeStream(it) }
                    ?.also { images.put(file, it) }
            }.getOrNull()
        }
    }

    suspend fun panels(chapter: String, number: Int, bitmap: Bitmap): List<PanelRect> = withContext(Dispatchers.Default) {
        val key = "$chapter:$number"
        regions.get(key) ?: run {
            val ratio = min(1f, min(640f / bitmap.width, 2048f / bitmap.height))
            val w = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
            val h = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
            val sample = Bitmap.createScaledBitmap(bitmap, w, h, true)
            try {
                val pixels = IntArray(w * h)
                sample.getPixels(pixels, 0, w, 0, 0, w, h)
                StudioGeometry.detect(pixels, w, h).also { regions.put(key, it) }
            } finally {
                if (sample !== bitmap) sample.recycle()
            }
        }
    }

    fun clear() { images.evictAll(); regions.evictAll() }
}
