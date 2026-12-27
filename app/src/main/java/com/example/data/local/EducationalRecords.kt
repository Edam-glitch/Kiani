package com.example.data.local

import androidx.room.withTransaction
import org.json.JSONArray

/** Preserves the logical record format while binding encrypted Room rows to their storage identity. */
internal class EducationalRecords(private val db: KianiDatabase) {
    private val dao = db.records()
    private val categories = setOf("diagnostic", "local_topic", "local_practice", "pending_practice", "verified_practice")
    private val prefix = "edu1:"
    private val marker = "education_protected"

    private fun context(row: KianiRecord) = JSONArray(
        listOf("education-record-v1", row.accountId, row.category, row.recordId, row.revision)
    ).toString()

    private fun seal(row: KianiRecord): KianiRecord {
        val vault = db.educationalVault ?: return row
        if (row.category !in categories) return row
        return row.copy(payload = prefix + vault.seal(context(row), row.payload))
    }

    suspend fun decode(row: KianiRecord): KianiRecord {
        val vault = db.educationalVault ?: return row
        if (row.category !in categories) return row
        if (row.payload.startsWith(prefix)) {
            return row.copy(payload = vault.open(context(row), row.payload.removePrefix(prefix)))
        }
        check(dao.get(row.accountId, marker, "v1") == null) { "Invalid educational record envelope" }
        return row
    }

    suspend fun get(account: String, category: String, id: String) =
        dao.get(account, category, id)?.let { decode(it) }

    suspend fun insert(row: KianiRecord) = dao.insert(seal(row))

    suspend fun update(old: KianiRecord, payload: String) {
        val sealed = seal(old.copy(revision = old.revision + 1, payload = payload))
        check(dao.update(old.accountId, old.category, old.recordId, sealed.payload, old.revision) == 1)
    }

    suspend fun migrate(account: String) = db.withTransaction {
        if (db.educationalVault == null || dao.get(account, marker, "v1") != null) return@withTransaction
        check(dao.get("installation", "identity", "active")?.payload == account)
        for (row in dao.snapshot(account).filter { it.category in categories }) {
            // Sealed pending attempts are decoded individually during recovery.
            if (row.category == "pending_practice" && row.payload.startsWith(prefix)) continue
            val logical = decode(row)
            if (!row.payload.startsWith(prefix)) update(row, logical.payload)
        }
        dao.insert(KianiRecord(account, marker, "v1", "1", 1))
    }
}
