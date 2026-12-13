package com.example.ui.pedagogy.profile

import com.example.domain.pedagogy.profile.CheckpointCodec
import com.example.domain.pedagogy.profile.ProfileCheckpoint
import com.example.domain.pedagogy.profile.ProfileEngine
import com.example.domain.pedagogy.profile.Response
import com.example.domain.pedagogy.profile.LearningProfileOutput
import com.example.domain.pedagogy.profile.RequestedSupport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import kotlinx.coroutines.*

/** One instance per host scope. These are canonical P1 payloads, never identities. */
data class SessionRecord(
    val revision: Long = 0,
    val draft: String? = null,
    val finished: String? = null,
    val previous: String? = null
) {
    override fun toString() = "SessionRecord(revision=$revision)"
}

/** Nonblocking, in-memory calls only. Replace must be atomic. A stale revision returns false. */
interface ProfileSessionStore {
    @Throws(IOException::class)
    fun read(): SessionRecord

    @Throws(IOException::class)
    fun replace(expectedRevision: Long, next: SessionRecord): Boolean
}

class MemoryProfileStore(initial: SessionRecord = SessionRecord()) : ProfileSessionStore {
    private var value = initial

    @Synchronized override fun read() = value

    @Synchronized override fun replace(expectedRevision: Long, next: SessionRecord): Boolean {
        if (value.revision != expectedRevision) return false
        require(next.revision > expectedRevision && next.revision == expectedRevision + 1)
        value = next
        return true
    }
}

sealed interface ProfilePage {
    data object Loading : ProfilePage
    data object Saving : ProfilePage
    data object Welcome : ProfilePage
    data class Question(val activity: ActivityCard, val chosen: Set<Int>) : ProfilePage
    data class Pause(val count: Int, val ready: Boolean) : ProfilePage
    data class Finish(val hasAnswers: Boolean, val repeating: Boolean) : ProfilePage
    data object Discard : ProfilePage
    data class Result(val report: StudentReport) : ProfilePage
    data class Problem(val kind: Issue) : ProfilePage
    data object Closed : ProfilePage
}

enum class Issue { READ, SAVE, INCOMPATIBLE, CHANGED, LOCKED }

sealed interface ProfileEvent {
    data class Choose(val optionId: Int) : ProfileEvent
    enum class Command : ProfileEvent {
        START, CLEAR, SUBMIT, SKIP, PAUSE, RESUME, CANCEL, DISCARD, FINISH, REPEAT, RETRY, EXIT
    }
}

// A new frame carries a new identity even when a retry renders identical text.
class ProfileFrame internal constructor(val page: ProfilePage)

/** A presenter for a single account scope. It owns neither login nor a persistence layer. */
class ProfileSession private constructor(
    internal val grade: String,
    private var storage: ProfileSessionStore?,
    private var connection: Connection?
) {
    constructor(grade: String, store: ProfileSessionStore) : this(grade, store, null)
    constructor(lease: ProfileLease, store: AsyncProfileStore) :
        this(lease.owner.grade, null, Connection(lease, store))

    private class Connection(val lease: ProfileLease, val store: AsyncProfileStore) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
    private var revisionFloor = 0L
    private val current = MutableStateFlow(ProfileFrame(ProfilePage.Welcome))
    val frames = current.asStateFlow()
    private var record = SessionRecord()
    private var selection: Set<Int> = emptySet()
    private var pending: SessionRecord? = null

    init { load() }

    private fun show(page: ProfilePage) { current.value = ProfileFrame(page) }
    private fun problem(kind: Issue) = show(ProfilePage.Problem(kind))

    private fun decode(payload: String): ProfileCheckpoint =
        CheckpointCodec.decode(payload).also { require(it.grade == grade) }

    // No suspended call holds the session monitor. A detached frame can never publish a result.
    private fun transact(link: Connection, next: SessionRecord?) {
        val expected = record.revision
        show(if (next == null) ProfilePage.Loading else ProfilePage.Saving)
        val token = current.value
        link.scope.launch {
            val owner = link.lease.owner
            val result = try {
                val value = if (next == null) link.store.read(link.lease)
                else link.store.commit(link.lease, expected, ProfileSnapshot.from(owner, next))
                value.checked(owner)
            } catch (e: Exception) {
                synchronized(this@ProfileSession) {
                    if (current.value !== token) return@launch
                    when (e) {
                        is ProfileAccessException -> when (e.failure) {
                            AccessFailure.INACTIVE -> detach()
                            AccessFailure.INTEGRITY -> { pending = null; problem(Issue.INCOMPATIBLE) }
                            AccessFailure.LOCKED -> problem(Issue.LOCKED)
                        }
                        is IllegalArgumentException -> { pending = null; problem(Issue.INCOMPATIBLE) }
                        is CancellationException, is IOException ->
                            problem(if (next == null) Issue.READ else Issue.SAVE)
                        else -> throw e
                    }
                }
                return@launch
            }
            synchronized(this@ProfileSession) {
                if (current.value !== token || connection !== link) return@launch
                pending = null
                if (result.revision < revisionFloor ||
                    (result.revision == record.revision && result != record && next != null)) {
                    problem(Issue.INCOMPATIBLE)
                    return@launch
                }
                revisionFloor = result.revision
                when {
                    next == null -> restore(result)
                    result == next -> accept(next)
                    result == record -> { pending = next; problem(Issue.SAVE) }
                    else -> problem(Issue.CHANGED)
                }
            }
        }
    }

    private fun load() {
        selection = emptySet()
        pending = null
        connection?.let { transact(it, null); return }
        try {
            restore(storage?.read() ?: return)
        } catch (_: IOException) {
            problem(Issue.READ)
        }
    }

    private fun restore(snapshot: SessionRecord) {
        try {
            require(snapshot.revision in 0 until Long.MAX_VALUE)
            ProfileEngine.resume(ProfileCheckpoint(grade))
            val previous = snapshot.previous?.let(::decode)
            val finished = snapshot.finished?.let(::decode)
            val active = snapshot.draft?.let(::decode)
            if (previous != null) {
                require(finished != null && previous.attempt < finished.attempt)
                require(previous.responses.any { it.selections.isNotEmpty() } && ProfileEngine.resume(previous).next == null)
            }
            if (finished != null) require(finished.responses.any { it.selections.isNotEmpty() } &&
                ProfileEngine.resume(finished).next == null)
            if (active != null) require(active.attempt == (finished?.attempt ?: -1) + 1)
            record = snapshot
            if (active == null) render() else pause(active)
        } catch (_: IllegalArgumentException) {
            problem(Issue.INCOMPATIBLE)
        }
    }

    private fun pause(draft: ProfileCheckpoint) {
        show(ProfilePage.Pause(draft.responses.size, ProfileEngine.resume(draft).next == null))
    }

    private fun render() {
        val active = record.draft?.let(::decode)
        val completed = record.finished?.let(::decode)
        when {
            active != null -> {
                val next = ProfileEngine.resume(active).next
                if (next == null) {
                    show(ProfilePage.Finish(active.responses.any { it.selections.isNotEmpty() }, completed != null))
                } else {
                    show(ProfilePage.Question(present(next, active.responses.size), selection))
                }
            }
            completed != null -> show(ProfilePage.Result(report(completed, record.previous?.let(::decode))))
            else -> show(ProfilePage.Welcome)
        }
    }

    // Acknowledgement may be lost after a successful replacement. Reconcile on retry.
    private fun save(candidate: SessionRecord) {
        if (record.revision >= Long.MAX_VALUE - 1) {
            problem(Issue.INCOMPATIBLE)
            return
        }
        val next = candidate.copy(revision = record.revision + 1)
        pending = next
        connection?.let { transact(it, next); return }
        val store = storage ?: return
        try {
            if (!store.replace(record.revision, next) && store.read() != next) {
                pending = null
                problem(Issue.CHANGED)
                return
            }
        } catch (_: IOException) {
            problem(Issue.SAVE)
            return
        }
        accept(next)
    }

    private fun accept(next: SessionRecord) {
        pending = null
        record = next
        selection = emptySet()
        render()
    }

    private fun saveDraft(checkpoint: ProfileCheckpoint) =
        save(record.copy(draft = CheckpointCodec.encode(checkpoint)))

    /** Only a currently visible, confirmed result may be consulted by the host. */
    @Synchronized fun confirmedOutput(
        frame: ProfileFrame,
        requests: Set<RequestedSupport> = emptySet()
    ): LearningProfileOutput? {
        if (frame !== current.value || frame.page !is ProfilePage.Result) return null
        return LearningProfileOutput.project(decode(requireNotNull(record.finished)),
            record.previous?.let(::decode), requests)
    }

    @Synchronized internal fun exit(frame: ProfileFrame): Boolean {
        if (current.value !== frame || current.value.page == ProfilePage.Closed) return false
        detach()
        return true
    }

    @Synchronized fun detach() {
        connection?.scope?.cancel()
        connection = null
        storage = null
        pending = null
        selection = emptySet()
        record = SessionRecord()
        show(ProfilePage.Closed)
    }

    /** Use the frame captured by the rendered button. Stale or duplicate events are inert. */
    @Synchronized fun send(frame: ProfileFrame, event: ProfileEvent) {
        if (current.value !== frame || current.value.page == ProfilePage.Closed) return
        val page = frame.page
        if (event == ProfileEvent.Command.EXIT) {
            detach()
            return
        }
        if (event is ProfileEvent.Choose && page is ProfilePage.Question) {
            val id = event.optionId
            if (page.activity.options.none { it.id == id }) return
            selection = java.util.Collections.unmodifiableSet(when {
                !page.activity.multiple -> setOf(id)
                id in selection -> selection - id
                else -> selection + id
            })
            show(page.copy(chosen = selection))
            return
        }
        if (event !is ProfileEvent.Command) return
        when (event) {
            ProfileEvent.Command.CLEAR -> if (page is ProfilePage.Question) {
                selection = emptySet()
                show(page.copy(chosen = selection))
            }
            ProfileEvent.Command.START -> if (page == ProfilePage.Welcome) saveDraft(ProfileCheckpoint(grade))
            ProfileEvent.Command.SUBMIT, ProfileEvent.Command.SKIP -> if (page is ProfilePage.Question) {
                if ((event == ProfileEvent.Command.SKIP) != selection.isEmpty()) return
                val draft = decode(requireNotNull(record.draft))
                val response = Response(draft.responses.size, page.activity.id, selection.sorted())
                saveDraft(ProfileEngine.submit(draft, response))
            }
            ProfileEvent.Command.PAUSE -> if (page is ProfilePage.Question || page is ProfilePage.Finish)
                pause(decode(requireNotNull(record.draft)))
            ProfileEvent.Command.RESUME -> if (page is ProfilePage.Pause || page == ProfilePage.Discard) render()
            ProfileEvent.Command.CANCEL -> if (page is ProfilePage.Pause || page is ProfilePage.Finish)
                show(ProfilePage.Discard)
            ProfileEvent.Command.DISCARD -> if (page == ProfilePage.Discard) save(record.copy(draft = null))
            ProfileEvent.Command.FINISH -> if (page is ProfilePage.Finish) {
                if (!page.hasAnswers) save(record.copy(draft = null))
                else save(record.copy(previous = record.finished, finished = record.draft, draft = null))
            }
            ProfileEvent.Command.REPEAT -> if (page is ProfilePage.Result && page.report.canRepeat)
                saveDraft(ProfileEngine.repeat(decode(requireNotNull(record.finished))))
            ProfileEvent.Command.RETRY -> if (page is ProfilePage.Problem) {
                val next = pending
                if (next == null) load() else save(next)
            }
            ProfileEvent.Command.EXIT -> Unit
        }
    }
}
