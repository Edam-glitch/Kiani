package com.example.data.sync

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.AtomicFile
import com.example.data.local.KianiDatabase
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/** Full backup exports logical records, never the Room database or Android KeyStore. */
class KianiBackupAgent : BackupAgent() {
    override fun onBackup(oldState: ParcelFileDescriptor, data: BackupDataOutput, newState: ParcelFileDescriptor) = Unit
    override fun onRestore(data: BackupDataInput, appVersionCode: Int, newState: ParcelFileDescriptor) = Unit

    override fun onFullBackup(data: FullBackupDataOutput) {
        val store = KianiRoomSyncStore(KianiDatabase.open(this), KeystoreSyncVault(), ArcadeSaveBridge(this), ScopedPracticeBackup(this))
        try {
            if (Build.VERSION.SDK_INT >= 28) runBlocking(Dispatchers.IO) { KianiAutoBackup(filesDir, store).prepare() }
        } catch (_: Exception) {
            // Do not upload an incomplete replacement after a lock, quota or read failure.
            throw IOException("Kiani backup could not take a consistent snapshot")
        }
        super.onFullBackup(data)
    }
}

internal class KianiAutoBackup(filesDir: File, private val store: KianiRoomSyncStore) {
    private val file = File(filesDir, "backup/kiani-progress-v1.snapshot")

    suspend fun prepare() {
        val raw = store.snapshotForBackup() ?: return
        check(file.parentFile?.let { it.mkdirs() || it.isDirectory } == true)
        val target = AtomicFile(file)
        val output = target.startWrite()
        try {
            output.write(("KIANI-AUTO1\n" + SyncCrypto.digest(raw) + "\n").toByteArray(Charsets.US_ASCII))
            output.write(raw.toByteArray(Charsets.UTF_8))
            target.finishWrite(output)
        } catch (error: Exception) {
            target.failWrite(output)
            throw error
        }
    }

    /** Only a compatible archive may take the empty-identity path. Room rechecks inside the transaction. */
    suspend fun restoreIfPresent() {
        if (store.activeId() != null || !file.isFile) return
        try {
            require(file.length() in 77L..(KianiRoomSyncStore.maxBackupBytes + 77L))
            val sections = AtomicFile(file).openRead().bufferedReader(Charsets.UTF_8).use { reader ->
                listOf(reader.readLine(), reader.readLine(), reader.readText())
            }
            val raw = requireNotNull(sections[2])
            require(sections[0] == "KIANI-AUTO1" && sections[1] == SyncCrypto.digest(raw))
            store.restorePortable(raw)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // The recovery controls remain available. Never replace existing progress.
        }
    }
}
