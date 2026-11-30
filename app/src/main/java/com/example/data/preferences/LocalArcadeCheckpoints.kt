package com.example.data.preferences

import android.content.Context
import android.util.AtomicFile
import java.io.File
import org.json.JSONObject
import com.example.ui.components.ColorSortRules
import com.example.ui.components.MochiArcade
import com.example.ui.components.MochiExpeditionRules

/** Bounded, private checkpoints shared by both session types; never part of a grade or Koins ledger. */
internal class LocalArcadeCheckpoints(context: Context, private val scope: LocalProfileScope) {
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
        decode(id,data)
    } }

    private fun decode(id: String, data: ByteArray): JSONObject {
        require(data.size in 1..MAX_BYTES)
        val envelope = JSONObject(data.toString(Charsets.UTF_8))
        require(envelope.getInt("version") == 1 && envelope.getString("game") == id)
        return envelope.getJSONObject("state").also { validate(id,it) }
    }

    fun save(id: String, state: JSONObject): Result<Unit> = synchronized(lock) { runCatching {
        val slot = file(id)
        val data = encode(id,state)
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

    private fun encode(id: String, state: JSONObject): ByteArray {
        validate(id,state)
        return JSONObject().put("version",1).put("game",id).put("state",state)
            .toString().toByteArray(Charsets.UTF_8).also { require(it.size in 1..MAX_BYTES) }
    }

    private fun validate(id: String, state: JSONObject) {
        when (id) {
            "memory" -> {
                val array = state.getJSONArray("deck")
                require(array.length() == 12)
                val deck = (0..11).map { array.getInt(it) }
                require(deck.sorted() == (0..5).flatMap { listOf(it,it) })
                val mask = state.getInt("matched")
                require(mask in 0..4095 && (0..5).all { n ->
                    deck.indices.count { deck[it] == n && (mask and (1 shl it)) != 0 } in setOf(0,2)
                })
            }
            "pattern", "logic" -> {
                val game = if (id == "pattern") MochiArcade.Game.PATTERN else MochiArcade.Game.LOGIC
                val index = state.getInt("index")
                require(index in 0..MochiArcade.challenges(game).size && state.getInt("correct") in 0..index)
            }
            "color_sort" -> {
                require(ColorSortRules.decode(state.getInt("level"),state.getString("board")) != null)
                require(state.getInt("moves") in 0..100000)
            }
            "expedition" -> {
                val map = MochiExpeditionRules.maps.getOrNull(state.getInt("stage"))
                requireNotNull(map)
                val a = state.getJSONArray("run")
                require(a.length() in 2..5)
                require(MochiExpeditionRules.decode(map,IntArray(a.length()) { a.getInt(it) }) != null)
            }
            else -> error("Juego desconocido")
        }
    }

    fun accountRestoreToken(id: String): Result<String?> = synchronized(lock) { runCatching {
        require(scope is LocalProfileScope.Google)
        load(id).getOrThrow()?.let { LocalAccountSnapshot.fingerprint(encode(id,it)) }
    } }

    fun accountSnapshotForToken(id: String, expected: String?): Result<LocalAccountSnapshot> =
        synchronized(lock) { runCatching {
            require(scope is LocalProfileScope.Google && expected != null)
            val state = requireNotNull(load(id).getOrThrow())
            val bytes = encode(id,state)
            require(LocalAccountSnapshot.fingerprint(bytes) == expected)
            LocalAccountSnapshot.create(scope.knowledgeNamespace,bytes.toString(Charsets.UTF_8),MAX_BYTES)
        } }

    fun restoreAccountSnapshot(id: String,snapshot: LocalAccountSnapshot,expected: String?): Result<Unit> =
        synchronized(lock) { runCatching {
            require(scope is LocalProfileScope.Google)
            val state = decode(id,snapshot.verifiedBytes(scope.knowledgeNamespace,MAX_BYTES))
            require(accountRestoreToken(id).getOrThrow() == expected)
            save(id,state).getOrThrow()
        } }

    fun reset(): Result<Unit> = synchronized(lock) { runCatching {
        require(!directory.exists() || directory.deleteRecursively())
    } }

    companion object { private const val MAX_BYTES = 8192; private val lock = Any() }
}
