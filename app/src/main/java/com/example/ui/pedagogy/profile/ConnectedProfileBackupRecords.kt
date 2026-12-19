package com.example.ui.pedagogy.profile

import android.util.Base64
import androidx.room.withTransaction
import com.example.data.local.KianiDatabase
import com.example.data.local.KianiRecord
import com.example.data.sync.SyncCrypto

/**
 * Trusted Android backup boundary. Restored records wait in an encrypted, separate namespace;
 * they are not account data until an authorized Google lease imports them.
 */
internal class ConnectedProfileBackupRecords(
    private val database: KianiDatabase,
    private val protection: SnapshotProtection
) {
    private val records = database.records()

    suspend fun snapshotsForTransport(): List<ProfileSnapshot> = database.withTransaction {
        val current = records.recordsOfCategory(ConnectedProfileStore.CATEGORY)
        val pending = records.recordsOfCategory(PENDING)
        require(current.size + pending.size <= MAX_RECORDS)
        (current.map { decode(it, false) } + pending.map { decode(it, true) }).distinct()
    }

    /** Persist all valid restored entries atomically before deleting any transport staging file. */
    suspend fun stage(images: List<ProfileSnapshot>) = database.withTransaction {
        require(images.size <= MAX_RECORDS)
        for (image in images.distinct()) {
            val owner = image.owner
            val id = pendingId(image)
            val known = records.get(owner.account, PENDING, id)
            if (known != null) {
                require(decode(known, true) == image)
            } else {
                val encoded = Base64.encodeToString(protection.seal(image), Base64.NO_WRAP)
                require(encoded.length in 1..32768)
                records.insert(KianiRecord(owner.account, PENDING, id, encoded, image.revision))
                require(decode(requireNotNull(records.get(owner.account, PENDING, id)), true) == image)
            }
        }
        require(records.recordsOfCategory(PENDING).size <= MAX_RECORDS)
    }

    /** The caller is the connected store and runs this in its authenticated Room transaction. */
    suspend fun pendingFor(owner: ProfileOwner): List<Pair<KianiRecord, ProfileSnapshot>> =
        records.snapshot(owner.account)
            .filter { it.category == PENDING && it.recordId.substringBefore(':') == owner.grade }
            .map { it to decode(it, true).also { image -> require(image.owner == owner) } }

    suspend fun delete(record: KianiRecord) {
        require(record.category == PENDING)
        records.delete(record.accountId, record.category, record.recordId)
    }

    private suspend fun decode(row: KianiRecord, pending: Boolean): ProfileSnapshot {
        require(row.accountId.startsWith("google:") && row.revision > 0 && row.payload.length in 1..32768)
        val grade = if (pending) row.recordId.substringBefore(':') else row.recordId
        val owner = ConnectedProfileStore.owner(row.accountId.removePrefix("google:"), grade)
        val bytes = Base64.decode(row.payload, Base64.NO_WRAP)
        require(Base64.encodeToString(bytes, Base64.NO_WRAP) == row.payload)
        val snapshot = protection.open(owner, row.revision, bytes)
        require(snapshot.revision == row.revision)
        snapshot.checked(owner)
        if (pending) require(row.recordId == pendingId(snapshot))
        return snapshot
    }

    companion object {
        const val PENDING = "connected_profile_p1_restore_pending"
        const val MAX_RECORDS = 512

        private fun pendingId(image: ProfileSnapshot): String =
            image.owner.grade + ":" + SyncCrypto.digest(ConnectedProfileArchive.encode(image))

        fun open(database: KianiDatabase): ConnectedProfileBackupRecords =
            ConnectedProfileBackupRecords(database, VaultProfileProtection(requireNotNull(database.educationalVault),
                VaultProfileProtection.Purpose.LOCAL))
    }
}
