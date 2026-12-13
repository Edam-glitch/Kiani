package com.example.ui.pedagogy.profile

import android.util.Base64
import androidx.room.withTransaction
import com.example.data.local.KianiDatabase
import org.json.JSONObject

/**
 * Proposed optional member of the logical v2 body, before the Android agent's outer checksum.
 * The backup owner supplies validated logical data and a portable protector. This class neither
 * creates files nor invokes Android backup, and cannot export the device's local vault key.
 */
internal class NativeProfileSection(
    private val db: KianiDatabase,
    local: SnapshotProtection,
    private val portable: SnapshotProtection,
    active: () -> ProfileLease?
) {
    private val store = RoomProfileStore(db, local, active)

    /** Invoke inside the same Room transaction that assembles the host's other records. */
    suspend fun prepare(lease: ProfileLease, logical: String): String = db.withTransaction {
        val body = parse(logical, lease.owner)
        require(body.getInt("version") == 2 && !body.has(FIELD))
        val image = store.prepareBackup(lease, portable) ?: return@withTransaction logical
        val section = JSONObject().put("version", 1).put("diagnostic", "P1").put("presentation", "E1")
            .put("revision", image.revision).put("protected", Base64.encodeToString(image.bytes(), Base64.NO_WRAP))
        body.put(FIELD, section).toString().also { require(it.toByteArray().size <= LIMIT) }
    }

    /**
     * Call only after host validation. The host callback installs the classic records on this
     * same Room transaction and binds the newly active lease. No independent identity writes.
     * A null decision means there is no extension and the ordinary reader remains responsible.
     */
    suspend fun restoreIfPresent(
        lease: ProfileLease, logical: String, restoreClassic: suspend () -> Unit
    ): RestoreDecision? = db.withTransaction {
        val body = parse(logical, lease.owner)
        if (!body.has(FIELD)) return@withTransaction null
        require(body.getInt("version") == 2)
        val section = body.getJSONObject(FIELD)
        require(section.length() == 5 && section.get("version") == 1 &&
            section.get("diagnostic") == "P1" && section.get("presentation") == "E1")
        val revision = section.getLong("revision")
        require(section.get("revision").toString() == revision.toString())
        val encoded = section.getString("protected")
        require(encoded.length in 1..21848)
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        require(Base64.encodeToString(bytes, Base64.NO_WRAP) == encoded)
        val archive = ProfileArchive(revision, bytes)
        val dao = db.records()
        if (dao.get("installation", "identity", "active") != null || dao.profileAccounts().isNotEmpty() ||
            dao.snapshot(lease.owner.account).isNotEmpty()) return@withTransaction RestoreDecision.CONFLICT
        // Check before letting the host materialize any other part of the backup.
        val image = portable.open(lease.owner, revision, archive.bytes())
        require(image.revision == revision)
        image.checked(lease.owner)
        restoreClassic()
        val decision = store.restoreBackup(lease, archive, portable)
        require(decision == RestoreDecision.RESTORED)
        decision
    }

    private fun parse(logical: String, owner: ProfileOwner): JSONObject {
        require(logical.length in 1..LIMIT && logical.toByteArray().size <= LIMIT)
        val body = JSONObject(logical)
        require(body.get("version") in listOf(1, 2) && body.getString("localId") == owner.account)
        val records = body.getJSONArray("records")
        require(records.length() in 1..5000)
        var student: JSONObject? = null
        var analysis = false
        for (index in 0 until records.length()) {
            val record = records.getJSONObject(index)
            val category = record.getString("category")
            require(category != RoomProfileStore.CATEGORY)
            if (category == "profile") {
                require(student == null && record.getString("id") == "student")
                student = JSONObject(record.getString("payload"))
            }
            if (category == "diagnostic" && record.getString("id") == "analysis") analysis = true
        }
        requireNotNull(student)
        require(student.getString("educationLevel") == owner.grade &&
            student.get("onboardingCompleted") == true && student.get("testCompleted") == analysis)
        return body
    }

    companion object {
        const val FIELD = "learningProfile"
        private const val LIMIT = 2_000_000
    }
}
