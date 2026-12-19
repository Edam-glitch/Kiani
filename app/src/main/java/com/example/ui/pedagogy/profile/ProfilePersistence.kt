package com.example.ui.pedagogy.profile

import com.example.domain.pedagogy.profile.CheckpointCodec
import com.example.domain.pedagogy.profile.ProfileEngine
import java.io.IOException

/** Provided by the existing host. Never put identifiers in P1, logs or the learning output. */
data class ProfileOwner(val account: String, val profile: String, val grade: String) {
    init { require(account.isNotBlank() && profile.isNotBlank() && grade.isNotBlank()) }
    override fun toString() = "ProfileOwner(…)"
}

/** Reference identity distinguishes two openings, even on a return to the same account. */
class ProfileLease(val owner: ProfileOwner)

enum class StoredStage { DRAFT, AWAITING_CONFIRMATION, FINISHED }
enum class DiagnosticFormat { LEGACY, P1 }
enum class ProfileSlot { DRAFT, CURRENT, PREVIOUS }

/** Authenticated context for each slot. The adapter must bind all fields to its protected payload. */
data class Binding(
    val owner: ProfileOwner,
    val attempt: Int,
    val revision: Long,
    val slot: ProfileSlot,
    val stage: StoredStage,
    val format: DiagnosticFormat = DiagnosticFormat.P1,
    val presentation: String = "E1"
)

data class BoundAttempt(val binding: Binding, val checkpoint: String) {
    override fun toString() = "BoundAttempt(…)"
}

/** Plaintext only inside the trusted adapter boundary. Also authenticate the slot manifest. */
data class ProfileSnapshot(
    val owner: ProfileOwner,
    val revision: Long,
    val draft: BoundAttempt?,
    val current: BoundAttempt?,
    val previous: BoundAttempt?
) {
    override fun toString() = "ProfileSnapshot(revision=$revision)"

    internal fun checked(expected: ProfileOwner): SessionRecord {
        require(owner == expected)
        val record = SessionRecord(revision, draft?.checkpoint, current?.checkpoint, previous?.checkpoint)
        require(from(expected, record) == this)
        return record
    }

    companion object {
        fun from(owner: ProfileOwner, record: SessionRecord): ProfileSnapshot {
            require(record.revision in 0 until Long.MAX_VALUE)
            fun bind(slot: ProfileSlot, raw: String?): BoundAttempt? {
                if (raw == null) return null
                require(record.revision > 0)
                val checkpoint = CheckpointCodec.decode(raw)
                require(checkpoint.grade == owner.grade)
                val done = ProfileEngine.resume(checkpoint).next == null
                val stage = when {
                    slot != ProfileSlot.DRAFT -> {
                        require(done && checkpoint.responses.any { it.selections.isNotEmpty() })
                        StoredStage.FINISHED
                    }
                    done -> StoredStage.AWAITING_CONFIRMATION
                    else -> StoredStage.DRAFT
                }
                return BoundAttempt(Binding(owner, checkpoint.attempt, record.revision, slot, stage), raw)
            }
            val current = bind(ProfileSlot.CURRENT, record.finished)
            val previous = bind(ProfileSlot.PREVIOUS, record.previous)
            val draft = bind(ProfileSlot.DRAFT, record.draft)
            val attempt = current?.binding?.attempt ?: -1
            if (previous != null) require(previous.binding.attempt < attempt)
            if (draft != null) require(attempt < Int.MAX_VALUE && draft.binding.attempt == attempt + 1)
            return ProfileSnapshot(owner, record.revision, draft, current, previous)
        }
    }
}

enum class AccessFailure { INACTIVE, INTEGRITY, LOCKED }
class ProfileAccessException(val failure: AccessFailure) : IOException()

/**
 * Adapter boundary for existing key management. No implementation or fallback in this module.
 * Protect the whole snapshot including its manifest. Authenticate against trusted owner/revision
 * and recheck every binding before returning plaintext. Fail closed if keys are unavailable.
 */
interface SnapshotProtection {
    suspend fun seal(snapshot: ProfileSnapshot): ByteArray
    suspend fun open(owner: ProfileOwner, revision: Long, ciphertext: ByteArray): ProfileSnapshot
}

/**
 * One scope per opening. An adapter must authenticate before read, check the active lease and
 * compare the revision INSIDE the transaction, commit all slots or none, and return the committed
 * snapshot (the winner on conflict). IOException includes an unknown outcome after commit.
 * Never acknowledge a queued write. No Room, key material or synchronization belongs here.
 */
interface AsyncProfileStore {
    suspend fun read(lease: ProfileLease): ProfileSnapshot
    suspend fun commit(lease: ProfileLease, expectedRevision: Long, next: ProfileSnapshot): ProfileSnapshot
}


internal fun validateProfileTransition(before: ProfileSnapshot, next: ProfileSnapshot) {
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

