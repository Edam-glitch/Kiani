package com.example.ui.pedagogy.profile

import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.profile.CheckpointCodec
import com.example.domain.pedagogy.profile.ProfileCheckpoint
import com.example.domain.pedagogy.profile.ProfileEngine
import com.example.domain.pedagogy.profile.SkillEvidence
import com.example.domain.pedagogy.profile.toConnectedAnalysis
import com.example.ui.pedagogy.profile.ProfileEvent.Command.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class ConnectedProfileStoreTest {
    @Test fun googleScopeUsesEncryptedP1WithoutCreatingIndependentIdentity() = runBlocking {
        ProfileRoomFixture().use { fixture ->
            withTimeout(30000) {
                var active: ProfileLease? = null
                var online = true
                var authorized = true
                val store = ConnectedProfileStore(fixture.db, fixture.protection, { active }, { online }, { authorized })
                val owner = ConnectedProfileStore.owner("qa_google_alice", "secundaria")
                val lease = ProfileLease(owner)
                active = lease
                val initial = ProfileSnapshot.from(owner, SessionRecord(1,
                    CheckpointCodec.encode(ProfileCheckpoint(owner.grade))))
                assertEquals(initial, store.commit(lease, 0, initial))
                val row = fixture.db.records().get(owner.account, ConnectedProfileStore.CATEGORY, owner.grade)
                assertNotNull(row)
                assertFalse(row!!.payload.contains("P1|"))
                assertNull(fixture.db.records().get("installation", "identity", "active"))
                val other = ProfileLease(ConnectedProfileStore.owner("qa_google_bob", "secundaria"))
                active = other
                assertEquals(AccessFailure.INACTIVE,
                    (runCatching { store.read(lease) }.exceptionOrNull() as? ProfileAccessException)?.failure)
                assertEquals(0L, store.read(other).revision)
                active = lease
                online = false
                assertEquals(AccessFailure.INACTIVE,
                    (runCatching { store.read(lease) }.exceptionOrNull() as? ProfileAccessException)?.failure)
                online = true
                authorized = false
                assertEquals(AccessFailure.INACTIVE,
                    (runCatching { store.read(lease) }.exceptionOrNull() as? ProfileAccessException)?.failure)
                authorized = true
                assertEquals(initial, store.read(lease))
            }
        }
    }

    @Test fun manualArchiveIsBoundToGoogleAccountAndLevelAndRestoresOnlyEmptyScope() = runBlocking {
        ProfileRoomFixture().use { fixture ->
            withTimeout(30000) {
                val owner = ConnectedProfileStore.owner("qa_archive_alice", "secundaria")
                val lease = ProfileLease(owner)
                val snapshot = ProfileSnapshot.from(owner, SessionRecord(1,
                    CheckpointCodec.encode(ProfileCheckpoint(owner.grade))))
                val raw = ConnectedProfileArchive.encode(snapshot)
                val key = com.example.data.sync.PortableRecoveryKey.seal(raw)
                val restoredRaw = com.example.data.sync.PortableRecoveryKey.open(key)
                assertEquals(snapshot, ConnectedProfileArchive.decode(owner, restoredRaw))
                assertTrue(runCatching { ConnectedProfileArchive.decode(
                    ConnectedProfileStore.owner("qa_archive_bob", owner.grade), restoredRaw) }.isFailure)
                assertTrue(runCatching { ConnectedProfileArchive.decode(
                    ConnectedProfileStore.owner("qa_archive_alice", "primaria"), restoredRaw) }.isFailure)
                val store = ConnectedProfileStore(fixture.db, fixture.protection, { lease }, { true }, { true })
                assertEquals(RestoreDecision.RESTORED, store.restore(lease, snapshot))
                assertEquals(RestoreDecision.UNCHANGED, store.restore(lease, snapshot))
                val otherRevision = ProfileSnapshot.from(owner, SessionRecord(2, snapshot.draft!!.checkpoint))
                assertEquals(RestoreDecision.CONFLICT, store.restore(lease, otherRevision))
                assertEquals(snapshot, store.read(lease))
            }
        }
    }

    @Test fun completedP1AndRetakeProjectRealEvidenceAndSurviveEncryptedRecovery() = runBlocking {
        ProfileRoomFixture(17).use { first ->
            ProfileRoomFixture(31).use { second ->
                withTimeout(30_000) {
                    val lease = ProfileLease(ConnectedProfileStore.owner("qa_connected_full", "secundaria"))
                    val source = ConnectedProfileStore(first.db, first.protection, { lease }, { true }, { true })
                    val session = ProfileSession(lease, source).settled().act(START)
                    repeat(11) { session.answer(); session.settled() }
                    session.act(FINISH)
                    val confirmed = requireNotNull(session.confirmedOutput(session.frames.value))
                    val projected = confirmed.toConnectedAnalysis()
                    val firstCheckpoint = source.read(lease).current!!.checkpoint
                    val checkpoint = CheckpointCodec.decode(firstCheckpoint)
                    assertEquals(11, checkpoint.responses.size)
                    // The 11 activities include preferences/habits, not just knowledge tasks.
                    // Compare exactly with evaluated tasks; never turn preferences into scores.
                    val evaluated = ProfileEngine.resume(checkpoint).profile.observations.mapNotNull { item ->
                        item.correct?.let { SkillEvidence(item.skill, item.concept, item.difficulty, it, item.step + 1) }
                    }
                    assertTrue("The actual journey provides evaluated skill evidence", evaluated.isNotEmpty())
                    assertEquals(evaluated, confirmed.evidence)
                    assertEquals(0L, projected.confidencePercent)
                    assertTrue(projected.explanation.contains("no un tipo fijo"))
                    assertTrue(projected.explanation.contains(
                        "${evaluated.count { it.resolved }} de ${evaluated.size} retos con respuesta evaluable"))
                    assertTrue(projected.approachScores.values.all { it in 0L..100L })
                    session.act(REPEAT)
                    var turns = 0
                    // The optional verification turn is adaptive, not always present.
                    // Drive the session until its actual finish; reject an early or endless route.
                    while (session.page is ProfilePage.Question) {
                        assertTrue("Retake exceeded maximum activity count", turns < ProfileEngine.MAX_STEPS)
                        session.answer(turns != 1)
                        session.settled()
                        turns++
                    }
                    assertTrue("Retake finished too early", turns in 11..ProfileEngine.MAX_STEPS)
                    assertEquals(ProfilePage.Finish(true, true), session.page)
                    session.act(FINISH)
                    val secondResult = requireNotNull(session.confirmedOutput(session.frames.value))
                    assertNotNull(secondResult.changes)
                    val image = source.read(lease)
                    assertEquals(firstCheckpoint, image.previous!!.checkpoint)
                    val retake = CheckpointCodec.decode(image.current!!.checkpoint)
                    assertEquals(turns, retake.responses.size)
                    assertNull(ProfileEngine.resume(retake).next)
                    assertNull(image.draft)
                    session.detach()
                    val archive = ConnectedProfileArchive.encode(image)
                    val key = com.example.data.sync.PortableRecoveryKey.seal(archive)
                    val decoded = ConnectedProfileArchive.decode(lease.owner,
                        com.example.data.sync.PortableRecoveryKey.open(key))
                    val destination = ConnectedProfileStore(second.db, second.protection, { lease }, { true }, { true })
                    assertEquals(RestoreDecision.RESTORED, destination.restore(lease, decoded))
                    val recovered = ProfileSession(lease, destination).settled()
                    val restoredResult = requireNotNull(recovered.confirmedOutput(recovered.frames.value))
                    assertEquals(secondResult.toConnectedAnalysis(), restoredResult.toConnectedAnalysis())
                    assertNotNull(restoredResult.changes)
                    assertEquals(image, destination.read(lease))
                    recovered.detach()
                }
            }
        }
    }

    @Test fun teacherConsumesOnlyConfirmedCurrentEvidenceOfTheAuthorizedAccountAndGrade() = runBlocking {
        ProfileRoomFixture().use { fixture ->
            withTimeout(30_000) {
                val lease = ProfileLease(ConnectedProfileStore.owner("qa_teacher", "secundaria"))
                var active = lease
                var online = true
                var consent = true
                val store = ConnectedProfileStore(fixture.db, fixture.protection, { active }, { online }, { consent })
                assertNull(store.recommendedMethod(lease, PracticeCourse.PERCENTAGE))
                val session = ProfileSession(lease, store).settled().act(START)
                var step = 0
                while (session.page is ProfilePage.Question) {
                    assertTrue(step < ProfileEngine.MAX_STEPS)
                    // The first mathematics challenge and its optional verification both fail.
                    session.answer(step != 2 && step != 11)
                    session.settled()
                    step++
                }
                assertEquals(12, step)
                assertEquals(ProfilePage.Finish(true, false), session.page)
                assertNull(store.recommendedMethod(lease, PracticeCourse.PERCENTAGE))
                session.act(FINISH)
                assertEquals(PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    store.recommendedMethod(lease, PracticeCourse.PERCENTAGE))
                assertEquals(PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    store.recommendedMethod(lease, PracticeCourse.EQUATIONS))
                session.act(REPEAT)
                session.answer()
                session.settled()
                assertEquals(PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    store.recommendedMethod(lease, PracticeCourse.PERCENTAGE))
                session.detach()
                online = false
                assertEquals(AccessFailure.INACTIVE, (runCatching {
                    store.recommendedMethod(lease, PracticeCourse.PERCENTAGE)
                }.exceptionOrNull() as? ProfileAccessException)?.failure)
                online = true
                consent = false
                assertEquals(AccessFailure.INACTIVE, (runCatching {
                    store.recommendedMethod(lease, PracticeCourse.PERCENTAGE)
                }.exceptionOrNull() as? ProfileAccessException)?.failure)
                consent = true
                active = ProfileLease(ConnectedProfileStore.owner("qa_teacher", "primaria"))
                assertNull(store.recommendedMethod(active, PracticeCourse.PERCENTAGE))
                active = ProfileLease(ConnectedProfileStore.owner("qa_teacher_other", "secundaria"))
                assertNull(store.recommendedMethod(active, PracticeCourse.PERCENTAGE))
            }
        }
    }

}
