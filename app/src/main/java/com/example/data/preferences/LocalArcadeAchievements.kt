package com.example.data.preferences

import android.content.Context
import android.util.AtomicFile
import java.io.File

/** Finite local arcade milestones. No Koins, grades or time-spent rewards. */
internal class LocalArcadeAchievements(context: Context, scope: LocalProfileScope) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "kiani-arcade-achievements-v1/" + scope.knowledgeNamespace + ".txt"))

    fun load(): Result<Set<String>> = synchronized(lock) { read() }

    private fun read(): Result<Set<String>> = runCatching {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) return@runCatching emptySet()
        val bytes = file.openRead().use { input ->
            val data = ByteArray(128)
            var size = 0
            while (size < data.size) {
                val n = input.read(data, size, data.size - size)
                if (n <= 0) break
                size += n
            }
            require(size < data.size)
            data.copyOf(size)
        }
        val raw = bytes.toString(Charsets.UTF_8)
        val ids = if (raw.isEmpty()) emptyList() else raw.split(",")
        require(ids.size == ids.distinct().size && ids.all { it in GOALS })
        ids.toSet()
    }

    fun record(id: String): Result<Set<String>> = synchronized(lock) {
        read().mapCatching { current ->
            require(id in GOALS)
            if (id in current) return@mapCatching current
            val next = current + id
            val directory = requireNotNull(file.baseFile.parentFile)
            require(directory.isDirectory || directory.mkdirs())
            val output = file.startWrite()
            try {
                output.write(next.sorted().joinToString(",").toByteArray(Charsets.UTF_8))
                file.finishWrite(output)
            } catch (e: Exception) {
                file.failWrite(output)
                throw e
            }
            next
        }
    }

    fun reset(): Result<Unit> = synchronized(lock) { runCatching {
        file.delete()
        require(!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists())
    } }

    companion object {
        val GOALS = setOf("memory", "pattern", "logic", "color_sort", "expedition")
        private val lock = Any()
    }
}
