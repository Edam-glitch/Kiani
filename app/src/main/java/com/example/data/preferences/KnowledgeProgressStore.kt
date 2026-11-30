package com.example.data.preferences

import android.content.Context
import android.util.AtomicFile
import com.example.data.ai.KnowledgePractice
import com.example.data.ai.KnowledgeProgress
import com.example.data.ai.TeachingComparison
import org.json.JSONObject
import java.io.File

/** Private device-only progress. Distinct guest and account namespaces; no backup or cloud sync. */
internal class KnowledgeProgressStore(context: Context, ownerId: String?) {
    private val scope = LocalProfileScope.fromOwnerId(ownerId)
    private val namespace = scope.knowledgeNamespace
    private val file = AtomicFile(File(context.noBackupFilesDir, "kiani-knowledge-$namespace.json"))

    fun load(): Result<KnowledgeProgress> = synchronized(lock) { runCatching { read() } }

    fun record(id: String, choice: Int, variant: Int = 0, assisted: Boolean = false, method: TeachingComparison.Method? = null): Result<KnowledgeProgress> = synchronized(lock) {
        runCatching {
            val exercise = requireNotNull(KnowledgeProgress.available(id).getOrNull(variant))
            require(choice in exercise.options.indices)
            val next = read().record(id, choice, variant, assisted = assisted, method = method)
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
        return decode(bytes)
    }

    private fun decode(bytes: ByteArray): KnowledgeProgress {
        require(bytes.size in 1..MAX_BYTES)
        val json = JSONObject(bytes.toString(Charsets.UTF_8))
        val version = json.getInt("version")
        require(version in 1..3)
        val values = json.getJSONObject("concepts")
        require(values.length() <= KnowledgePractice.exercises.size)
        val concepts = values.keys().asSequence().associateWith { id ->
            requireNotNull(KnowledgePractice.exercise(id))
            val e = values.getJSONObject(id)
            val successes = if (version >= 2) e.getJSONArray("successfulVariants") else org.json.JSONArray()
            require(successes.length() <= 3)
            val variants = (0 until successes.length()).map { successes.getInt(it) }.toSet()
            require(variants.size == successes.length() && variants.all { it in KnowledgeProgress.available(id).indices })
            val last = if (version >= 2) e.getInt("lastVariant") else -1
            require(last == -1 || last in KnowledgeProgress.available(id).indices)
            val trials = if (version >= 3) readTrials(id, e.getJSONObject("teachingTrials")) else emptyMap()
            KnowledgeProgress.Evidence(e.getInt("attempts"), e.getInt("correct"), e.getBoolean("lastCorrect"),
                if (version >= 2) e.getInt("stage") else 0,
                if (version >= 2) e.getLong("dueDay") else 0L, last, variants, trials)
        }
        return KnowledgeProgress(concepts)
    }

    private fun encode(progress: KnowledgeProgress): ByteArray {
        val values = JSONObject()
        progress.concepts.forEach { (id, e) ->
            requireNotNull(KnowledgePractice.exercise(id))
            values.put(id, JSONObject().put("attempts", e.attempts).put("correct", e.correct).put("lastCorrect", e.lastCorrect)
                .put("stage", e.stage).put("dueDay", e.dueDay).put("lastVariant", e.lastVariant)
                .put("successfulVariants", org.json.JSONArray(e.successfulVariants.sorted()))
                .put("teachingTrials", writeTrials(e.teachingTrials)))
        }
        val bytes = JSONObject().put("version", 3).put("concepts", values).toString().toByteArray(Charsets.UTF_8)
        require(bytes.size in 1..MAX_BYTES)
        return bytes
    }

    private fun write(progress: KnowledgeProgress) {
        val bytes = encode(progress)
        val stream = file.startWrite()
        try {
            stream.write(bytes)
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }

    fun accountRestoreToken(): Result<String> = synchronized(lock) { runCatching {
        require(scope is LocalProfileScope.Google)
        LocalAccountSnapshot.fingerprint(encode(read()))
    } }

    fun accountSnapshotForToken(expected: String): Result<LocalAccountSnapshot> = synchronized(lock) { runCatching {
        require(scope is LocalProfileScope.Google)
        val bytes = encode(read())
        require(LocalAccountSnapshot.fingerprint(bytes) == expected) { "Las prácticas cambiaron. Vuelve a revisar." }
        LocalAccountSnapshot.create(namespace, bytes.toString(Charsets.UTF_8), MAX_BYTES)
    } }

    /** Only local practice evidence is restored; no grade or authoritative ledger writes. */
    fun restoreAccountSnapshot(snapshot: LocalAccountSnapshot, expected: String): Result<KnowledgeProgress> =
        synchronized(lock) { runCatching {
            require(scope is LocalProfileScope.Google)
            val restored = decode(snapshot.verifiedBytes(namespace, MAX_BYTES))
            require(accountRestoreToken().getOrThrow() == expected) { "Las prácticas cambiaron. Vuelve a revisar." }
            write(restored)
            restored
        } }

    private fun readTrials(id: String, json: JSONObject): Map<TeachingComparison.Method, TeachingComparison.Trial> {
        require(json.length() <= TeachingComparison.Method.entries.size)
        return json.keys().asSequence().associate { key ->
            val method = TeachingComparison.Method.valueOf(key)
            val t = json.getJSONObject(key)
            val variant = t.getInt("variant")
            require(variant in KnowledgeProgress.available(id).indices)
            method to TeachingComparison.Trial(method, t.getLong("day"), variant, t.getBoolean("immediate"),
                if (t.isNull("delayed")) null else t.getBoolean("delayed"))
        }
    }

    private fun writeTrials(trials: Map<TeachingComparison.Method, TeachingComparison.Trial>) =
        JSONObject().apply {
            trials.forEach { (method, t) ->
                put(method.name, JSONObject().put("day", t.day).put("variant", t.variant)
                    .put("immediate", t.immediateCorrect).put("delayed", t.delayedCorrect ?: JSONObject.NULL))
            }
        }

    private companion object {
        const val MAX_BYTES = 65536
        val lock = Any()
    }
}
