package com.example.ui.pedagogy.profile

import com.example.data.sync.SyncVault
import org.json.JSONArray
import java.security.GeneralSecurityException
import java.security.ProviderException
import javax.crypto.AEADBadTagException

/** Serializes only canonical P1 slots. The injected authenticated vault owns keys and encryption. */
internal class VaultProfileProtection(
    private val vault: SyncVault,
    private val purpose: Purpose
) : SnapshotProtection {
    enum class Purpose { LOCAL, TRANSFER }

    private fun context(owner: ProfileOwner, revision: Long): String =
        JSONArray(listOf("learning-profile", 1, purpose.name, "P1", "E1",
            owner.account, owner.profile, owner.grade, revision)).toString()

    private fun <T> protectedOperation(block: () -> T): T = try {
        block()
    } catch (_: AEADBadTagException) {
        throw ProfileAccessException(AccessFailure.INTEGRITY)
    } catch (_: GeneralSecurityException) {
        throw ProfileAccessException(AccessFailure.LOCKED)
    } catch (_: ProviderException) {
        throw ProfileAccessException(AccessFailure.LOCKED)
    } catch (_: IllegalArgumentException) {
        throw ProfileAccessException(AccessFailure.INTEGRITY)
    }

    override suspend fun seal(snapshot: ProfileSnapshot): ByteArray = protectedOperation {
        val record = snapshot.checked(snapshot.owner)
        val text = listOf("1/P1/E1", record.draft.orEmpty(), record.finished.orEmpty(),
            record.previous.orEmpty()).joinToString("\n")
        vault.seal(context(snapshot.owner, record.revision), text).toByteArray(Charsets.UTF_8)
    }

    override suspend fun open(owner: ProfileOwner, revision: Long, ciphertext: ByteArray): ProfileSnapshot =
        protectedOperation {
            require(ciphertext.size in 1..16384)
            val raw = vault.open(context(owner, revision), ciphertext.toString(Charsets.UTF_8))
            val parts = raw.split('\n', limit = 5)
            require(parts.size == 4 && parts.first() == "1/P1/E1")
            fun slot(index: Int) = parts[index].takeIf { it.isNotEmpty() }
            ProfileSnapshot.from(owner, SessionRecord(revision, slot(1), slot(2), slot(3)))
        }
}
