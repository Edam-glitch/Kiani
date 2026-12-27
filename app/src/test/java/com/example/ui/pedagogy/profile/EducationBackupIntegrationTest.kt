package com.example.ui.pedagogy.profile

import com.example.data.local.KianiEducationRepository
import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.EvaluationType
import com.example.data.sync.KianiAutoBackup
import com.example.data.sync.KianiRoomSyncStore
import com.example.data.sync.PortableBackup
import com.example.data.sync.PortableRecoveryKey
import com.example.data.sync.SyncVault
import com.example.domain.pedagogy.profile.LegacyDiagnostic
import com.example.ui.pedagogy.profile.ProfileEvent.Command.*
import java.nio.file.Files
import java.security.InvalidKeyException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class EducationBackupIntegrationTest {
    private fun ProfileRoomFixture.protect() = db.protectEducationWith(vault)
    private fun ProfileRoomFixture.installedStore() = RoomProfileStore.forInstallation(db) { active }
    private fun ProfileRoomFixture.backup() = KianiRoomSyncStore(db, vault)
    private fun ProfileRoomFixture.lease(owner: ProfileOwner) = ProfileLease(owner).also { active = it }

    @Test fun protectedRecoveryAfterReopenCreditsOnlyTheActiveProfileOnce() = runBlocking {
        ProfileRoomFixture().use { source ->
            source.protect()
            val repo = KianiEducationRepository(source.db)
            val id = repo.register("Estudiante", "secundaria")
            repo.addTopics(id, "Matematicas")
            repo.stagePractice(id, "unreadable", "fractions", EvaluationType.MINIJUEGO, 3, 3)
            repo.stagePractice(id, "valid", "fractions", EvaluationType.QUIZ_LECCION, 3, 3)
            val dao = source.db.records()
            val rows = dao.pendingPractices(id)
            assertEquals(2, rows.size)
            assertTrue(rows.all { it.payload.startsWith("edu1:") && !it.payload.contains("fractions") })
            val bad = rows.single { it.recordId == "unreadable" }
            assertEquals(1, dao.update(id, bad.category, bad.recordId, "edu1:incomplete", bad.revision))
            source.reopen()
            source.protect()
            val restored = KianiEducationRepository(source.db)
            assertEquals(id, restored.activeAccount())
            restored.protectPreviousProgress(id)
            assertTrue(runCatching { restored.recoverPractices("otro") }.isFailure)
            assertEquals(0L, restored.offlineWallet(id).balance)
            val reports = List(2) { async { restored.recoverPractices(id) } }.map { it.await() }
            assertEquals(1, reports.sumOf { it.recovered })
            assertTrue(reports.all { it.pending == 1 })
            assertEquals(75L, restored.offlineWallet(id).balance)
            assertEquals(1, restored.learning(id).second.size)
            assertEquals("unreadable", source.db.records().pendingPractices(id).single().recordId)
            assertTrue(source.db.records().get(id, "local_practice", "valid")!!.payload.startsWith("edu1:"))
        }
    }

    @Test fun androidRestoresProgressAndThreeP1SlotsWithADifferentLocalKey() = runBlocking {
        val transport = Files.createTempDirectory("kiani-education-backup").toFile()
        try {
            ProfileRoomFixture().use { source ->
                val repo = KianiEducationRepository(source.db)
                val id = repo.register("Estudiante", "secundaria")
                val owner = ProfileOwner(id, "student", "secundaria")
                // The old release wrote plaintext. The same real Room rows must survive migration.
                repo.addTopics(id, "Matematicas")
                repo.recordPractice(id, "quiz-a", "fractions", EvaluationType.QUIZ_LECCION, 3, 3)
                val before = repo.learning(id)
                assertTrue(source.db.records().get(id, "local_practice", "quiz-a")!!.payload.startsWith("{"))
                source.protect()
                repo.protectPreviousProgress(id)
                assertEquals(before, repo.learning(id))
                assertTrue(source.db.records().get(id, "local_practice", "quiz-a")!!.payload.startsWith("edu1:"))

                val lease = source.lease(owner)
                val session = ProfileSession(lease, source.installedStore()).settled().act(START)
                repeat(11) { session.answer(); session.settled() }
                session.act(FINISH).act(REPEAT)
                repeat(12) { turn -> session.answer(correct = turn != 1); session.settled() }
                session.act(FINISH).act(REPEAT)
                session.answer()
                session.settled().detach()
                val expected = source.installedStore().read(lease)
                assertNotNull(expected.previous)
                assertNotNull(expected.current)
                assertNotNull(expected.draft)

                val localCiphertext = source.db.records().snapshot(id).single { it.category == RoomProfileStore.CATEGORY }
                val raw = requireNotNull(source.backup().snapshotForBackup())
                assertFalse(raw.contains(localCiphertext.payload))
                assertFalse(raw.contains("edu1:"))
                assertFalse(raw.contains("education_protected"))
                assertFalse(source.backup().snapshot(id).contains("learningProfile"))

                val sender = KianiAutoBackup(transport, source.backup())
                assertTrue(sender.prepare())
                ProfileRoomFixture(17).use { target ->
                    target.protect()
                    KianiAutoBackup(transport, target.backup()).restoreIfPresent()
                    assertFalse(transport.resolve("backup/kiani-progress-v1.snapshot").exists())
                    assertEquals(id, target.backup().activeId())
                    assertEquals("Estudiante", KianiEducationRepository(target.db).dashboard(id).first.nickname)
                    assertEquals(before, KianiEducationRepository(target.db).learning(id))
                    assertEquals(expected, target.installedStore().read(target.lease(owner)))
                    val newCiphertext = target.db.records().get(id, localCiphertext.category, localCiphertext.recordId)
                    assertNotEquals(localCiphertext.payload, newCiphertext!!.payload)
                    target.reopen()
                    target.protect()
                    val resumed = ProfileSession(target.lease(owner), target.installedStore()).settled().act(RESUME)
                    assertEquals(1, resumed.question.activity.step)
                    resumed.detach()
                }

                val manualKey = PortableBackup.createKey()
                val file = PortableBackup.seal(manualKey, raw)
                assertFalse(file.toString(Charsets.US_ASCII).contains("learningProfile"))
                assertEquals(raw, PortableRecoveryKey.open(PortableRecoveryKey.seal(raw)))
                ProfileRoomFixture(23).use { manual ->
                    manual.protect()
                    assertEquals(id, manual.backup().restorePortable(PortableBackup.open(manualKey, file)))
                    assertEquals(expected, manual.installedStore().read(manual.lease(owner)))
                    assertEquals(id, manual.backup().restorePortable(raw))
                }
            }
        } finally {
            transport.deleteRecursively()
        }
    }

    @Test fun oldBackupsRecoverTheClassicAnalysisAndPendingAnswersEncrypted() = runBlocking {
        ProfileRoomFixture().use { source ->
            val repo = KianiEducationRepository(source.db)
            val id = repo.register("Estudiante", "secundaria")
            val question = (LegacyDiagnostic.resume("secundaria", emptyList()) as LegacyDiagnostic.State.Continue).question
            val option = question.options.first()
            val answer = DiagnosticAnswerRecord(0, question.categoryLabel, question.questionText, option.text,
                option.approachTag, option.correctForMiniTask)
            repo.saveDiagnostic(id, """{"explanation":"Resultado anterior"}""")
            repo.saveAnswers(id, listOf(answer))
            val old = source.backup().snapshot(id)
            source.protect()
            repo.protectPreviousProgress(id)
            assertEquals(listOf(answer), repo.loadAnswers(id))
            ProfileRoomFixture(19).use { target ->
                target.protect()
                assertEquals(id, target.backup().restorePortable(old))
                val restored = KianiEducationRepository(target.db)
                assertEquals("Resultado anterior", restored.dashboard(id).first.profileExplanation)
                assertEquals(listOf(answer), restored.loadAnswers(id))
                assertTrue(target.db.records().snapshot(id).filter { it.category == "diagnostic" }
                    .all { it.payload.startsWith("edu1:") })
                val lease = target.lease(ProfileOwner(id, "student", "secundaria"))
                assertEquals(ProfileDestination.CLASSIC, target.installedStore().destination(lease, true))
                val checkpoint = target.db.records().get(id, "diagnostic", "checkpoint")!!
                target.db.records().update(id, checkpoint.category, checkpoint.recordId, "{}", checkpoint.revision)
                assertTrue(runCatching { restored.saveAnswers(id, listOf(answer)) }.isFailure)
                assertEquals("{}", target.db.records().get(id, checkpoint.category, checkpoint.recordId)!!.payload)
            }
        }
    }

    @Test fun invalidProfilesAndUnavailableEncryptionRollBackEvenTheRegistration() = runBlocking {
        ProfileRoomFixture().use { source ->
            source.protect()
            val id = KianiEducationRepository(source.db).register("Estudiante", "secundaria")
            val owner = ProfileOwner(id, "student", "secundaria")
            val lease = source.lease(owner)
            source.installedStore().commit(lease, 0, initial(owner))
            val raw = requireNotNull(source.backup().snapshotForBackup())
            ProfileRoomFixture(27).use { target ->
                target.db.protectEducationWith(object : SyncVault {
                    override fun seal(localId: String, plaintext: String): String = throw InvalidKeyException()
                    override fun open(localId: String, ciphertext: String): String = throw InvalidKeyException()
                })
                val tampered = JSONObject(raw)
                tampered.getJSONObject("learningProfile").getJSONArray("entries")
                    .getJSONObject(0).put("grade", "decimo")
                for (candidate in listOf(tampered.toString(), raw)) {
                    assertTrue(runCatching { target.backup().restorePortable(candidate) }.isFailure)
                    assertNull(target.backup().activeId())
                    assertTrue(target.db.records().profileAccounts().isEmpty())
                    assertTrue(target.db.records().snapshot(id).isEmpty())
                }
            }
        }
    }

    @Test fun backupKeepsOlderGradesAndRejectsOtherAccountsAndPlaintextDowngrade() = runBlocking {
        ProfileRoomFixture().use { source ->
            source.protect()
            val repo = KianiEducationRepository(source.db)
            val id = repo.register("Estudiante", "secundaria")
            val first = ProfileOwner(id, "student", "secundaria")
            source.installedStore().commit(source.lease(first), 0, initial(first))
            repo.updateSettings(id, "Estudiante", "decimo", 2, 3.0)
            val second = first.copy(grade = "decimo")
            source.installedStore().commit(source.lease(second), 0, initial(second))
            repo.addTopics(id, "Matematicas")
            repo.protectPreviousProgress(id)
            val raw = requireNotNull(source.backup().snapshotForBackup())
            ProfileRoomFixture(31).use { target ->
                target.protect()
                val other = KianiEducationRepository(target.db).register("Otra cuenta", "primaria")
                assertTrue(runCatching { target.backup().restorePortable(raw) }.isFailure)
                assertEquals(other, target.backup().activeId())
            }
            ProfileRoomFixture(33).use { target ->
                target.protect()
                target.backup().restorePortable(raw)
                val restored = KianiEducationRepository(target.db)
                assertEquals(initial(second), target.installedStore().read(target.lease(second)))
                restored.updateSettings(id, "Estudiante", "secundaria", 2, 3.0)
                assertEquals(initial(first), target.installedStore().read(target.lease(first)))
                val record = target.db.records().snapshot(id).first { it.category == "local_topic" }
                assertEquals(1, target.db.records().update(id, record.category, record.recordId, "{}", record.revision))
                assertTrue(runCatching { restored.learning(id) }.isFailure)
            }
        }
    }
}
