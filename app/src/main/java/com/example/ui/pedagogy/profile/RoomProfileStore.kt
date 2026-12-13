package com.example.ui.pedagogy.profile

import android.database.sqlite.SQLiteException
import android.util.Base64
import androidx.room.withTransaction
import com.example.data.local.EducationalRecords
import com.example.data.local.KianiDatabase
import com.example.data.local.KianiRecord
import com.example.data.model.EducationLevels
import com.example.domain.pedagogy.profile.CheckpointCodec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException

/**
 * Independent adapter. The caller owns the database and must revoke the lease on account/profile
 * changes. No singleton, schema migration, registration write or fallback to plaintext.
 */
class RoomProfileStore(
    private val database: KianiDatabase,
    private val protection: SnapshotProtection,
    private val activeLease: () -> ProfileLease?
) : AsyncProfileStore {
    private val records = database.records()
    private val education = EducationalRecords(database)

    // Grade is a closed EducationLevels key. A length prefix avoids composite-key ambiguity.
    private fun key(owner: ProfileOwner): String {
        backupOwner(owner.account, owner.profile, owner.grade)
        return "${owner.profile.length}:${owner.profile}:${owner.grade}"
    }

    private suspend fun verify(lease: ProfileLease): JSONObject {
        currentCoroutineContext().ensureActive()
        val owner = lease.owner
        if (activeLease() !== lease ||
            records.get("installation", "identity", "active")?.payload != owner.account) {
            throw ProfileAccessException(AccessFailure.INACTIVE)
        }
        val student = records.get(owner.account, "profile", "student")
            ?: throw ProfileAccessException(AccessFailure.INACTIVE)
        val json = JSONObject(student.payload)
        if (json.get("onboardingCompleted") != true || json.get("educationLevel") != owner.grade)
            throw ProfileAccessException(AccessFailure.INACTIVE)
        return json
    }

    private suspend fun <T> transaction(lease: ProfileLease, block: suspend (JSONObject) -> T): T {
        return try {
            database.withTransaction {
                val result = block(verify(lease))
                verify(lease)
                currentCoroutineContext().ensureActive()
                if (activeLease() !== lease) throw ProfileAccessException(AccessFailure.INACTIVE)
                result
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: JSONException) {
            throw ProfileAccessException(AccessFailure.INTEGRITY)
        } catch (_: IllegalArgumentException) {
            throw ProfileAccessException(AccessFailure.INTEGRITY)
        } catch (_: javax.crypto.AEADBadTagException) {
            throw ProfileAccessException(AccessFailure.INTEGRITY)
        } catch (_: java.security.GeneralSecurityException) {
            throw ProfileAccessException(AccessFailure.LOCKED)
        } catch (_: java.security.ProviderException) {
            throw ProfileAccessException(AccessFailure.LOCKED)
        } catch (e: SQLiteException) {
            throw IOException("Room operation failed", e)
        } catch (e: IllegalStateException) {
            throw IOException("Room unavailable", e)
        }
    }

    private suspend fun load(owner: ProfileOwner): ProfileSnapshot {
        val row = records.get(owner.account, CATEGORY, key(owner))
            ?: return ProfileSnapshot.from(owner, SessionRecord())
        require(row.revision > 0 && row.payload.length in 1..MAX_ENCODED)
        val bytes = Base64.decode(row.payload, Base64.NO_WRAP)
        require(Base64.encodeToString(bytes, Base64.NO_WRAP) == row.payload)
        val snapshot = protection.open(owner, row.revision, bytes)
        require(snapshot.revision == row.revision)
        snapshot.checked(owner)
        return snapshot
    }

    private suspend fun legacy(owner: ProfileOwner, student: JSONObject): Pair<Boolean, Boolean> {
        val completed = student.get("testCompleted") as? Boolean
            ?: throw ProfileAccessException(AccessFailure.INTEGRITY)
        val analysis = education.get(owner.account, "diagnostic", "analysis")
        require(completed == (analysis != null))
        if (analysis != null) JSONObject(analysis.payload)
        val answers = education.get(owner.account, "diagnostic", "checkpoint")
        return Pair(answers != null && JSONArray(answers.payload).length() > 0, completed)
    }

    /** Call before mounting. Enabling new P1 attempts never reinterprets the classic marker. */
    suspend fun destination(lease: ProfileLease, enableNew: Boolean = false,
                            retake: Boolean = false): ProfileDestination =
        entry(lease, enableNew, retake).destination()

    /** One authenticated transaction for both routing and the status shown in Settings. */
    internal suspend fun entry(lease: ProfileLease, enableNew: Boolean, retake: Boolean): ProfileEntry = try {
        transaction(lease) { student ->
            val (pending, completed) = legacy(lease.owner, student)
            val image = load(lease.owner)
            ProfileEntry(pending, completed, image.draft != null, image.current != null,
                retakeRequested = retake, newP1Enabled = enableNew)
        }
    } catch (_: IOException) {
        ProfileEntry(false, false, false, false, compatibleRead = false)
    }

    override suspend fun read(lease: ProfileLease): ProfileSnapshot = transaction(lease) { student ->
        require(!legacy(lease.owner, student).first)
        load(lease.owner)
    }

    override suspend fun commit(
        lease: ProfileLease, expectedRevision: Long, next: ProfileSnapshot
    ): ProfileSnapshot = transaction(lease) { student ->
        val owner = lease.owner
        require(!legacy(owner, student).first)
        val before = load(owner)
        if (before.revision != expectedRevision) return@transaction before
        require(next.revision == expectedRevision + 1)
        next.checked(owner)
        validateTransition(before, next)
        write(owner, before, next)
    }

    // Compare content rather than bindings because all slots acquire the new revision.
    // Import has a separate path and can only initialize a completely empty scope.
    private fun validateTransition(before: ProfileSnapshot, next: ProfileSnapshot) {
        val prior = before.draft
        val draft = next.draft
        val unchanged = before.current?.checkpoint == next.current?.checkpoint &&
            before.previous?.checkpoint == next.previous?.checkpoint
        when {
            prior == null -> {
                require(unchanged && draft != null)
                require(CheckpointCodec.decode(draft.checkpoint).responses.isEmpty())
            }
            draft != null -> {
                require(unchanged)
                val existing = CheckpointCodec.decode(prior.checkpoint).responses
                val proposed = CheckpointCodec.decode(draft.checkpoint).responses
                require(proposed.size == existing.size + 1 && proposed.dropLast(1) == existing)
            }
            !unchanged -> {
                require(prior.binding.stage == StoredStage.AWAITING_CONFIRMATION)
                require(next.current?.checkpoint == prior.checkpoint)
                require(next.previous?.checkpoint == before.current?.checkpoint)
            }
            // A voluntary discard removes only the draft.
            else -> Unit
        }
    }

    private suspend fun write(owner: ProfileOwner, before: ProfileSnapshot, next: ProfileSnapshot): ProfileSnapshot {
        val encoded = Base64.encodeToString(protection.seal(next), Base64.NO_WRAP)
        require(encoded.length in 1..MAX_ENCODED)
        if (before.revision == 0L) {
            records.insert(KianiRecord(owner.account, CATEGORY, key(owner), encoded, next.revision))
        } else {
            if (records.update(owner.account, CATEGORY, key(owner), encoded, before.revision) != 1)
                throw IOException("Revision changed")
        }
        // Verify the stored representation inside the rollback boundary.
        val actual = load(owner)
        require(actual == next)
        return actual
    }

    /** A future backup coordinator supplies its own portable protection after explicit consent. */
    suspend fun prepareBackup(lease: ProfileLease, portable: SnapshotProtection): ProfileArchive? =
        transaction(lease) { student ->
            require(!legacy(lease.owner, student).first)
            val image = load(lease.owner)
            if (image.revision == 0L) null
            else ProfileArchive(image.revision, portable.seal(image))
        }

    /** Restore only into an empty scope. A newer archive is not permission to overwrite local work. */
    suspend fun restoreBackup(
        lease: ProfileLease, archive: ProfileArchive, portable: SnapshotProtection
    ): RestoreDecision = transaction(lease) { student ->
        val owner = lease.owner
        require(!legacy(owner, student).first)
        val incoming = portable.open(owner, archive.revision, archive.bytes())
        require(incoming.revision == archive.revision)
        incoming.checked(owner)
        val local = load(owner)
        when {
            local == incoming -> RestoreDecision.UNCHANGED
            local.revision != 0L -> RestoreDecision.CONFLICT
            else -> {
                write(owner, local, incoming)
                RestoreDecision.RESTORED
            }
        }
    }

    // Only the backup coordinator may use these within its identity/restore transaction.
    internal suspend fun exportForBackup(account: String, rows: List<KianiRecord>): List<ProfileSnapshot> {
        require(records.get("installation", "identity", "active")?.payload == account)
        return rows.filter { it.category == CATEGORY }.map { row ->
            require(row.accountId == account)
            val profile = row.recordId.substringAfter(':').substringBeforeLast(':')
            val grade = row.recordId.substringAfterLast(':')
            val owner = backupOwner(account, profile, grade)
            require(row.recordId == key(owner))
            load(owner)
        }
    }

    internal suspend fun importFromBackup(account: String, snapshots: List<ProfileSnapshot>) {
        require(records.get("installation", "identity", "active")?.payload == account)
        snapshots.forEach { incoming ->
            val owner = backupOwner(account, incoming.owner.profile, incoming.owner.grade)
            incoming.checked(owner)
            val previous = load(owner)
            require(previous.revision == 0L)
            write(owner, previous, incoming)
        }
    }

    companion object {
        /** Use with KianiDatabase.open and the active owner lease maintained by the host. */
        fun forInstallation(database: KianiDatabase, activeLease: () -> ProfileLease?): RoomProfileStore =
            RoomProfileStore(database, VaultProfileProtection(requireNotNull(database.educationalVault),
                VaultProfileProtection.Purpose.LOCAL), activeLease)

        internal fun backupOwner(account: String, profile: String, grade: String): ProfileOwner {
            require(profile.length in 1..128 && profile.none { it.isISOControl() })
            return ProfileOwner(account, profile, EducationLevels.requireValid(grade))
        }

        internal const val CATEGORY = "learning_profile_p1"
        private const val MAX_ENCODED = 32768
    }
}

enum class RestoreDecision { RESTORED, UNCHANGED, CONFLICT }

class ProfileArchive(val revision: Long, bytes: ByteArray) {
    init { require(revision in 1 until Long.MAX_VALUE && bytes.size in 1..16384) }
    private val protectedCopy = bytes.copyOf()
    fun bytes() = protectedCopy.copyOf()
}
