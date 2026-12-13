package com.example.ui.pedagogy.profile

import androidx.room.withTransaction
import com.example.data.sync.KianiRoomSyncStore
import com.example.ui.pedagogy.profile.ProfileEvent.Command.*
import kotlinx.coroutines.runBlocking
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
class NativeProfileSectionTest {
    private val transfer = VaultProfileProtection(ProfileRoomFixture.TestVault(77),
        VaultProfileProtection.Purpose.TRANSFER)
    private fun ProfileRoomFixture.bridge() = NativeProfileSection(db, protection, transfer) { active }

    /** Logical v2 fixture only. Neither the backup agent nor device transport runs in this suite. */
    private suspend fun ProfileRoomFixture.sample(): String {
        val lease = useOwner(exampleOwner)
        val session = ProfileSession(lease, store()).settled().act(START)
        session.answer()
        session.settled().detach()
        return db.withTransaction {
            val legacy = KianiRoomSyncStore(db, vault).snapshot(exampleOwner.account)
            val body = JSONObject(legacy).put("version", 2).put("practice", JSONObject()).toString()
            bridge().prepare(lease, body).also { withSection ->
                val parsed = JSONObject(withSection)
                assertNotNull(parsed.remove(NativeProfileSection.FIELD))
                assertEquals(body, parsed.toString())
                assertFalse(withSection.contains("P1|"))
                assertFalse(withSection.contains(RoomProfileStore.CATEGORY))
            }
        }
    }

    @Test fun logicalV2RestoresOnlyToEmptyRoomAndResumesAfterReopen() = runBlocking {
        ProfileRoomFixture().use { source ->
            val logical = source.sample()
            val owner = ProfileLease(exampleOwner)
            ProfileRoomFixture(44).use { target ->
                val bridge = target.bridge()
                val decision = bridge.restoreIfPresent(owner, logical) {
                    target.useOwner(exampleOwner)
                    target.active = owner
                }
                assertEquals(RestoreDecision.RESTORED, decision)
                target.reopen()
                val restored = target.useOwner(exampleOwner)
                val session = ProfileSession(restored, target.store()).settled()
                assertEquals(ProfilePage.Pause(1, false), session.page)
                session.detach()
                assertEquals(RestoreDecision.CONFLICT,
                    target.bridge().restoreIfPresent(restored, logical) { fail("Occupied") })
                assertEquals(source.store().read(source.active!!), target.store().read(restored))
            }
        }
    }

    @Test fun failedHostRestoreRollsBackEvenAfterHostRowsWereInserted() = runBlocking {
        ProfileRoomFixture().use { source ->
            val logical = source.sample()
            ProfileRoomFixture(34).use { target ->
                val failure = runCatching {
                    target.bridge().restoreIfPresent(ProfileLease(exampleOwner), logical) {
                        target.useOwner(exampleOwner)
                        // Intentionally omit binding the expected opening.
                    }
                }.exceptionOrNull()
                assertEquals(AccessFailure.INACTIVE, (failure as? ProfileAccessException)?.failure)
                target.reopen()
                assertTrue(target.db.records().profileAccounts().isEmpty())
                assertNull(target.db.records().get("installation", "identity", "active"))
            }
        }
    }

    @Test fun readerPreservesOlderFormatsAndRejectsInvalidSectionBeforeCallback() = runBlocking {
        ProfileRoomFixture().use { source ->
            val logical = source.sample()
            val lease = source.active!!
            val base = JSONObject(logical).apply { remove(NativeProfileSection.FIELD) }
            val bridge = source.bridge()
            for (version in 1..2) {
                assertNull(bridge.restoreIfPresent(lease, base.put("version", version).toString()) { fail() })
            }
            var called = false
            ProfileRoomFixture().use { target ->
                for (invalid in listOf(
                    logical.replace("\"diagnostic\":\"P1\"", "\"diagnostic\":\"P2\""),
                    logical.replace("\"presentation\":\"E1\"", "\"presentation\":\"E2\""),
                    logical.replace("\"revision\":2", "\"revision\":3"),
                    logical.replace(exampleOwner.account, otherOwner.account),
                    JSONObject(logical).put("version", 3).toString(),
                    JSONObject(logical).put("extra", "x".repeat(2_000_000)).toString()
                )) {
                    assertTrue(runCatching {
                        target.bridge().restoreIfPresent(lease, invalid) { called = true }
                    }.isFailure)
                }
                assertFalse(called)
                assertTrue(target.db.records().profileAccounts().isEmpty())
            }
        }
    }
}
