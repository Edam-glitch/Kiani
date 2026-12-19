package com.example.data.sync

import android.util.AtomicFile
import com.example.ui.pedagogy.profile.ConnectedProfileArchive
import com.example.ui.pedagogy.profile.ConnectedProfileBackupRecords
import com.example.ui.pedagogy.profile.ProfileSnapshot
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * The only plaintext staging file is private, temporary, and listed solely for Android's
 * compatible encrypted transport. The database and its device-bound keys are never exported.
 */
internal class ConnectedProfileAutoBackup(filesDir: File, private val records: ConnectedProfileBackupRecords) {
    private val file = AtomicFile(File(filesDir, PATH))

    /** After Android restores the file, move all entries into encrypted pending rows. */
    suspend fun importStaged() = guard.withLock { withContext(Dispatchers.IO) { importUnlocked() } }

    /**
     * Keep staging stable during the OS backup call. Preserve any restored or interrupted file in
     * pending rows before generating a new transport snapshot. No data is silently superseded.
     */
    suspend fun <T> withStaging(backup: () -> T): T = guard.withLock {
        val staged = withContext(Dispatchers.IO) {
            importUnlocked()
            val images = records.snapshotsForTransport()
            if (images.isEmpty()) false
            else {
                write(images)
                true
            }
        }
        try {
            backup()
        } finally {
            // If Android kills this process, a leftover file is moved back to encrypted rows
            // on the next verified startup/backup instead of being discarded.
            if (staged) file.delete()
        }
    }

    private suspend fun importUnlocked(): Boolean {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) return false
        val raw = file.openRead().use { stream ->
            val bytes = ByteArray(MAX_BYTES + 1)
            var offset = 0
            while (offset < bytes.size) {
                val count = stream.read(bytes, offset, bytes.size - offset)
                if (count < 0) break
                if (count == 0) throw IOException("Incomplete backup read")
                offset += count
            }
            require(offset in 1..MAX_BYTES)
            bytes.copyOf(offset).toString(Charsets.UTF_8)
        }
        val newline = raw.indexOf('\n')
        val split = raw.indexOf('\n', newline + 1)
        require(newline > 0 && split > newline)
        val body = raw.substring(split + 1)
        require(raw.substring(0, newline) == HEADER &&
            raw.substring(newline + 1, split) == SyncCrypto.digest(body))
        val root = JSONObject(body)
        require(root.keys().asSequence().toSet() == setOf("format", "profiles") &&
            root.getString("format") == HEADER)
        val items = root.getJSONArray("profiles")
        require(items.length() in 1..ConnectedProfileBackupRecords.MAX_RECORDS)
        val images = (0 until items.length()).map {
            val entry = items.getJSONObject(it).toString()
            ConnectedProfileArchive.decode(ConnectedProfileArchive.owner(entry), entry)
        }
        records.stage(images)
        file.delete()
        return true
    }

    private fun write(images: List<ProfileSnapshot>) {
        require(images.size in 1..ConnectedProfileBackupRecords.MAX_RECORDS)
        val payload = JSONArray()
        images.forEach { payload.put(JSONObject(ConnectedProfileArchive.encode(it))) }
        val body = JSONObject().put("format", HEADER).put("profiles", payload).toString()
        val bytes = (HEADER + "\n" + SyncCrypto.digest(body) + "\n" + body).toByteArray(Charsets.UTF_8)
        require(bytes.size in 1..MAX_BYTES)
        check(file.baseFile.parentFile?.let { it.mkdirs() || it.isDirectory } == true)
        val output = file.startWrite()
        try {
            output.write(bytes)
            file.finishWrite(output)
        } catch (e: Exception) {
            file.failWrite(output)
            throw e
        }
    }

    companion object {
        const val PATH = "backup/connected-profile-p1.snapshot"
        private const val HEADER = "KIANI-P1-AUTO1"
        private const val MAX_BYTES = 4 * 1024 * 1024
        private val guard = Mutex()
    }
}
