package com.example.data.repository

import com.example.data.preferences.LocalAccountSnapshot
import com.example.data.preferences.LocalProfileScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

/**
 * Explicit, owner-scoped backup transport for the local progress JSON only.
 * Never invoked from ordinary study, shop or pet care. No legacy ledger writes.
 * Requires deployed owner-only rules and a user-confirmed upload/restore.
 */
internal class LocalAccountBackupRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val scope: LocalProfileScope.Google,
    private val section: Section = Section.PROGRESS
) {
    enum class Section(val documentId: String, val maxBytes: Int) {
        PROGRESS("progress", 512 * 1024), KNOWLEDGE("knowledge", 64 * 1024),
        ART("art", 512 * 1024), ART_RECORDS("art_records",1024), GOALS("goals", 1024),
        MEMORY("memory", 8192), PATTERN("pattern", 8192), LOGIC("logic", 8192),
        COLOR_SORT("color_sort", 8192), EXPEDITION("expedition", 8192)
    }

    internal data class VersionedBackup(val revision: Long, val snapshot: LocalAccountSnapshot)

    private fun requireOwner() {
        check(auth.currentUser?.uid == scope.uid) { "La sesión cambió. Vuelve a iniciar sesión." }
    }

    private fun ref() = db.collection("users").document(scope.uid)
        .collection("local_backups").document(section.documentId)

    /** Server-only read: absence from a cache is not proof that no backup exists. */
    suspend fun read(): VersionedBackup? {
        requireOwner()
        val doc = ref().get(Source.SERVER).await()
        requireOwner()
        if (!doc.exists()) return null
        require(doc.getLong("format") == 1L && doc.getString("owner") == scope.uid)
        val revision = requireNotNull(doc.getLong("revision"))
        require(revision in 1L..MAX_REVISION)
        val bytes = requireNotNull(doc.getBlob("payload")).toBytes()
        require(bytes.size in 1..section.maxBytes)
        val snapshot = LocalAccountSnapshot(scope.knowledgeNamespace, bytes.toString(Charsets.UTF_8),
            requireNotNull(doc.getString("checksum")))
        snapshot.verifiedBytes(scope.knowledgeNamespace,section.maxBytes)
        return VersionedBackup(revision,snapshot)
    }

    /** Null expected revision means create only; never silently overwrite an existing copy. */
    suspend fun upload(snapshot: LocalAccountSnapshot, expectedRevision: Long?): Long {
        requireOwner()
        val bytes = snapshot.verifiedBytes(scope.knowledgeNamespace,section.maxBytes)
        require(expectedRevision == null || expectedRevision in 1L until MAX_REVISION)
        val reference = ref()
        val revision = db.runTransaction { tx ->
            requireOwner()
            val existing = tx.get(reference)
            val actual = if (existing.exists()) requireNotNull(existing.getLong("revision")) else null
            check(actual == expectedRevision) { "La copia cambió en otro dispositivo. Revísala antes de reemplazarla." }
            if (existing.exists()) {
                require(existing.getString("owner") == scope.uid && existing.getLong("format") == 1L)
            }
            val next = (actual ?: 0L) + 1L
            tx.set(reference,mapOf(
                "owner" to scope.uid, "format" to 1L, "revision" to next,
                "payload" to Blob.fromBytes(bytes), "checksum" to snapshot.checksum,
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            next
        }.await()
        requireOwner()
        return revision
    }

    companion object {
        const val MAX_BYTES = 512 * 1024
        const val MAX_REVISION = 1_000_000_000L
    }
}
