package com.example.data.repository

import com.example.data.preferences.LocalProfileScope
import com.example.data.preferences.LocalProgressStore
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await

/** Preserve legacy users until their complete data can be migrated, not just their nickname. */
internal class AccountLocalMigrationGate(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val scope: LocalProfileScope.Google,
    private val local: LocalProgressStore,
    private val backup: LocalAccountBackupRepository
) {
    sealed interface Destination {
        data object Local : Destination
        data object Legacy : Destination
        data object New : Destination
        data class Recover(val revision: Long) : Destination
    }

    private fun owner() {
        check(auth.currentUser?.uid == scope.uid) { "La sesión cambió." }
    }

    suspend fun inspect(): Destination {
        owner()
        val token = withContext(Dispatchers.IO) { local.accountRestoreToken().getOrThrow() }
        owner()
        if (token != null) return Destination.Local
        val old = db.collection("users").document(scope.uid).get(Source.SERVER).await()
        owner()
        if (old.exists()) return Destination.Legacy
        val saved = backup.read()
        owner()
        return if (saved == null) Destination.New else Destination.Recover(saved.revision)
    }

    suspend fun createNew() {
        check(inspect() == Destination.New) { "La cuenta ya tiene información. Revísala antes de continuar." }
        withContext(Dispatchers.IO) {
            owner()
            local.initializeAccount().getOrThrow()
        }
    }

    suspend fun recover(expectedRevision: Long) {
        owner()
        check(inspect() == Destination.Recover(expectedRevision)) { "La copia cambió. Vuelve a revisarla." }
        val saved = requireNotNull(backup.read())
        check(saved.revision == expectedRevision)
        withContext(Dispatchers.IO) {
            owner()
            local.restoreAccountSnapshot(saved.snapshot,null).getOrThrow()
        }
    }
}
