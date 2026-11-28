package com.example.data.preferences

import android.content.Context
import android.util.AtomicFile
import com.example.data.ai.KnowledgePractice
import com.example.data.ai.KnowledgeProgress
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/** Private device-only progress. Distinct guest and account namespaces; no backup or cloud sync. */
internal class KnowledgeProgressStore(context: Context, ownerId: String?) {
    private val namespace = ownerId?.let {
        require(it.isNotBlank())
        MessageDigest.getInstance("SHA-256").digest(it.toByteArray(Charsets.UTF_8))
            .joinToString("") { b -> "%02x".format(b.toInt() and 255) }
    } ?: "guest"
    private val file = AtomicFile(File(context.noBackupFilesDir, "kiani-knowledge-$namespace.json"))

    fun load(): Result<KnowledgeProgress> = synchronized(lock) { runCatching { read() } }

    fun record(id: String, choice: Int): Result<KnowledgeProgress> = synchronized(lock) {
        runCatching {
            val exercise = requireNotNull(KnowledgePractice.exercise(id))
            require(choice in exercise.options.indices)
            val next = read().record(id, choice)
            write(next)
            next
        }
    }

    fun reset(): Result<KnowledgeProgress> = synchronized(lock) {
        runCatching { KnowledgeProgress().also { write(it) } }
    }

    private fun read(): KnowledgeProgress {
        val base = file.baseFile
        if (!base.exists() && !File(base.path + ".bak").exists()) return KnowledgeProgress()
        val bytes = file.openRead().use { input ->
            val buffer = ByteArray(MAX_BYTES + 1)
            var count = 0
            while (count < buffer.size) {
                val n = input.read(buffer, count, buffer.size - count)
                if (n <= 0) break
                count += n
            }
            buffer.copyOf(count)
        }
        require(bytes.size <= MAX_BYTES)
        val json = JSONObject(bytes.toString(Charsets.UTF_8))
        require(json.getInt("version") == 1)
        val values = json.getJSONObject("concepts")
        require(values.length() <= KnowledgePractice.exercises.size)
        val concepts = values.keys().asSequence().associateWith { id ->
            requireNotNull(KnowledgePractice.exercise(id))
            val e = values.getJSONObject(id)
            KnowledgeProgress.Evidence(e.getInt("attempts"), e.getInt("correct"), e.getBoolean("lastCorrect"))
        }
        return KnowledgeProgress(concepts)
    }

    private fun write(progress: KnowledgeProgress) {
        val values = JSONObject()
        progress.concepts.forEach { (id, e) ->
            requireNotNull(KnowledgePractice.exercise(id))
            values.put(id, JSONObject().put("attempts", e.attempts).put("correct", e.correct).put("lastCorrect", e.lastCorrect))
        }
        val bytes = JSONObject().put("version", 1).put("concepts", values).toString().toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_BYTES)
        val stream = file.startWrite()
        try {
            stream.write(bytes)
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }

    private companion object {
        const val MAX_BYTES = 65536
        val lock = Any()
    }
}
