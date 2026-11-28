package com.example.data.preferences

import android.content.Context
import android.util.AtomicFile
import com.example.data.model.*
import com.google.firebase.Timestamp
import com.google.gson.GsonBuilder
import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonWriter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

internal const val LOCAL_PROFILE_ID = "kiani-local-v2"

/** Full local student space. Never contains authentication tokens or a cloud UID. */
internal data class LocalProgressSnapshot(
    val version: Int = 1,
    val profile: StudentProfile? = null,
    val pet: VirtualPet? = null,
    val topics: List<LearningTopic> = emptyList(),
    val evaluations: List<EvaluationRecord> = emptyList(),
    val transactions: List<CoinTransaction> = emptyList(),
    val inventory: List<InventoryItem> = emptyList(),
    val tutorMessages: List<TutorMessage> = emptyList()
)

/**
 * Owns one process-wide lock for this file. Reads and writes are on the IO
 * dispatcher, with atomic commit of inventory, profile and reward ledger.
 * Corrupt files are reported, never replaced by an empty profile implicitly.
 */
internal class LocalProgressStore(context: Context) {
    private val file = AtomicFile(File(context.applicationContext.noBackupFilesDir, "kiani-local-v2.json"))
    private val codec = GsonBuilder()
        .registerTypeAdapter(Timestamp::class.java, object : TypeAdapter<Timestamp>() {
            override fun write(out: JsonWriter, value: Timestamp) {
                out.beginArray().value(value.seconds).value(value.nanoseconds.toLong()).endArray()
            }
            override fun read(input: JsonReader): Timestamp {
                input.beginArray()
                val seconds = input.nextLong()
                val nanos = input.nextInt()
                input.endArray()
                return Timestamp(seconds, nanos)
            }
        }.nullSafe())
        .create()

    suspend fun load(): Result<LocalProgressSnapshot> = withContext(Dispatchers.IO) {
        mutex.withLock { capture { readLocked() } }
    }

    /** Read live balance and quantities, validate, persist, then return the committed state. */
    suspend fun <T> mutate(change: (LocalProgressSnapshot) -> Pair<LocalProgressSnapshot, T>): Result<Pair<LocalProgressSnapshot, T>> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                capture {
                    val (next, result) = change(readLocked())
                    writeLocked(next)
                    next to result
                }
            }
        }

    /** Call only after explicit user confirmation. Old guest v1 data is separate. */
    suspend fun reset(): Result<LocalProgressSnapshot> = withContext(Dispatchers.IO) {
        mutex.withLock { capture { LocalProgressSnapshot().also(::writeLocked) } }
    }

    private fun readLocked(): LocalProgressSnapshot {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) {
            return LocalProgressSnapshot()
        }
        val bytes = file.openRead().use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(out.size() + count <= MAX_BYTES) { "El progreso local supera el límite de almacenamiento." }
                out.write(buffer, 0, count)
            }
            out.toByteArray()
        }
        val snapshot = requireNotNull(codec.fromJson(bytes.toString(Charsets.UTF_8), LocalProgressSnapshot::class.java))
        validate(snapshot)
        return snapshot
    }

    private fun writeLocked(snapshot: LocalProgressSnapshot) {
        validate(snapshot)
        val bytes = codec.toJson(snapshot).toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_BYTES) { "No hay espacio para más progreso local." }
        val stream = file.startWrite()
        try {
            stream.write(bytes)
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }

    private fun validate(snapshot: LocalProgressSnapshot) {
        require(snapshot.version == 1)
        require(snapshot.profile == null || snapshot.profile.userId == LOCAL_PROFILE_ID)
        require(snapshot.pet == null || snapshot.pet.userId == LOCAL_PROFILE_ID)
        require(snapshot.topics.all { it.userId == LOCAL_PROFILE_ID })
        require(snapshot.evaluations.all { it.userId == LOCAL_PROFILE_ID })
        require(snapshot.transactions.all { it.userId == LOCAL_PROFILE_ID })
        require(snapshot.inventory.all { it.userId == LOCAL_PROFILE_ID })
        require(snapshot.profile == null || snapshot.profile.eduCoins in 0L..10000000L)
        require(snapshot.transactions.map { it.id }.distinct().size == snapshot.transactions.size)
        require(snapshot.inventory.map { it.id }.distinct().size == snapshot.inventory.size)
        require(snapshot.inventory.all { it.quantity in 0L..999L })
        if (snapshot.profile == null) {
            require(snapshot.pet == null && snapshot.topics.isEmpty() && snapshot.evaluations.isEmpty() &&
                snapshot.transactions.isEmpty() && snapshot.inventory.isEmpty() && snapshot.tutorMessages.isEmpty())
        }
    }

    private inline fun <T> capture(block: () -> T): Result<T> =
        try { Result.success(block()) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { Result.failure(e) }

    private companion object {
        const val MAX_BYTES = 16 * 1024 * 1024
        val mutex = Mutex()
    }
}
