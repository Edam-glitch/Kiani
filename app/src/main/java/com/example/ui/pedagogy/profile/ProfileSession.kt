package com.example.ui.pedagogy.profile

import com.example.domain.pedagogy.profile.CheckpointCodec
import com.example.domain.pedagogy.profile.ProfileCheckpoint
import com.example.domain.pedagogy.profile.ProfileEngine
import com.example.domain.pedagogy.profile.Response
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException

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
    data object Welcome : ProfilePage
    data class Question(val activity: ActivityCard, val chosen: Set<Int>) : ProfilePage
    data class Pause(val count: Int, val ready: Boolean) : ProfilePage
    data class Finish(val hasAnswers: Boolean, val repeating: Boolean) : ProfilePage
    data object Discard : ProfilePage
    data class Result(val report: StudentReport) : ProfilePage
    data class Problem(val kind: Issue) : ProfilePage
    data object Closed : ProfilePage
}

enum class Issue { READ, SAVE, INCOMPATIBLE, CHANGED }

sealed interface ProfileEvent {
    data class Choose(val optionId: Int) : ProfileEvent
    enum class Command : ProfileEvent {
        START, CLEAR, SUBMIT, SKIP, PAUSE, RESUME, CANCEL, DISCARD, FINISH, REPEAT, RETRY, EXIT
    }
}

// A new frame carries a new identity even when a retry renders identical text.
class ProfileFrame internal constructor(val page: ProfilePage)

/** A presenter for a single account scope. It owns neither login nor a persistence layer. */
class ProfileSession(private val grade: String, store: ProfileSessionStore) {
    private var storage: ProfileSessionStore? = store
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

    private fun load() {
        selection = emptySet()
        pending = null
        try {
            val snapshot = storage?.read() ?: return
            require(snapshot.revision in 0 until Long.MAX_VALUE)
            ProfileEngine.resume(ProfileCheckpoint(grade))
            val previous = snapshot.previous?.let(::decode)
            val finished = snapshot.finished?.let(::decode)
            val active = snapshot.draft?.let(::decode)
            if (previous != null) {
                require(finished != null && previous.attempt < finished.attempt)
                require(ProfileEngine.resume(previous).next == null)
            }
            if (finished != null) require(ProfileEngine.resume(finished).next == null)
            if (active != null) require(active.attempt == (finished?.attempt ?: -1) + 1)
            record = snapshot
            if (active == null) render() else pause(active)
        } catch (_: IOException) {
            problem(Issue.READ)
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
        val store = storage ?: return
        if (record.revision >= Long.MAX_VALUE - 1) {
            problem(Issue.INCOMPATIBLE)
            return
        }
        val next = candidate.copy(revision = record.revision + 1)
        pending = next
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
        pending = null
        record = next
        selection = emptySet()
        render()
    }

    private fun saveDraft(checkpoint: ProfileCheckpoint) =
        save(record.copy(draft = CheckpointCodec.encode(checkpoint)))

    @Synchronized internal fun exit(frame: ProfileFrame): Boolean {
        if (current.value !== frame || storage == null) return false
        detach()
        return true
    }

    @Synchronized fun detach() {
        storage = null
        pending = null
        selection = emptySet()
        record = SessionRecord()
        show(ProfilePage.Closed)
    }

    /** Use the frame captured by the rendered button. Stale or duplicate events are inert. */
    @Synchronized fun send(frame: ProfileFrame, event: ProfileEvent) {
        if (current.value !== frame || storage == null) return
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
