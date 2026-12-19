package com.example.ui.pedagogy.profile

import android.database.sqlite.SQLiteException
import android.util.Base64
import androidx.room.withTransaction
import com.example.data.local.KianiDatabase
import com.example.data.local.KianiRecord
import com.example.data.model.EducationLevels
import com.example.domain.pedagogy.KaleVerifiedPractice
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.profile.CheckpointCodec
import com.example.domain.pedagogy.profile.LearningProfileOutput
import com.example.domain.pedagogy.profile.LessonSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.IOException

/**
 * Encrypted cache for a verified Google account. The legacy installation identity is neither
 * created nor consulted. A lease is valid only while the authenticated online host owns it.
 */
internal class ConnectedProfileStore(
    private val database: KianiDatabase,
    private val protection: SnapshotProtection,
    private val activeLease: () -> ProfileLease?,
    private val sessionActive: () -> Boolean,
    private val consentActive: suspend () -> Boolean
) : AsyncProfileStore {
    private val records = database.records()

    private suspend fun verify(lease: ProfileLease) {
        currentCoroutineContext().ensureActive()
        if (activeLease() !== lease || !sessionActive()) throw ProfileAccessException(AccessFailure.INACTIVE)
        require(lease.owner.account.startsWith("google:") && lease.owner.profile == "student")
        EducationLevels.requireValid(lease.owner.grade)
    }

    private suspend fun <T> transaction(lease: ProfileLease, block: suspend () -> T): T =
        try {
            verify(lease)
            // The server consent check precedes the Room transaction. Local session/connection
            // and lease are rechecked inside the rollback boundary, including after each write.
            if (!consentActive()) throw ProfileAccessException(AccessFailure.INACTIVE)
            database.withTransaction {
                verify(lease)
                val value = block()
                verify(lease)
                value
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ProfileAccessException) {
            throw e
        } catch (e: IllegalArgumentException) {
            throw ProfileAccessException(AccessFailure.INTEGRITY)
        } catch (e: javax.crypto.AEADBadTagException) {
            throw ProfileAccessException(AccessFailure.INTEGRITY)
        } catch (e: java.security.GeneralSecurityException) {
            throw ProfileAccessException(AccessFailure.LOCKED)
        } catch (e: java.security.ProviderException) {
            throw ProfileAccessException(AccessFailure.LOCKED)
        } catch (e: SQLiteException) {
            throw IOException("Room unavailable", e)
        } catch (e: Exception) {
            throw IOException("Connected profile unavailable", e)
        }

    private suspend fun load(owner: ProfileOwner): ProfileSnapshot {
        val row = records.get(owner.account, CATEGORY, owner.grade)
            ?: return ProfileSnapshot.from(owner, SessionRecord())
        require(row.revision > 0 && row.payload.length in 1..32768)
        val bytes = Base64.decode(row.payload, Base64.NO_WRAP)
        require(Base64.encodeToString(bytes, Base64.NO_WRAP) == row.payload)
        val result = protection.open(owner, row.revision, bytes)
        require(result.revision == row.revision)
        result.checked(owner)
        return result
    }

    override suspend fun read(lease: ProfileLease): ProfileSnapshot = transaction(lease) {
        load(lease.owner)
    }

    /**
     * Read only the confirmed result of the authorized Google UID and grade.
     * The teacher receives one pedagogical method, never raw answers or the prior attempt.
     */
    suspend fun recommendedMethod(lease: ProfileLease, course: PracticeCourse): PedagogicalStrategy? =
        transaction(lease) {
            val current = load(lease.owner).current ?: return@transaction null
            val output = LearningProfileOutput.project(CheckpointCodec.decode(current.checkpoint))
            val brief = output.forLesson(LessonSource.PRELOADED, KaleVerifiedPractice.focusForCourse(course))
            KaleVerifiedPractice.recommendation(course, brief)
        }

    override suspend fun commit(lease: ProfileLease, expectedRevision: Long, next: ProfileSnapshot): ProfileSnapshot =
        transaction(lease) {
            val owner = lease.owner
            val before = load(owner)
            if (before.revision != expectedRevision) return@transaction before
            require(next.revision == expectedRevision + 1)
            next.checked(owner)
            validateProfileTransition(before, next)
            write(owner, before, next)
        }

    private suspend fun write(owner: ProfileOwner, before: ProfileSnapshot, next: ProfileSnapshot): ProfileSnapshot {
        val encoded = Base64.encodeToString(protection.seal(next), Base64.NO_WRAP)
        require(encoded.length in 1..32768)
        if (before.revision == 0L) records.insert(KianiRecord(owner.account, CATEGORY, owner.grade, encoded, next.revision))
        else if (records.update(owner.account, CATEGORY, owner.grade, encoded, before.revision) != 1)
            throw IOException("Revision changed")
        return load(owner).also { require(it == next) }
    }

    /** Import only into an empty scope; existing work is never silently replaced. */
    suspend fun restore(lease: ProfileLease, incoming: ProfileSnapshot): RestoreDecision = transaction(lease) {
        val owner = lease.owner
        incoming.checked(owner)
        require(incoming.revision > 0)
        val before = load(owner)
        when {
            before == incoming -> RestoreDecision.UNCHANGED
            before.revision != 0L -> RestoreDecision.CONFLICT
            else -> {
                write(owner, before, incoming)
                RestoreDecision.RESTORED
            }
        }
    }

    /** A system restore is adopted only after the same account opens a verified online lease. */
    suspend fun restorePending(lease: ProfileLease): AutomaticProfileRestore = transaction(lease) {
        val owner = lease.owner
        val pending = ConnectedProfileBackupRecords(database, protection)
        val choices = pending.pendingFor(owner)
        if (choices.isEmpty()) return@transaction AutomaticProfileRestore.NONE
        val before = load(owner)
        if (before.revision != 0L) {
            // A previous import may have succeeded before Android was interrupted. Remove only
            // byte-identical copies; keep conflicting work encrypted for later recovery.
            choices.filter { it.second == before }.forEach { pending.delete(it.first) }
            return@transaction if (choices.all { it.second == before })
                AutomaticProfileRestore.UNCHANGED else AutomaticProfileRestore.CONFLICT
        }
        val distinct = choices.map { it.second }.distinct()
        if (distinct.size != 1) return@transaction AutomaticProfileRestore.CONFLICT
        write(owner, before, distinct.single())
        choices.forEach { pending.delete(it.first) }
        AutomaticProfileRestore.RESTORED
    }

    /** List only conflict copies from the verified account and level, without exporting data. */
    suspend fun pendingArchives(lease: ProfileLease): List<PendingConnectedArchive> = transaction(lease) {
        ConnectedProfileBackupRecords(database, protection).pendingFor(lease.owner)
            .map { (row, image) -> PendingConnectedArchive(row.recordId, image.revision,
                image.current != null, image.draft != null) }
            .sortedWith(compareByDescending<PendingConnectedArchive> { it.revision }.thenBy { it.id })
    }

    /** Export a preserved variant by its stable identifier. It cannot replace the live profile. */
    suspend fun readPendingArchive(lease: ProfileLease, id: String): ProfileSnapshot? = transaction(lease) {
        ConnectedProfileBackupRecords(database, protection).pendingFor(lease.owner)
            .firstOrNull { it.first.recordId == id }?.second
    }

    companion object {
        const val CATEGORY = "connected_learning_profile_p1"

        fun owner(uid: String, grade: String): ProfileOwner {
            require(uid.isNotBlank() && uid.length <= 128 && uid.none { it.isISOControl() })
            return ProfileOwner("google:" + uid, "student", EducationLevels.requireValid(grade))
        }

        fun open(database: KianiDatabase, activeLease: () -> ProfileLease?, sessionActive: () -> Boolean,
                 consentActive: suspend () -> Boolean): ConnectedProfileStore =
            ConnectedProfileStore(database, VaultProfileProtection(requireNotNull(database.educationalVault),
                VaultProfileProtection.Purpose.LOCAL), activeLease, sessionActive, consentActive)
    }
}

internal enum class AutomaticProfileRestore { NONE, RESTORED, UNCHANGED, CONFLICT }

internal data class PendingConnectedArchive(val id: String, val revision: Long, val hasResult: Boolean, val hasDraft: Boolean)
