package com.example.data.preferences

import android.content.Context
import android.util.AtomicFile
import java.io.File
import org.json.JSONObject

/** Bounded, private checkpoints shared by both session types; never part of a grade or Koins ledger. */
internal class LocalArcadeCheckpoints(context: Context, scope: LocalProfileScope) {
    private val directory = File(context.noBackupFilesDir, "kiani-arcade-checkpoints-v1/" + scope.knowledgeNamespace)
    private fun file(id: String): AtomicFile {
        require(id in LocalArcadeAchievements.GOALS)
        return AtomicFile(File(directory, "$id.json"))
    }

    fun load(id: String): Result<JSONObject?> = synchronized(lock) { runCatching {
        val slot = file(id)
        if (!slot.baseFile.exists() && !File(slot.baseFile.path + ".bak").exists()) return@runCatching null
        val data = slot.openRead().use { input ->
            val buffer = ByteArray(MAX_BYTES + 1)
            var used = 0
            while (used < buffer.size) {
                val n = input.read(buffer, used, buffer.size - used)
                if (n <= 0) break
                used += n
            }
            require(used in 1..MAX_BYTES)
            buffer.copyOf(used)
        }
        val envelope = JSONObject(data.toString(Charsets.UTF_8))
        require(envelope.getInt("version") == 1 && envelope.getString("game") == id)
        envelope.getJSONObject("state")
    } }

    fun save(id: String, state: JSONObject): Result<Unit> = synchronized(lock) { runCatching {
        val slot = file(id)
        val data = JSONObject().put("version", 1).put("game", id).put("state", state)
            .toString().toByteArray(Charsets.UTF_8)
        require(data.size in 1..MAX_BYTES)
        require(directory.isDirectory || directory.mkdirs())
        val output = slot.startWrite()
        try {
            output.write(data)
            slot.finishWrite(output)
        } catch (e: Exception) {
            slot.failWrite(output)
            throw e
        }
    } }

    fun reset(): Result<Unit> = synchronized(lock) { runCatching {
        require(!directory.exists() || directory.deleteRecursively())
    } }

    companion object { private const val MAX_BYTES = 8192; private val lock = Any() }
}
