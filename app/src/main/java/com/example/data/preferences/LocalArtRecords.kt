package com.example.data.preferences

import android.content.Context
import com.example.ui.components.ArtChallengeRules
import org.json.JSONObject

/** Shares the existing per-profile preference file; snapshots are not grades or coin claims. */
internal class LocalArtRecords(context: Context, private val scope: LocalProfileScope) {
    private val prefs = context.getSharedPreferences(scope.artPreferences, Context.MODE_PRIVATE)
    data class Records(val completed: Int = 0, val best: Map<Int,Long> = emptyMap())
    private fun read(): Records {
        val completed = prefs.getInt("completed",0)
        val best = (0..3).mapNotNull { stage ->
            if (prefs.contains("best_$stage")) stage to prefs.getLong("best_$stage",0) else null
        }.toMap()
        return Records(completed,best).also(::validate)
    }
    private fun validate(value: Records) {
        require(value.completed in 0..999)
        require(value.best.all { (stage,time) -> stage in 0..3 && time in 1 until ArtChallengeRules.limitMs(stage) })
        require(value.best.keys.all { it < value.completed })
    }
    private fun write(value: Records) {
        validate(value)
        val edit = prefs.edit().putInt("completed",value.completed)
        (0..3).forEach { stage ->
            val time = value.best[stage]
            if (time == null) edit.remove("best_$stage") else edit.putLong("best_$stage",time)
        }
        check(edit.commit()) { "No se pudo guardar el récord." }
    }
    fun load(): Result<Records> = synchronized(lock) { runCatching { read() } }
    fun record(stage: Int, elapsed: Long): Result<Records> = synchronized(lock) { runCatching {
        val old = read()
        require(stage == ArtChallengeRules.stage(old.completed) && elapsed in 1 until ArtChallengeRules.limitMs(stage))
        val next = Records((old.completed+1).coerceAtMost(999),old.best + (stage to ArtChallengeRules.best(old.best[stage],elapsed)))
        write(next)
        next
    } }
    private fun encode(value: Records): String = JSONObject().put("version",1).put("completed",value.completed)
        .put("best",JSONObject().apply { value.best.toSortedMap().forEach { (stage,time) -> put(stage.toString(),time) } }).toString()
    fun accountRestoreToken(): Result<String> = synchronized(lock) { runCatching {
        require(scope is LocalProfileScope.Google)
        LocalAccountSnapshot.fingerprint(encode(read()).toByteArray(Charsets.UTF_8))
    } }
    fun accountSnapshotForToken(expected: String): Result<LocalAccountSnapshot> = synchronized(lock) { runCatching {
        require(scope is LocalProfileScope.Google)
        val payload = encode(read())
        require(LocalAccountSnapshot.fingerprint(payload.toByteArray(Charsets.UTF_8)) == expected)
        LocalAccountSnapshot.create(scope.knowledgeNamespace,payload,1024)
    } }
    fun restoreAccountSnapshot(snapshot: LocalAccountSnapshot,expected: String): Result<Unit> = synchronized(lock) { runCatching {
        require(scope is LocalProfileScope.Google)
        val json = JSONObject(snapshot.verifiedBytes(scope.knowledgeNamespace,1024).toString(Charsets.UTF_8))
        require(json.getInt("version") == 1)
        val best = json.getJSONObject("best")
        require(best.length() <= 4)
        val value = Records(json.getInt("completed"),best.keys().asSequence().associate { it.toInt() to best.getLong(it) })
        validate(value)
        require(accountRestoreToken().getOrThrow() == expected)
        write(value)
    } }
    companion object { private val lock = Any() }
}
