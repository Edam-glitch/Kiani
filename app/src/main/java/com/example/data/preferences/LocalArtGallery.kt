package com.example.data.preferences

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AtomicFile
import java.io.ByteArrayOutputStream
import java.io.File

/** One explicitly saved drawing per profile, separate from the timed challenge records.
 * Fixed filename, bounded image, atomic replacement, no platform backup or network.
 */
internal class LocalArtGallery(context: Context, scope: LocalProfileScope) {
    private val directory = File(context.noBackupFilesDir, "kiani-art-gallery-v1/" + scope.knowledgeNamespace)
    private val file = AtomicFile(File(directory, "latest.png"))

    fun save(bitmap: Bitmap): Result<Unit> = runCatching {
        require(bitmap.width in 1..512 && bitmap.height in 1..512)
        val bytes = ByteArrayOutputStream().use { out ->
            require(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
            out.toByteArray()
        }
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

    fun load(): Result<Bitmap?> = runCatching {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) return@runCatching null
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
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        require(options.outWidth in 1..512 && options.outHeight in 1..512 && options.outMimeType == "image/png")
        requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size))
    }

    fun delete(): Result<Unit> = runCatching {
        file.delete()
        require(!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists())
    }

    companion object { private const val MAX_BYTES = 2 * 1024 * 1024 }
}
