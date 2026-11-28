package com.example.data.preferences

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AtomicFile
import android.util.Base64
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

/** One explicitly saved drawing per profile, separate from the timed challenge records.
 * Fixed filename, bounded image, atomic replacement, no platform backup or network.
 */
internal class LocalArtGallery(context: Context, private val scope: LocalProfileScope) {
    private val directory = File(context.noBackupFilesDir, "kiani-art-gallery-v1/" + scope.knowledgeNamespace)
    private val file = AtomicFile(File(directory, "latest.png"))

    fun save(bitmap: Bitmap): Result<Unit> = synchronized(lock) { runCatching {
        require(bitmap.width in 1..512 && bitmap.height in 1..512)
        val bytes = ByteArrayOutputStream().use { out ->
            require(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
            out.toByteArray()
        }
        write(bytes)
    } }

    private fun write(bytes: ByteArray) {
        require(bytes.size in 1..MAX_BYTES)
        require(directory.isDirectory || directory.mkdirs())
        val stream = file.startWrite()
        try {
            stream.write(bytes)
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }

    private fun readBytes(): ByteArray? {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) return null
        val bytes = file.openRead().use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                require(out.size() + n <= MAX_BYTES)
                out.write(buffer,0,n)
            }
            out.toByteArray()
        }
        return bytes
    }

    private fun decode(bytes: ByteArray): Bitmap {
        require(bytes.size in 1..MAX_BYTES)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        require(options.outWidth in 1..512 && options.outHeight in 1..512 && options.outMimeType == "image/png")
        return requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size))
    }

    fun load(): Result<Bitmap?> = synchronized(lock) { runCatching { readBytes()?.let(::decode) } }

    fun delete(): Result<Unit> = synchronized(lock) { runCatching {
        file.delete()
        require(!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists())
    }

    }

    fun accountRestoreToken(): Result<String?> = synchronized(lock) { runCatching {
        require(scope is LocalProfileScope.Google)
        readBytes()?.let { bytes ->
            decode(bytes).recycle()
            LocalAccountSnapshot.fingerprint(bytes)
        }
    } }

    fun accountSnapshotForToken(expected: String?): Result<LocalAccountSnapshot> = synchronized(lock) { runCatching {
        require(scope is LocalProfileScope.Google && expected != null)
        val bytes = requireNotNull(readBytes())
        require(LocalAccountSnapshot.fingerprint(bytes) == expected)
        decode(bytes).recycle()
        require(bytes.size <= MAX_CLOUD_PNG) { "Este dibujo es demasiado grande para esta copia. Se conserva en el dispositivo." }
        val payload = JSONObject().put("version",1).put("png",Base64.encodeToString(bytes,Base64.NO_WRAP)).toString()
        LocalAccountSnapshot.create(scope.knowledgeNamespace,payload,MAX_CLOUD_BYTES)
    } }

    fun restoreAccountSnapshot(snapshot: LocalAccountSnapshot,expected: String?): Result<Unit> =
        synchronized(lock) { runCatching {
            require(scope is LocalProfileScope.Google)
            val json = JSONObject(snapshot.verifiedBytes(scope.knowledgeNamespace,MAX_CLOUD_BYTES).toString(Charsets.UTF_8))
            require(json.getInt("version") == 1)
            val bytes = Base64.decode(json.getString("png"),Base64.NO_WRAP)
            require(bytes.size in 1..MAX_CLOUD_PNG)
            decode(bytes).recycle()
            require(accountRestoreToken().getOrThrow() == expected)
            write(bytes)
        } }

    companion object {
        private const val MAX_BYTES = 2 * 1024 * 1024
        private const val MAX_CLOUD_BYTES = 512 * 1024
        private const val MAX_CLOUD_PNG = 380 * 1024
        private val lock = Any()
    }
}
