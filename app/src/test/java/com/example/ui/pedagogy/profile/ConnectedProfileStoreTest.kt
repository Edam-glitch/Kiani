package com.example.ui.pedagogy.profile

import com.example.domain.pedagogy.profile.CheckpointCodec
import com.example.domain.pedagogy.profile.ProfileCheckpoint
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
}
