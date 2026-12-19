package com.example.data.sync

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.AtomicFile
import com.example.data.local.KianiDatabase
import com.example.ui.pedagogy.profile.ConnectedProfileBackupRecords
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
        if (Build.VERSION.SDK_INT < 28) {
            super.onFullBackup(data)
            return
        }
        val database = KianiDatabase.open(this)
        val store = KianiRoomSyncStore(database, KeystoreSyncVault(), ArcadeSaveBridge(this), ScopedPracticeBackup(this))
        val backup = KianiAutoBackup(filesDir, store)
        val connected = ConnectedProfileAutoBackup(filesDir, ConnectedProfileBackupRecords.open(database))
        val staged = try {
            runBlocking(Dispatchers.IO) { backup.prepare() }
        } catch (_: Exception) {
            // Preserve the preceding transport backup after an interrupted or invalid snapshot.
            throw IOException("Kiani backup could not take a consistent snapshot")
        }
        try {
            runBlocking { connected.withStaging { super.onFullBackup(data) } }
        } finally {
            if (staged) backup.clearStaging()
        }
    }

    override fun onRestoreFinished() {
        super.onRestoreFinished()
        if (Build.VERSION.SDK_INT < 28) return
        // On a new device the old Keystore does not exist. Re-encrypt pending snapshots using
        // this device's vault and do not adopt them until the same Google account authorizes.
        try {
            val database = KianiDatabase.open(this)
            runBlocking(Dispatchers.IO) {
                ConnectedProfileAutoBackup(filesDir, ConnectedProfileBackupRecords.open(database)).importStaged()
            }
        } catch (_: Exception) {
            // Keep the transport file unchanged for a later retry; never erase a failed import.
        }
    }
}

internal class KianiAutoBackup(filesDir: File, private val store: KianiRoomSyncStore) {
    private val file = File(filesDir, "backup/kiani-progress-v1.snapshot")

    suspend fun prepare(): Boolean {
        val raw = store.snapshotForBackup() ?: return false
        check(file.parentFile?.let { it.mkdirs() || it.isDirectory } == true)
        val target = AtomicFile(file)
        val output = target.startWrite()
        try {
            output.write(("KIANI-AUTO1\n" + SyncCrypto.digest(raw) + "\n").toByteArray(Charsets.US_ASCII))
            output.write(raw.toByteArray(Charsets.UTF_8))
            target.finishWrite(output)
            return true
        } catch (error: Exception) {
            target.failWrite(output)
            throw error
        }
    }

    internal fun clearStaging() = AtomicFile(file).delete()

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
            clearStaging()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // The recovery controls remain available. Never replace existing progress.
        }
    }
}
