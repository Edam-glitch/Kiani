package com.example.ui.pedagogy.profile

import com.example.domain.pedagogy.profile.*
import com.example.ui.pedagogy.profile.ProfileEvent.Command.*
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread

internal fun ProfileSession.send(event: ProfileEvent) = send(frames.value, event)
internal val ProfileSession.page get() = frames.value.page
internal val ProfileSession.question get() = page as ProfilePage.Question
internal fun ActivityCard.challenge(): Challenge {
    val (name, level, form) = id.split("-").takeLast(3)
    return ChallengeBank.get(Skill.valueOf(name), level.toInt(), form.toInt())
}

internal fun ProfileSession.answer(correct: Boolean = true) {
    val card = question.activity
    val id = if (card.multiple) 0 else (card.challenge().key + if (correct) 0 else 1) % 4
    send(ProfileEvent.Choose(id))
    send(SUBMIT)
}

internal class UnreliableStore : ProfileSessionStore {
    val memory = MemoryProfileStore()
    var failRead = false
    var failWrite = false
    var loseAck = false
    override fun read(): SessionRecord {
        if (failRead) throw IOException()
        return memory.read()
    }
    override fun replace(expectedRevision: Long, next: SessionRecord): Boolean {
        if (failWrite) throw IOException()
        val changed = memory.replace(expectedRevision, next)
        if (changed && loseAck) throw IOException()
        return changed
    }
}

class ProfileSessionTest {
    private val store = UnreliableStore()
    private fun open() = ProfileSession("primaria", store)
    private fun draft() = CheckpointCodec.decode(requireNotNull(store.read().draft))

    @Test fun rejectsOutOfPhaseInputAndDuplicateSubmissions() {
        val s = open()
        s.send(FINISH)
        assertEquals(ProfilePage.Welcome, s.page)
        s.send(START)
        s.send(ProfileEvent.Choose(-1))
        s.send(SUBMIT)
        assertTrue(s.question.chosen.isEmpty())
        s.send(ProfileEvent.Choose(1))
        s.send(ProfileEvent.Choose(0))
        s.send(SKIP)
        assertEquals(setOf(1, 0), s.question.chosen)
        val frame = s.frames.value
        s.send(frame, SUBMIT)
        s.send(frame, SUBMIT)
        s.send(frame, SKIP)
        s.send(SUBMIT)
        assertEquals(1, draft().responses.size)
        assertEquals(listOf(0, 1), draft().responses.single().selections)
        s.send(ProfileEvent.Choose(0))
        s.send(ProfileEvent.Choose(3))
        assertEquals(setOf(3), s.question.chosen)
        s.send(CLEAR)
        s.send(SKIP)
        assertTrue(draft().responses.last().selections.isEmpty())
    }

    @Test fun simultaneousTapsCommitOnlyOneAnswer() {
        val s = open()
        s.send(START)
        s.send(ProfileEvent.Choose(0))
        val captured = s.frames.value
        val ready = CountDownLatch(1)
        val workers = List(12) { thread { ready.await(); s.send(captured, SUBMIT) } }
        ready.countDown()
        workers.forEach { it.join() }
        assertEquals(2L, store.read().revision)
        assertEquals(1, s.question.activity.step)
        assertEquals(1, draft().responses.size)
    }

    @Test fun pauseKeepsSelectionInMemoryAndRecreationUsesOnlyConfirmedSteps() {
        val s = open()
        s.send(START)
        s.answer()
        s.send(ProfileEvent.Choose(1))
        val q = s.question
        s.send(PAUSE)
        assertEquals(ProfilePage.Pause(1, false), s.page)
        s.send(RESUME)
        assertEquals(q, s.question)
        val restored = open()
        assertEquals(ProfilePage.Pause(1, false), restored.page)
        restored.send(RESUME)
        assertEquals(q.activity, restored.question.activity)
        assertTrue(restored.question.chosen.isEmpty())
        restored.send(SKIP)
        s.send(SUBMIT)
        assertEquals(ProfilePage.Problem(Issue.CHANGED), s.page)
        s.send(RETRY)
        assertEquals(ProfilePage.Pause(2, false), s.page)
    }

    @Test fun lostAcknowledgementIsReconciledWithoutAppendingTwice() {
        val s = open()
        s.send(START)
        store.loseAck = true
        s.answer()
        assertEquals(ProfilePage.Problem(Issue.SAVE), s.page)
        assertEquals(1, draft().responses.size)
        s.send(RETRY)
        assertEquals(1, s.question.activity.step)
        assertEquals(2L, store.read().revision)
    }

    @Test fun unavailableReaderAndWriteFailureAreRetryable() {
        store.failRead = true
        val s = open()
        assertEquals(ProfilePage.Problem(Issue.READ), s.page)
        store.failRead = false
        s.send(RETRY)
        s.send(START)
        store.failWrite = true
        s.answer()
        assertEquals(ProfilePage.Problem(Issue.SAVE), s.page)
        assertTrue(draft().responses.isEmpty())
        s.send(RETRY)
        store.failWrite = false
        s.send(RETRY)
        assertEquals(1, draft().responses.size)
        assertEquals(1, s.question.activity.step)
    }

    @Test fun rejectsWrongVersionLevelAndPartialResultWithoutOverwriting() {
        val partial = CheckpointCodec.encode(ProfileCheckpoint("primaria"))
        for (bad in listOf(SessionRecord(draft = "P9|primaria|0|0"), SessionRecord(finished = partial),
            SessionRecord(previous = partial), SessionRecord(draft = "P1|otro|0|0"),
            SessionRecord(draft = "P1|primaria|1|0"), SessionRecord(draft = "P1|primaria|0|12"))) {
            val memory = MemoryProfileStore(bad)
            val s = ProfileSession("primaria", memory)
            s.send(START)
            s.send(RETRY)
            assertEquals(ProfilePage.Problem(Issue.INCOMPATIBLE), s.page)
            assertEquals(bad, memory.read())
        }
    }

    @Test fun separateScopesAndDetachInvalidateOldCallbacks() {
        val a = open()
        a.send(START)
        a.answer()
        val stale = a.frames.value
        val b = ProfileSession("primaria", MemoryProfileStore())
        a.detach()
        b.send(stale, START)
        a.send(stale, SKIP)
        assertEquals(ProfilePage.Closed, a.page)
        assertEquals(ProfilePage.Welcome, b.page)
        assertEquals(1, draft().responses.size)
        assertEquals(ProfilePage.Pause(1, false), open().page)
    }

    @Test fun confirmationProtectsThePreviousProfileAcrossRetakeCancelAndFailure() {
        val s = open()
        s.send(START)
        repeat(11) { s.answer() }
        assertEquals(ProfilePage.Finish(true, false), s.page)
        assertNull(store.read().finished)
        val resumed = open()
        assertEquals(ProfilePage.Pause(11, true), resumed.page)
        resumed.send(RESUME)
        resumed.send(FINISH)
        val original = requireNotNull(store.read().finished)
        assertNull((resumed.page as ProfilePage.Result).report.changes)
        resumed.send(REPEAT)
        resumed.answer()
        resumed.send(PAUSE)
        resumed.send(CANCEL)
        assertEquals(ProfilePage.Discard, resumed.page)
        resumed.send(DISCARD)
        assertNull(store.read().draft)
        assertEquals(original, store.read().finished)
        resumed.send(REPEAT)
        repeat(12) { resumed.answer(correct = it != 1) }
        assertEquals(ProfilePage.Finish(true, true), resumed.page)
        store.failWrite = true
        resumed.send(FINISH)
        assertEquals(original, store.read().finished)
        store.failWrite = false
        resumed.send(RETRY)
        assertEquals(original, store.read().previous)
        assertNull(store.read().draft)
        val report = (resumed.page as ProfilePage.Result).report
        assertNotNull(report.changes)
        assertEquals(6, report.sections.size)
        assertTrue(report.ideas.all { it.reason.isNotBlank() && it.source.isNotBlank() })
        assertEquals(resumed.page, open().page)
    }

    @Test fun preferencesOnlyCannotImplyPerformanceOrRevealSkippedSolutions() {
        val s = open()
        s.send(START)
        s.send(ProfileEvent.Choose(0))
        s.send(SUBMIT)
        repeat(10) { s.send(SKIP) }
        s.send(FINISH)
        val report = (s.page as ProfilePage.Result).report
        assertTrue(report.practice.isEmpty())
        assertEquals(7, report.sections.last().lines.size)
        assertEquals(listOf(Preference.VISUAL.description), report.sections.first().lines)
        assertTrue(report.ideas.isNotEmpty())
        assertTrue(report.ideas.all { it.source == "Actividad 1" })
    }

    @Test fun emptyRetakeCannotReplacePreviousEvidence() {
        val s = open()
        s.send(START)
        repeat(11) { s.answer() }
        s.send(FINISH)
        val original = s.page
        s.send(REPEAT)
        repeat(11) { s.send(SKIP) }
        assertEquals(ProfilePage.Finish(false, true), s.page)
        s.send(FINISH)
        assertEquals(original, s.page)
        assertNull(store.read().draft)
    }

    @Test fun emptyFinishedAttemptCannotReachResultOrBreakProjection() {
        val session = open()
        session.send(START)
        repeat(11) { session.send(SKIP) }
        val empty = requireNotNull(store.read().draft)
        val restored = ProfileSession("primaria", MemoryProfileStore(SessionRecord(12, finished = empty)))
        assertEquals(ProfilePage.Problem(Issue.INCOMPATIBLE), restored.page)
        assertNull(restored.confirmedOutput(restored.frames.value))
    }
}
