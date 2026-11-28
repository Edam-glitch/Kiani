package com.example.data.preferences

import android.content.Context
import android.util.AtomicFile
import java.io.File
import org.json.JSONObject
import org.json.JSONArray

/** Finite local arcade milestones. No Koins, grades or time-spent rewards. */
internal class LocalArcadeAchievements(context: Context, private val scope: LocalProfileScope) {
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
            write(next)
            next
        }
    }

    private fun write(next: Set<String>) {
            require(GOALS.containsAll(next))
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
    }

    private fun encode(ids: Set<String>): String =
        JSONObject().put("version",1).put("goals",JSONArray(ids.sorted())).toString()

    fun accountRestoreToken(): Result<String> = synchronized(lock) { runCatching {
        require(scope is LocalProfileScope.Google)
        LocalAccountSnapshot.fingerprint(encode(read().getOrThrow()).toByteArray(Charsets.UTF_8))
    } }

    fun accountSnapshotForToken(expected: String): Result<LocalAccountSnapshot> =
        synchronized(lock) { runCatching {
            require(scope is LocalProfileScope.Google)
            val payload = encode(read().getOrThrow())
            require(LocalAccountSnapshot.fingerprint(payload.toByteArray(Charsets.UTF_8)) == expected)
            LocalAccountSnapshot.create(scope.knowledgeNamespace,payload,1024)
        } }

    fun restoreAccountSnapshot(snapshot: LocalAccountSnapshot,expected: String): Result<Unit> =
        synchronized(lock) { runCatching {
            require(scope is LocalProfileScope.Google)
            val json = JSONObject(snapshot.verifiedBytes(scope.knowledgeNamespace,1024).toString(Charsets.UTF_8))
            require(json.getInt("version") == 1)
            val a = json.getJSONArray("goals")
            require(a.length() <= GOALS.size)
            val ids = (0 until a.length()).map { a.getString(it) }.toSet()
            require(ids.size == a.length() && GOALS.containsAll(ids))
            require(accountRestoreToken().getOrThrow() == expected)
            write(ids)
        } }

    fun reset(): Result<Unit> = synchronized(lock) { runCatching {
        file.delete()
        require(!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists())
    } }

    companion object {
        val GOALS = setOf("memory", "pattern", "logic", "color_sort", "expedition")
        private val lock = Any()
    }
}
