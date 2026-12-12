package com.example.ui.pedagogy.profile

import java.io.IOException
import kotlinx.coroutines.*
import kotlin.coroutines.coroutineContext

/** A controllable boundary, not a database. Intentionally lets stale callbacks return. */
internal class OperationGate {
    val entered = CompletableDeferred<Unit>()
    val release = CompletableDeferred<Unit>()
    val returned = CompletableDeferred<Unit>()

    suspend fun stop() = withContext(NonCancellable) {
        entered.complete(Unit)
        release.await()
        returned.complete(Unit)
        Unit
    }
}

internal class SimulatedProfileStore : AsyncProfileStore {
    private val records = mutableMapOf<ProfileOwner, ProfileSnapshot>()
    private val active = mutableSetOf<ProfileLease>()
    @Volatile var beforeRead: OperationGate? = null
    @Volatile var beforeWrite: OperationGate? = null
    @Volatile var afterWrite: OperationGate? = null
    @Volatile var refusal: AccessFailure? = null
    @Volatile var readError = false
    @Volatile var writeError = false
    @Volatile var lostReceipt = false
    @Volatile var substitute: ProfileSnapshot? = null
    @Volatile var writes = 0

    @Synchronized fun open(owner: ProfileOwner) = ProfileLease(owner).also { active.add(it) }
    @Synchronized fun revoke(lease: ProfileLease) { active.remove(lease) }
    @Synchronized fun inspect(owner: ProfileOwner) =
        records[owner] ?: ProfileSnapshot.from(owner, SessionRecord())

    private fun verify(lease: ProfileLease) {
        if (lease !in active) throw ProfileAccessException(AccessFailure.INACTIVE)
        refusal?.let { throw ProfileAccessException(it) }
    }

    override suspend fun read(lease: ProfileLease): ProfileSnapshot {
        beforeRead?.stop()
        return synchronized(this) {
            verify(lease)
            if (readError) throw IOException()
            substitute ?: inspect(lease.owner)
        }
    }

    override suspend fun commit(
        lease: ProfileLease, expectedRevision: Long, next: ProfileSnapshot
    ): ProfileSnapshot {
        beforeWrite?.stop()
        val job = coroutineContext.job
        val snapshot = synchronized(this) {
            verify(lease)
            job.ensureActive()
            if (writeError) throw IOException()
            val winner = inspect(lease.owner)
            if (winner.revision != expectedRevision) return winner
            require(next.revision == expectedRevision + 1)
            next.checked(lease.owner)
            records[lease.owner] = next
            writes++
            next
        }
        afterWrite?.stop()
        if (lostReceipt) throw IOException()
        return snapshot
    }
}
