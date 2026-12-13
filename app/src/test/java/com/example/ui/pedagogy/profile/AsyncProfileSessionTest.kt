package com.example.ui.pedagogy.profile

import com.example.domain.pedagogy.profile.CheckpointCodec
import com.example.ui.pedagogy.profile.ProfileEvent.Command.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

class AsyncProfileSessionTest {
    private val a = ProfileOwner("fiction-a", "profile", "primaria")
    private val b = a.copy(account = "fiction-b")
    private val db = SimulatedProfileStore()
    private val sessions = mutableListOf<ProfileSession>()
    private fun session(owner: ProfileOwner = a, lease: ProfileLease = db.open(owner)) =
        ProfileSession(lease, db).also { sessions.add(it) }
    private fun scenario(block: suspend CoroutineScope.() -> Unit) = runBlocking {
        try { withTimeout(15000, block) } finally { sessions.forEach { it.detach() } }
    }

    private suspend fun ProfileSession.ready(): ProfileSession {
        frames.first { it.page != ProfilePage.Loading && it.page != ProfilePage.Saving }
        return this
    }
    private suspend fun ProfileSession.act(command: ProfileEvent.Command) = apply { send(command); ready() }
    private suspend fun start() = session().ready().act(START)
    private suspend fun ProfileSession.completeRound() {
        repeat(11) { answer(); ready() }
        assertTrue(page is ProfilePage.Finish)
    }
    private fun draftSize() = CheckpointCodec.decode(db.inspect(a).draft!!.checkpoint).responses.size

    @Test fun loadingAndSavingDoNotAdvanceWithDuplicateEvents() = scenario {
        val read = OperationGate().also { db.beforeRead = it }
        val s = session()
        read.entered.await()
        assertEquals(ProfilePage.Loading, s.page)
        s.send(START)
        assertEquals(0, db.writes)
        read.release.complete(Unit)
        s.ready().act(START)
        s.send(ProfileEvent.Choose(0))
        val hold = OperationGate().also { db.beforeWrite = it }
        val frame = s.frames.value
        coroutineScope { repeat(12) { launch(Dispatchers.Default) { s.send(frame, SUBMIT) } } }
        hold.entered.await()
        assertEquals(ProfilePage.Saving, s.page)
        s.send(SKIP)
        s.send(RETRY)
        assertEquals(0, draftSize())
        hold.release.complete(Unit)
        s.ready()
        s.send(frame, SUBMIT)
        assertEquals(1, s.question.activity.step)
        assertEquals(2, db.writes)
    }

    @Test fun closeBeforeWriteReopensSameTurn() = scenario {
        val s = start()
        val gate = OperationGate().also { db.beforeWrite = it }
        s.answer()
        gate.entered.await()
        s.detach()
        gate.release.complete(Unit)
        gate.returned.await()
        val recovered = session().ready()
        assertEquals(ProfilePage.Pause(0, false), recovered.page)
        assertEquals(0, recovered.act(RESUME).question.activity.step)
        assertEquals(0, draftSize())
    }

    @Test fun closeAfterCommitBeforeCallbackReopensNextTurn() = scenario {
        val s = start()
        val gate = OperationGate().also { db.afterWrite = it }
        s.answer()
        gate.entered.await()
        assertEquals(ProfilePage.Saving, s.page)
        assertEquals(1, draftSize())
        s.detach()
        val resumed = session().ready().act(RESUME)
        gate.release.complete(Unit)
        gate.returned.await()
        assertEquals(ProfilePage.Closed, s.page)
        assertEquals(1, resumed.question.activity.step)
    }

    @Test fun finishInterruptedOnBothSidesOfTransaction() = scenario {
        val s = start()
        s.completeRound()
        val before = OperationGate().also { db.beforeWrite = it }
        s.send(FINISH)
        before.entered.await()
        s.detach()
        before.release.complete(Unit)
        before.returned.await()
        assertNull(db.inspect(a).current)
        assertEquals(StoredStage.AWAITING_CONFIRMATION, db.inspect(a).draft!!.binding.stage)
        val resumed = session().ready()
        assertEquals(ProfilePage.Pause(11, true), resumed.page)
        val after = OperationGate().also { db.afterWrite = it }
        resumed.act(RESUME).send(FINISH)
        after.entered.await()
        assertEquals(ProfilePage.Saving, resumed.page)
        resumed.detach()
        after.release.complete(Unit)
        after.returned.await()
        assertNull(db.inspect(a).draft)
        assertTrue(session().ready().page is ProfilePage.Result)
    }

    @Test fun lostReceiptIsReconciledExactlyOnce() = scenario {
        val s = start()
        db.lostReceipt = true
        s.answer()
        assertEquals(ProfilePage.Problem(Issue.SAVE), s.ready().page)
        assertEquals(1, draftSize())
        s.act(RETRY)
        assertEquals(1, s.question.activity.step)
        assertEquals(2, db.writes)
    }

    @Test fun staleWriterMustReloadTheWinnerAndNeverRollback() = scenario {
        val first = start()
        val second = session().ready().act(RESUME)
        val stale = db.inspect(a)
        first.answer()
        first.ready()
        second.act(SKIP)
        assertEquals(ProfilePage.Problem(Issue.CHANGED), second.page)
        db.substitute = stale
        assertEquals(ProfilePage.Problem(Issue.INCOMPATIBLE), second.act(RETRY).page)
        db.substitute = null
        assertEquals(ProfilePage.Pause(1, false), second.act(RETRY).page)
        assertEquals(2, db.writes)
        assertEquals(1, draftSize())
    }

    @Test fun identityMustStillBeActiveInsideCommitEvenAfterSwitchBack() = scenario {
        val lease = db.open(a)
        val s = session(lease = lease).ready().act(START)
        val gate = OperationGate().also { db.beforeWrite = it }
        s.answer()
        gate.entered.await()
        db.revoke(lease)
        val other = session(b).ready()
        val returned = session().ready()
        gate.release.complete(Unit)
        assertEquals(ProfilePage.Closed, s.ready().page)
        assertEquals(ProfilePage.Welcome, other.page)
        assertEquals(ProfilePage.Pause(0, false), returned.page)
        assertEquals(0, draftSize())
        assertNull(db.inspect(b).draft)
    }

    @Test fun lateReadAndWriteCannotLeakAcrossAccountsOrProfiles() = scenario {
        val s = start()
        val gate = OperationGate().also { db.afterWrite = it }
        s.answer()
        gate.entered.await()
        s.detach()
        val read = OperationGate().also { db.beforeRead = it }
        val reopening = session()
        read.entered.await()
        reopening.detach()
        read.release.complete(Unit)
        gate.release.complete(Unit)
        read.returned.await()
        gate.returned.await()
        for (owner in listOf(b, a.copy(profile = "other"), a.copy(grade = "otro"))) {
            val fresh = session(owner).ready()
            assertEquals(ProfilePage.Welcome, fresh.page)
            assertNull(db.inspect(owner).current)
            assertNull(db.inspect(owner).draft)
        }
        assertEquals(ProfilePage.Closed, s.page)
        assertEquals(ProfilePage.Closed, reopening.page)
    }

    @Test fun incompatibleCorruptAndCrossBoundRecordsStayUntouched() = scenario {
        start()
        val clean = db.inspect(a)
        val draft = clean.draft!!
        val key = draft.binding
        val badBindings = listOf(key.copy(owner = b), key.copy(revision = 0), key.copy(attempt = 1),
            key.copy(format = DiagnosticFormat.LEGACY), key.copy(presentation = "E2"),
            key.copy(stage = StoredStage.FINISHED), key.copy(slot = ProfileSlot.PREVIOUS))
        val variants = badBindings.map { clean.copy(draft = draft.copy(binding = it)) } + listOf(
            clean.copy(owner = b), clean.copy(current = draft), clean.copy(previous = draft),
            clean.copy(draft = draft.copy(checkpoint = "P1|primaria|0|1")),
            clean.copy(draft = draft.copy(checkpoint = "P2|primaria|0|0")))
        for (bad in variants) {
            db.substitute = bad
            val s = session().ready()
            assertEquals(ProfilePage.Problem(Issue.INCOMPATIBLE), s.page)
            s.send(START)
            assertEquals(clean, db.inspect(a))
        }
        assertFalse(clean.toString().contains(a.account))
        assertFalse(draft.toString().contains("P1"))
        assertFalse(key.toString().contains(a.profile))
    }

    @Test fun lockedKeyAndIntegrityRefusalNeverFallbackToEmpty() = scenario {
        val s = start()
        db.refusal = AccessFailure.LOCKED
        s.answer()
        assertEquals(ProfilePage.Problem(Issue.LOCKED), s.ready().page)
        assertEquals(0, draftSize())
        db.refusal = null
        s.act(RETRY)
        db.refusal = AccessFailure.INTEGRITY
        val denied = session().ready()
        assertEquals(ProfilePage.Problem(Issue.INCOMPATIBLE), denied.page)
        db.refusal = null
        assertEquals(ProfilePage.Pause(1, false), denied.act(RETRY).page)
    }

    @Test fun voluntaryCancellationAndFailedRetakePreserveConfirmedProfile() = scenario {
        val s = start()
        s.completeRound()
        s.act(FINISH)
        val initialFrame = s.frames.value
        assertNotNull(s.confirmedOutput(initialFrame))
        val first = db.inspect(a).current!!.checkpoint
        s.act(REPEAT)
        assertNull(s.confirmedOutput(initialFrame))
        assertNull(s.confirmedOutput(s.frames.value))
        s.answer()
        s.ready().detach()
        val resumed = session().ready().act(RESUME)
        assertEquals(1, resumed.question.activity.step)
        resumed.act(PAUSE).act(CANCEL).act(DISCARD)
        assertEquals(first, db.inspect(a).current!!.checkpoint)
        assertNull(db.inspect(a).draft)
        resumed.act(REPEAT).completeRound()
        db.writeError = true
        assertEquals(ProfilePage.Problem(Issue.SAVE), resumed.act(FINISH).page)
        assertEquals(first, db.inspect(a).current!!.checkpoint)
        assertNull(resumed.confirmedOutput(resumed.frames.value))
        db.writeError = false
        resumed.act(RETRY)
        assertEquals(first, db.inspect(a).previous!!.checkpoint)
        assertEquals(1, db.inspect(a).current!!.binding.attempt)
        assertNotNull(resumed.confirmedOutput(resumed.frames.value)?.changes)
        assertNotNull((resumed.page as ProfilePage.Result).report.changes)
        assertEquals(resumed.page, session().ready().page)
    }

    @Test fun retriesKeepOriginalSelectionUntilSuccessfulSave() = scenario {
        db.readError = true
        val s = session().ready()
        assertEquals(ProfilePage.Problem(Issue.READ), s.page)
        db.readError = false
        s.act(RETRY).act(START)
        db.writeError = true
        s.send(ProfileEvent.Choose(3))
        s.act(SUBMIT).act(RETRY)
        assertEquals(0, draftSize())
        db.writeError = false
        s.act(RETRY)
        assertEquals(listOf(3), CheckpointCodec.decode(db.inspect(a).draft!!.checkpoint).responses.single().selections)
    }
}
