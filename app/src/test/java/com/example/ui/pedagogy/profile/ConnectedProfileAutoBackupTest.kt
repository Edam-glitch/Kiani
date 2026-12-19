package com.example.ui.pedagogy.profile

import com.example.data.sync.ConnectedProfileAutoBackup
import com.example.domain.pedagogy.profile.CheckpointCodec
import com.example.domain.pedagogy.profile.ProfileCheckpoint
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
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
class ConnectedProfileAutoBackupTest {
    private fun initial(owner: ProfileOwner, revision: Long = 1) = ProfileSnapshot.from(owner,
        SessionRecord(revision, CheckpointCodec.encode(ProfileCheckpoint(owner.grade))))

    @Test fun transportRoundTripReencryptsAndRestoresOnlyVerifiedAccount() = runBlocking {
        ProfileRoomFixture(11).use { first ->
            ProfileRoomFixture(29).use { second ->
                withTimeout(30_000) {
                    val source = File(first.context.cacheDir, "p1-origin-" + UUID.randomUUID())
                    val target = File(second.context.cacheDir, "p1-target-" + UUID.randomUUID())
                    try {
                        val alice = ProfileLease(ConnectedProfileStore.owner("qa_auto_a", "secundaria"))
                        val bob = ProfileLease(ConnectedProfileStore.owner("qa_auto_b", "primaria"))
                        val active = AtomicReference<ProfileLease?>(alice)
                        val originStore = ConnectedProfileStore(first.db, first.protection, { active.get() }, { true }, { true })
                        val aliceSnapshot = initial(alice.owner)
                        val bobSnapshot = initial(bob.owner)
                        originStore.commit(alice, 0, aliceSnapshot)
                        active.set(bob)
                        originStore.commit(bob, 0, bobSnapshot)

                        val original = File(source, ConnectedProfileAutoBackup.PATH)
                        val transferred = File(target, ConnectedProfileAutoBackup.PATH)
                        val origin = ConnectedProfileAutoBackup(source, ConnectedProfileBackupRecords(first.db, first.protection))
                        origin.withStaging {
                            assertTrue(original.isFile)
                            check(transferred.parentFile!!.mkdirs())
                            original.copyTo(transferred)
                        }
                        assertFalse(original.exists())
                        val destinationRecords = ConnectedProfileBackupRecords(second.db, second.protection)
                        val destination = ConnectedProfileAutoBackup(target, destinationRecords)
                        assertTrue(destination.importStaged())
                        assertFalse(transferred.exists())
                        val pending = second.db.records().recordsOfCategory(ConnectedProfileBackupRecords.PENDING)
                        assertEquals(2, pending.size)
                        assertTrue(pending.all { !it.payload.contains("P1|") })
                        assertTrue(second.db.records().recordsOfCategory(ConnectedProfileStore.CATEGORY).isEmpty())

                        var consent = false
                        active.set(alice)
                        val restored = ConnectedProfileStore(second.db, second.protection, { active.get() }, { true }, { consent })
                        assertEquals(AccessFailure.INACTIVE,
                            (runCatching { restored.restorePending(alice) }.exceptionOrNull() as? ProfileAccessException)?.failure)
                        consent = true
                        assertEquals(AutomaticProfileRestore.RESTORED, restored.restorePending(alice))
                        assertEquals(aliceSnapshot, restored.read(alice))
                        assertEquals(AutomaticProfileRestore.NONE, restored.restorePending(alice))
                        assertEquals(1, second.db.records().recordsOfCategory(ConnectedProfileBackupRecords.PENDING).size)
                        active.set(bob)
                        assertEquals(AutomaticProfileRestore.RESTORED, restored.restorePending(bob))
                        assertEquals(bobSnapshot, restored.read(bob))
                        assertNull(second.db.records().get("installation", "identity", "active"))
                    } finally {
                        source.deleteRecursively()
                        target.deleteRecursively()
                    }
                }
            }
        }
    }

    @Test fun automaticRestorePreservesBothVersionsWhenCurrentScopeDiffers() = runBlocking {
        ProfileRoomFixture().use { fixture ->
            withTimeout(30_000) {
                val lease = ProfileLease(ConnectedProfileStore.owner("qa_auto_conflict", "secundaria"))
                val records = ConnectedProfileBackupRecords(fixture.db, fixture.protection)
                val store = ConnectedProfileStore(fixture.db, fixture.protection, { lease }, { true }, { true })
                val current = initial(lease.owner)
                val incoming = initial(lease.owner, 2)
                store.commit(lease, 0, current)
                records.stage(listOf(incoming))
                assertEquals(AutomaticProfileRestore.CONFLICT, store.restorePending(lease))
                assertEquals(current, store.read(lease))
                assertEquals(setOf(current, incoming), records.snapshotsForTransport().toSet())
                assertEquals(1, fixture.db.records().recordsOfCategory(ConnectedProfileBackupRecords.PENDING).size)
                val summary = store.pendingArchives(lease).single()
                assertEquals(incoming.revision, summary.revision)
                assertTrue(summary.hasDraft)
                assertFalse(summary.hasResult)
                assertEquals(incoming, store.readPendingArchive(lease, summary.id))
                val foreign = ProfileLease(ConnectedProfileStore.owner("qa_auto_foreign", lease.owner.grade))
                val foreignStore = ConnectedProfileStore(fixture.db, fixture.protection, { foreign }, { true }, { true })
                assertTrue(foreignStore.pendingArchives(foreign).isEmpty())
                assertNull(foreignStore.readPendingArchive(foreign, summary.id))
                assertEquals(current, store.read(lease))
                assertEquals(setOf(current, incoming), records.snapshotsForTransport().toSet())
            }
        }
    }

    @Test fun damagedTransportIsNotImportedOrDeleted() = runBlocking {
        ProfileRoomFixture().use { fixture ->
            withTimeout(30_000) {
                val target = File(fixture.context.cacheDir, "p1-corrupt-" + UUID.randomUUID())
                try {
                    val file = File(target, ConnectedProfileAutoBackup.PATH)
                    check(file.parentFile!!.mkdirs())
                    file.writeText("KIANI-P1-AUTO1\ninvalid\n{}")
                    val transport = ConnectedProfileAutoBackup(target, ConnectedProfileBackupRecords(fixture.db, fixture.protection))
                    assertTrue(runCatching { transport.importStaged() }.isFailure)
                    assertTrue(file.isFile)
                    assertTrue(fixture.db.records().recordsOfCategory(ConnectedProfileBackupRecords.PENDING).isEmpty())
                } finally { target.deleteRecursively() }
            }
        }
    }
}
