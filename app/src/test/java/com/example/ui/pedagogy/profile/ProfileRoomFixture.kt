package com.example.ui.pedagogy.profile

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.KianiDatabase
import com.example.data.local.KianiRecord
import com.example.data.sync.SyncCrypto
import com.example.data.sync.SyncVault
import com.example.domain.pedagogy.profile.CheckpointCodec
import com.example.domain.pedagogy.profile.ProfileCheckpoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.Closeable
import java.util.UUID
import javax.crypto.spec.SecretKeySpec

/** Real file-backed Room with test-only data. Never open the application's singleton. */
internal class ProfileRoomFixture(private val seed: Byte = 11) : Closeable {
    val context: Context = ApplicationProvider.getApplicationContext()
    val name = "profile-test-${UUID.randomUUID()}.db"
    val file get() = context.getDatabasePath(name)
    private fun open() = Room.databaseBuilder(context, KianiDatabase::class.java, name).build()
    var db = open()
        private set
    @Volatile var active: ProfileLease? = null

    // Deterministic fictional test material, confined to the test source set.
    class TestVault(seed: Byte) : SyncVault {
        private val key = SecretKeySpec(ByteArray(32) { seed }, "AES")
        override fun seal(localId: String, plaintext: String) = SyncCrypto.seal(key, localId, plaintext)
        @Volatile var rejectAnalysisRead = false
        override fun open(localId: String, ciphertext: String): String {
            check(!rejectAnalysisRead || !localId.contains("\"diagnostic\",\"analysis\""))
            return SyncCrypto.open(key, localId, ciphertext)
        }
    }

    val vault = TestVault(seed)
    val protection = VaultProfileProtection(vault, VaultProfileProtection.Purpose.LOCAL)
    fun store(protector: SnapshotProtection = protection) = RoomProfileStore(db, protector) { active }
    suspend fun useOwner(owner: ProfileOwner): ProfileLease {
        val dao = db.records()
        if (dao.get(owner.account, "profile", "student") == null) {
            val student = JSONObject().put("nickname", "Ejemplo").put("educationLevel", owner.grade)
                .put("onboardingCompleted", true).put("testCompleted", false)
            dao.insert(KianiRecord(owner.account, "profile", "student", student.toString(), 1))
        }
        val pointer = dao.get("installation", "identity", "active")
        if (pointer == null) dao.insert(KianiRecord("installation", "identity", "active", owner.account, 1))
        else if (pointer.payload != owner.account)
            check(dao.update("installation", "identity", "active", owner.account, pointer.revision) == 1)
        return ProfileLease(owner).also { active = it }
    }

    fun reopen() {
        active = null
        db.close()
        check(!db.isOpen && file.isFile && file.length() > 0)
        db = open()
    }

    override fun close() {
        active = null
        db.close()
        context.deleteDatabase(name)
        check(!file.exists())
    }
}

internal val exampleOwner = ProfileOwner("00000000-0000-0000-0000-000000000101", "student", "secundaria")
internal val otherOwner = exampleOwner.copy(account = "00000000-0000-0000-0000-000000000202")

internal fun initial(owner: ProfileOwner) = ProfileSnapshot.from(owner,
    SessionRecord(1, CheckpointCodec.encode(ProfileCheckpoint(owner.grade))))

internal suspend fun ProfileSession.settled(): ProfileSession = apply {
    withTimeout(10000) { frames.first { it.page != ProfilePage.Loading && it.page != ProfilePage.Saving } }
}

internal suspend fun ProfileSession.act(command: ProfileEvent.Command) = apply { send(command); settled() }
