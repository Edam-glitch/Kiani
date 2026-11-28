package com.example.data.preferences

import android.content.Context
import android.util.AtomicFile
import org.json.JSONObject
import org.json.JSONArray
import java.io.File

/** Device-only, deliberately excluded from Android Auto Backup. No Firebase UID or account ledger. */
internal data class GuestProgress(
    val active: Boolean = false,
    val completed: Set<String> = emptySet(),
    val happiness: Int = 85,
    val food: Int = 80
) {
    fun complete(id: String): GuestProgress =
        if (id !in ALLOWED_LESSONS || id in completed) this
        else copy(completed = completed + id, happiness = (happiness + 5).coerceAtMost(100))
    fun feed() = copy(food = (food + 10).coerceAtMost(100))
    fun play() = copy(happiness = (happiness + 5).coerceAtMost(100))
    companion object {
        val ALLOWED_LESSONS = setOf("fractions", "main-idea", "ecosystem", "budget", "percent", "business", "water", "recipe", "sources")
    }
}

internal class GuestProgressStore(context: Context) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "kiani-guest-v1.json"))

    fun load(): Result<GuestProgress> = runCatching {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) return@runCatching GuestProgress()
        val bytes = file.openRead().use { input ->
            val buffer = ByteArray(4097)
            var size = 0
            while (size < buffer.size) {
                val read = input.read(buffer, size, buffer.size - size)
                if (read <= 0) break
                size += read
            }
            buffer.copyOf(size)
        }
        require(bytes.size <= 4096)
        val json = JSONObject(bytes.toString(Charsets.UTF_8))
        require(json.getInt("version") == 1)
        val completed = json.getJSONArray("completed")
        require(completed.length() <= GuestProgress.ALLOWED_LESSONS.size)
        val ids = (0 until completed.length()).map { completed.getString(it) }.toSet()
        require(ids.all { it in GuestProgress.ALLOWED_LESSONS })
        GuestProgress(json.getBoolean("active"), ids,
            json.getInt("happiness").also { require(it in 0..100) },
            json.getInt("food").also { require(it in 0..100) })
    }

    fun save(progress: GuestProgress): Result<Unit> = runCatching {
        require(progress.completed.all { it in GuestProgress.ALLOWED_LESSONS })
        require(progress.happiness in 0..100 && progress.food in 0..100)
        val bytes = JSONObject().put("version", 1).put("active", progress.active)
            .put("completed", JSONArray(progress.completed.sorted()))
            .put("happiness", progress.happiness).put("food", progress.food)
            .toString().toByteArray(Charsets.UTF_8)
        val stream = file.startWrite()
        try {
            stream.write(bytes)
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }

    fun reset(): Result<Unit> = save(GuestProgress())
}
