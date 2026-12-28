package com.example.ui.pedagogy.profile

import com.example.data.local.KianiEducationRepository
import com.example.data.local.KianiRecord
import com.example.data.repository.VerifiedPracticeEvidence
import com.example.domain.pedagogy.kaleSnapshot
import com.example.domain.pedagogy.KaleMediaPlanner
import com.example.domain.pedagogy.KaleSessionPolicy
import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.sync.KianiRoomSyncStore
import com.example.domain.pedagogy.profile.*
import com.example.ui.pedagogy.profile.ProfileDestination.*
import com.example.ui.pedagogy.profile.ProfileEvent.Command.*
import java.io.IOException
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.KaleMediaMode
import com.example.domain.pedagogy.KaleVerifiedPractice
import com.example.domain.pedagogy.KaleMethod
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class RoomProfileStoreTest {
    private fun checkRoom(block: suspend ProfileRoomFixture.() -> Unit) = runBlocking {
        ProfileRoomFixture().use { fixture -> withTimeout(30000) { fixture.block() } }
    }

    private suspend fun rejected(reason: AccessFailure, block: suspend () -> Unit) {
        val failure = runCatching { block() }.exceptionOrNull()
        assertEquals(reason, (failure as? ProfileAccessException)?.failure)
    }

    @Test fun privateTeacherUsesOnlyConfirmedActiveGradeWithoutClassicTest() = checkRoom {
        val lease = useOwner(exampleOwner)
        val room = store()
        val session = ProfileSession(lease, room).settled().act(START)
        repeat(12) { step ->
            session.answer(step != 2 && step != 11)
            session.settled()
        }
        assertNull(room.read(lease).confirmedMethod(PracticeCourse.PERCENTAGE))
        assertNull(room.read(lease).confirmedAdvice(PracticeCourse.WATER))
        session.act(FINISH)
        session.detach()
        // Recreate the database before the first lesson to exclude in-memory advice.
        reopen()
        useOwner(exampleOwner)
        assertFalse(KianiEducationRepository(db).dashboard(exampleOwner.account).first.testCompleted)
        val navigation = ProfileNavigation(CoroutineScope(currentCoroutineContext()), db, protection)
        navigation.open(exampleOwner, enableNew = true)
        assertEquals(ProfileRoute.Home, navigation.route.first { it != ProfileRoute.Checking })
        assertEquals(PedagogicalStrategy.APRENDIZAJE_DOMINIO.key,
            navigation.recommendedMethodKey(exampleOwner, "percent"))
        val course = PracticeCourse.PERCENTAGE
        val firstPractice = KaleVerifiedPractice.forConfirmedProfile(
            course, exampleOwner.account, emptyList(), navigation.recommendedAdvice(exampleOwner, course.id)
        )
        assertEquals(0, firstPractice.attemptCount)
        val method = KaleMethod.fromStrategy(firstPractice.strategy, course, false)
        assertEquals(KaleMethod.DOMINIO, method)
        val plan = KaleSessionPolicy.plan(method)
        assertEquals(course.next(false), plan.followUp(course, false))
        assertEquals(course.next(true), plan.followUp(course, true))
        assertFalse(plan.followUp(course, false) == plan.followUp(course, true))

        val water = PracticeCourse.WATER
        val science = KaleVerifiedPractice.forConfirmedProfile(
            water, exampleOwner.account, emptyList(), navigation.recommendedAdvice(exampleOwner, water.id)
        )
        assertEquals(0, science.attemptCount)
        assertEquals(KaleMediaMode.MANGA, science.preferredMedia)
        for (available in listOf(true, false)) {
            val teaching = KaleMethod.fromStrategy(science.strategy, water, available)
            val media = KaleMediaPlanner.plan(water, teaching, available, science.preferredMedia)
            assertEquals(available, media.primary == KaleMediaMode.MANGA)
        }
        assertEquals(KaleMediaMode.MANGA, navigation.recommendedAdvice(exampleOwner, "water")?.media)
        assertNull(navigation.recommendedAdvice(otherOwner, "water"))
        assertNull(navigation.recommendedAdvice(exampleOwner.copy(grade = "primaria"), "water"))
        assertNull(navigation.recommendedMethodKey(exampleOwner.copy(grade = "primaria"), "percent"))
        assertNull(navigation.recommendedMethodKey(otherOwner, "percent"))
        assertNull(navigation.recommendedMethodKey(exampleOwner, "unknown"))
        navigation.clear()
        assertNull(navigation.recommendedMethodKey(exampleOwner, "percent"))
    }

    @Test fun separateFilesAreNotRequiredToIsolateAccountsProfilesAndGrades() = checkRoom {
        val first = useOwner(exampleOwner)
        val store = store()
        val session = ProfileSession(first, store).settled().act(START)
        session.answer()
        session.settled().act(SKIP)
        session.detach()
        val original = store.read(first)
        val raw = db.records().snapshot(first.owner.account).single { it.category == RoomProfileStore.CATEGORY }
        assertFalse(raw.payload.contains("P1|"))
        assertEquals(3L, raw.revision)
        val sibling = useOwner(exampleOwner.copy(profile = "sibling"))
        assertNull(store.read(sibling).draft)
        store.commit(sibling, 0, initial(sibling.owner))
        val second = useOwner(otherOwner)
        rejected(AccessFailure.INACTIVE) { store.read(first) }
        assertNull(store.read(second).draft)
        store.commit(second, 0, initial(second.owner))
        val wrong = ProfileLease(otherOwner.copy(grade = "decimo"))
        active = wrong
        rejected(AccessFailure.INACTIVE) { store.read(wrong) }
        reopen()
        val fresh = store()
        assertEquals(original, fresh.read(useOwner(exampleOwner)))
        assertEquals(initial(otherOwner), fresh.read(useOwner(otherOwner)))
        assertEquals(initial(sibling.owner), fresh.read(useOwner(sibling.owner)))
    }

    @Test fun savedPracticeAndVoiceSurviveDatabaseCloseAndRetry() = checkRoom {
        val lease = useOwner(exampleOwner)
        val session = ProfileSession(lease, store()).settled().act(START)
        session.send(ProfileEvent.Choose(2))
        session.send(SUBMIT)
        session.settled()
        while (session.page is ProfilePage.Question) {
            session.answer()
            session.settled()
        }
        assertTrue(session.page is ProfilePage.Finish)
        session.act(FINISH)
        session.detach()

        val owner = exampleOwner.account
        val course = PracticeCourse.PERCENTAGE
        val attempt = VerifiedPracticeEvidence(course, KaleMethod.DOMINIO, 3, 3,
            "00000000-0000-4000-8000-000000000003")
        KianiEducationRepository(db).recordVerified(owner, attempt)
        reopen()
        val activeLease = useOwner(exampleOwner)
        val restored = store().read(activeLease)
        val repository = KianiEducationRepository(db)
        val evidence = repository.learning(owner).second.map { it.kaleSnapshot() }
        assertEquals(3L, evidence.single().correct)
        val decision = KaleVerifiedPractice.forConfirmedProfile(ownerId = owner, course = course,
            evaluations = evidence, advice = restored.confirmedAdvice(course))
        assertEquals(1, decision.attemptCount)
        assertEquals(PedagogicalStrategy.REPETICION_ESPACIADA, decision.strategy)
        val method = KaleMethod.fromStrategy(decision.strategy, course, false)
        assertEquals(KaleMediaMode.VOICE,
            KaleMediaPlanner.plan(course, method, false, decision.preferredMedia).primary)
        repository.recordVerified(owner, attempt)
        assertEquals(evidence, repository.learning(owner).second.map { it.kaleSnapshot() })
    }

    @Test fun confirmedProfileAndUnfinishedRetakeSurviveMultipleReopens() = checkRoom {
        val lease = useOwner(exampleOwner)
        val s = ProfileSession(lease, store()).settled().act(START)
        repeat(11) { s.answer(); s.settled() }
        assertEquals(ProfilePage.Finish(true, false), s.page)
        s.detach()
        reopen()
        val again = useOwner(exampleOwner)
        val r = ProfileSession(again, store()).settled()
        assertEquals(ProfilePage.Pause(11, true), r.page)
        r.act(RESUME).act(FINISH)
        val confirmed = store().read(again).current!!.checkpoint
        assertEquals(HOME, store().destination(again))
        assertEquals(P1_E1, store().destination(again, enableNew = true, retake = true))
        r.act(REPEAT)
        r.send(ProfileEvent.Choose(2)) // Escuchar una explicación
        r.send(SUBMIT)
        r.settled().detach()
        reopen()
        val third = useOwner(exampleOwner)
        val pending = store().read(third)
        assertNotNull(pending.draft)
        assertEquals(KaleMediaMode.MANGA, pending.confirmedAdvice(PracticeCourse.WATER)?.media)
        val next = ProfileSession(third, store()).settled().act(RESUME)
        assertEquals(1, next.question.activity.step)
        repeat(11) { next.answer(it != 0); next.settled() }
        next.act(FINISH)
        assertNotNull(next.confirmedOutput(next.frames.value)?.changes)
        next.detach()
        reopen()
        val image = store().read(useOwner(exampleOwner))
        assertEquals(KaleMediaMode.VOICE, image.confirmedAdvice(PracticeCourse.WATER)?.media)
        assertEquals(confirmed, image.previous!!.checkpoint)
        assertEquals(1, image.current!!.binding.attempt)
        assertNull(image.draft)
        assertFalse(KianiEducationRepository(db).dashboard(exampleOwner.account).first.testCompleted)
    }

    @Test fun failedFinishKeepsDraftPrivateUntilConfirmed() = interruptedFinish(false)

    @Test fun lostFinishReceiptRestoresKaleWithoutRepeatingDiagnosis() = interruptedFinish(true)

    @Test fun failedRetakeKeepsPreviousAdviceUntilConfirmed() =
        interruptedFinish(committed = false, retake = true)

    @Test fun lostRetakeReceiptActivatesNewAdviceOnlyOnce() =
        interruptedFinish(committed = true, retake = true)

    private fun interruptedFinish(committed: Boolean, retake: Boolean = false) = checkRoom {
        val lease = useOwner(exampleOwner)
        val room = store()
        val interrupted = object : AsyncProfileStore by room {
            override suspend fun commit(
                lease: ProfileLease, expectedRevision: Long, next: ProfileSnapshot
            ): ProfileSnapshot {
                if (next.current == null || next.draft != null || (retake && next.previous == null)) return room.commit(lease, expectedRevision, next)
                if (committed) room.commit(lease, expectedRevision, next)
                throw IOException()
            }
        }
        val session = ProfileSession(lease, interrupted).settled().act(START)
        if (retake) {
            repeat(11) { session.answer(); session.settled() }
            session.act(FINISH).act(REPEAT)
            session.send(ProfileEvent.Choose(2))
            session.act(SUBMIT)
            repeat(11) { session.answer(it != 0); session.settled() }
        } else {
            repeat(12) { step ->
                session.answer(step != 2 && step != 11)
                session.settled()
            }
        }
        val draft = room.read(lease)
        assertEquals(ProfilePage.Problem(Issue.SAVE), session.act(FINISH).page)
        session.detach()
        reopen()
        val fresh = useOwner(exampleOwner)
        val restored = store()
        val course = PracticeCourse.PERCENTAGE
        if (!committed) {
            val pending = restored.read(fresh)
            assertEquals(draft, pending)
            if (retake) {
                assertEquals(KaleMediaMode.MANGA, pending.confirmedAdvice(PracticeCourse.WATER)?.media)
                assertNull(pending.previous)
            } else {
                assertNull(pending.confirmedAdvice(course))
                assertNull(pending.confirmedAdvice(PracticeCourse.WATER))
            }
            val retry = ProfileSession(fresh, restored).settled()
            assertEquals(ProfilePage.Pause(12, true), retry.page)
            retry.act(RESUME).act(FINISH).detach()
        }
        val result = restored.read(fresh)
        assertEquals(draft.revision + 1, result.revision)
        assertEquals(draft.draft!!.checkpoint, result.current!!.checkpoint)
        assertEquals(draft.current?.checkpoint, result.previous?.checkpoint)
        assertEquals(if (retake) 1 else 0, result.current!!.binding.attempt)
        assertNull(result.draft)
        reopen()
        val navigation = ProfileNavigation(CoroutineScope(currentCoroutineContext()), db, protection)
        try {
            navigation.open(exampleOwner, enableNew = true)
            assertEquals(ProfileRoute.Home, navigation.route.first { it != ProfileRoute.Checking })
            val practice = KaleVerifiedPractice.forConfirmedProfile(
                course, exampleOwner.account, emptyList(), navigation.recommendedAdvice(exampleOwner, course.id)
            )
            assertEquals(0, practice.attemptCount)
            if (!retake) assertEquals(KaleMethod.DOMINIO, KaleMethod.fromStrategy(practice.strategy, course, false))
            assertEquals(if (retake) KaleMediaMode.VOICE else KaleMediaMode.MANGA, navigation.recommendedAdvice(exampleOwner, "water")?.media)
        } finally {
            navigation.clear()
        }
    }

    @Test fun reopenAfterFailedWriteRepeatsOnlyUnsavedQuestion() = interruptedAnswer(false)

    @Test fun reopenAfterLostReceiptSkipsAlreadySavedQuestion() = interruptedAnswer(true)

    private fun interruptedAnswer(commitBeforeFailure: Boolean) = checkRoom {
        val lease = useOwner(exampleOwner)
        val actual = store()
        val interrupted = object : AsyncProfileStore by actual {
            override suspend fun commit(
                lease: ProfileLease, expectedRevision: Long, next: ProfileSnapshot
            ): ProfileSnapshot {
                if (next.revision != 3L) return actual.commit(lease, expectedRevision, next)
                if (commitBeforeFailure) actual.commit(lease, expectedRevision, next)
                throw IOException()
            }
        }
        val session = ProfileSession(lease, interrupted).settled().act(START)
        session.answer()
        session.settled()
        val second = session.question.activity.id
        session.answer()
        assertEquals(ProfilePage.Problem(Issue.SAVE), session.settled().page)
        session.detach()

        reopen()
        val fresh = useOwner(exampleOwner)
        val resumed = ProfileSession(fresh, store()).settled()
        val count = if (commitBeforeFailure) 2 else 1
        assertEquals(ProfilePage.Pause(count, false), resumed.page)
        resumed.act(RESUME)
        assertEquals(count, resumed.question.activity.step)
        if (!commitBeforeFailure) {
            assertEquals(second, resumed.question.activity.id)
            resumed.answer()
            resumed.settled()
        }
        assertEquals(2, resumed.question.activity.step)
        val saved = store().read(fresh)
        assertEquals(3L, saved.revision)
        assertEquals(2, CheckpointCodec.decode(saved.draft!!.checkpoint).responses.size)
        resumed.detach()
        reopen()
        assertEquals(saved, store().read(useOwner(exampleOwner)))
    }

    @Test fun lostCommitReceiptCannotAppendTwiceOrReplaceTheConfirmedPrefix() = checkRoom {
        val lease = useOwner(exampleOwner)
        val actual = store()
        var lost = false
        val wrapped = object : AsyncProfileStore by actual {
            override suspend fun commit(
                lease: ProfileLease, expectedRevision: Long, next: ProfileSnapshot
            ): ProfileSnapshot {
                val saved = actual.commit(lease, expectedRevision, next)
                if (!lost && next.revision == 2L) {
                    lost = true
                    throw IOException()
                }
                return saved
            }
        }
        val session = ProfileSession(lease, wrapped).settled().act(START)
        session.answer()
        assertEquals(ProfilePage.Problem(Issue.SAVE), session.settled().page)
        assertEquals(1, session.act(RETRY).question.activity.step)
        val confirmed = actual.read(lease)
        assertEquals(2L, confirmed.revision)
        val reset = ProfileSnapshot.from(exampleOwner, SessionRecord(3, initial(exampleOwner).draft!!.checkpoint))
        rejected(AccessFailure.INTEGRITY) { actual.commit(lease, 2, reset) }
        assertEquals(confirmed, actual.read(lease))
        session.detach()
    }

    @Test fun actualConcurrentWritersReconcileOneCommittedTurn() = checkRoom {
        val lease = useOwner(exampleOwner)
        val dbStore = store()
        val a = ProfileSession(lease, dbStore).settled().act(START)
        val b = ProfileSession(lease, store()).settled().act(RESUME)
        coroutineScope {
            launch(Dispatchers.Default) { a.answer(); a.settled() }
            launch(Dispatchers.Default) { b.act(SKIP) }
        }
        assertEquals(1, listOf(a, b).count { it.page == ProfilePage.Problem(Issue.CHANGED) })
        assertEquals(1, listOf(a, b).count { it.page is ProfilePage.Question })
        val result = dbStore.read(lease)
        assertEquals(2L, result.revision)
        assertEquals(1, CheckpointCodec.decode(result.draft!!.checkpoint).responses.size)
        a.detach()
        b.detach()
    }

    @Test fun revokedLeaseAfterInsertRollsBackInsideRoom() = checkRoom {
        val lease = useOwner(exampleOwner)
        val injected = object : SnapshotProtection by protection {
            override suspend fun open(owner: ProfileOwner, revision: Long, ciphertext: ByteArray): ProfileSnapshot {
                val verified = protection.open(owner, revision, ciphertext)
                active = ProfileLease(otherOwner)
                return verified
            }
        }
        rejected(AccessFailure.INACTIVE) { store(injected).commit(lease, 0, initial(exampleOwner)) }
        reopen()
        assertEquals(0L, store().read(useOwner(exampleOwner)).revision)
        assertNull(store().read(useOwner(otherOwner)).draft)
    }

    @Test fun modifiedCiphertextAndCopiedRowsCannotBeReadOrReplaced() = checkRoom {
        val lease = useOwner(exampleOwner)
        store().commit(lease, 0, initial(exampleOwner))
        val row = db.records().snapshot(exampleOwner.account).single { it.category == RoomProfileStore.CATEGORY }
        val other = useOwner(otherOwner)
        db.records().insert(row.copy(accountId = otherOwner.account))
        rejected(AccessFailure.INTEGRITY) { store().read(other) }
        assertEquals(HOLD, store().destination(other, true))
        val owner = useOwner(exampleOwner)
        val replacement = row.payload.replaceRange(0, 1, if (row.payload.startsWith("A")) "B" else "A")
        db.records().update(row.accountId, row.category, row.recordId, replacement, row.revision)
        rejected(AccessFailure.INTEGRITY) { store().commit(owner, 0, initial(owner.owner)) }
        assertEquals(replacement, db.records().get(row.accountId, row.category, row.recordId)!!.payload)
    }

    @Test fun realClassicCheckpointAndAnalysisKeepTheirOriginalMeaning() = checkRoom {
        val lease = useOwner(exampleOwner)
        val store = store()
        val id = lease.owner.account
        val repo = KianiEducationRepository(db)
        val question = (LegacyDiagnostic.resume("secundaria", emptyList()) as LegacyDiagnostic.State.Continue).question
        val option = question.options.first()
        val answer = DiagnosticAnswerRecord(0, question.categoryLabel, question.questionText, option.text,
            option.approachTag, option.correctForMiniTask)
        repo.saveAnswers(id, listOf(answer))
        assertEquals(CLASSIC, store.destination(lease, true))
        rejected(AccessFailure.INTEGRITY) { store.commit(lease, 0, initial(lease.owner)) }
        assertEquals(listOf(answer), repo.loadAnswers(id))
        repo.saveAnswers(id, emptyList())
        repo.saveDiagnostic(id, """{"explanation":"Resultado anterior"}""")
        val before = db.records().snapshot(id).toSet()
        assertEquals(HOME, store.destination(lease, true))
        val s = ProfileSession(lease, store).settled().act(START)
        repeat(11) { s.answer(); s.settled() }
        s.act(FINISH).detach()
        assertEquals(before, db.records().snapshot(id).filter { it.category != RoomProfileStore.CATEGORY }.toSet())
        assertTrue(repo.dashboard(id).first.testCompleted)
        assertEquals("Resultado anterior", repo.dashboard(id).first.profileExplanation)
        db.records().delete(id, "diagnostic", "analysis")
        assertEquals(HOLD, store.destination(lease, true))
    }

    @Test fun optionalTransferRebindsToNewLocalVaultWithoutChangingPrimeBackup() = checkRoom {
        val lease = useOwner(exampleOwner)
        val portable = VaultProfileProtection(ProfileRoomFixture.TestVault(37), VaultProfileProtection.Purpose.TRANSFER)
        val origin = KianiRoomSyncStore(db, vault)
        val original = origin.snapshot(exampleOwner.account)
        val store = store()
        assertNull(store.prepareBackup(lease, portable))
        val session = ProfileSession(lease, store).settled().act(START)
        while (session.page is ProfilePage.Question) {
            session.answer()
            session.settled()
        }
        assertTrue(session.page is ProfilePage.Finish)
        session.act(FINISH).act(REPEAT).act(SKIP).detach()
        val expected = store.read(lease)
        val archive = store.prepareBackup(lease, portable)!!
        assertEquals(original, origin.snapshot(exampleOwner.account))
        assertFalse(original.contains(RoomProfileStore.CATEGORY))
        ProfileRoomFixture(29).use { target ->
            val classic = KianiRoomSyncStore(target.db, target.vault)
            assertEquals(exampleOwner.account, classic.restorePortable(original))
            val imported = target.useOwner(exampleOwner)
            val local = target.store()
            val tampered = archive.bytes().also { it[0] = (it[0].toInt() xor 1).toByte() }
            rejected(AccessFailure.INTEGRITY) {
                local.restoreBackup(imported, ProfileArchive(archive.revision, tampered), portable)
            }
            rejected(AccessFailure.INTEGRITY) { local.restoreBackup(imported, archive, target.protection) }
            assertEquals(0L, local.read(imported).revision)
            assertEquals(RestoreDecision.RESTORED, local.restoreBackup(imported, archive, portable))
            assertEquals(RestoreDecision.UNCHANGED, local.restoreBackup(imported, archive, portable))
            target.reopen()
            val next = target.useOwner(exampleOwner)
            assertEquals(expected, target.store().read(next))
            val resumed = ProfileSession(next, target.store()).settled().act(RESUME)
            resumed.act(SKIP).detach()
            assertEquals(RestoreDecision.CONFLICT, target.store().restoreBackup(next, archive, portable))
            assertEquals(expected.revision + 1, target.store().read(next).revision)
            val foreign = target.useOwner(otherOwner)
            rejected(AccessFailure.INTEGRITY) { target.store().restoreBackup(foreign, archive, portable) }
            assertNull(target.store().read(foreign).draft)
        }
    }
}
