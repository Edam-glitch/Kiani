package com.example

import android.content.Context
import com.example.data.local.KianiDatabase
import com.example.data.sync.ConnectedProfileAutoBackup
import com.example.ui.pedagogy.profile.ConnectedProfileBackupRecords
import com.example.ui.pedagogy.profile.AutomaticProfileRestore
import android.os.Build
import com.example.firebase.hasGoogleIdentity
import com.example.firebase.hasVerifiedGoogleSession
import com.example.firebase.hasActiveElectronicConsent
import com.example.ui.pedagogy.profile.ConnectedProfileStore
import com.example.ui.pedagogy.profile.ProfileLease
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.io.IOException
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.withTimeoutOrNull

/** One online authorization lease for the P1 host or backup controls. */
internal class ConnectedProfileAccess(context: Context, private val uid: String, grade: String) : AutoCloseable {
    private val app = context.applicationContext
    val lease = ProfileLease(ConnectedProfileStore.owner(uid, grade))
    private val active = AtomicReference<ProfileLease?>(lease)

    fun sessionActive(): Boolean {
        val user = Firebase.auth.currentUser
        return active.get() === lease && hasValidatedInternet(app) &&
            user != null && user.uid == uid && user.hasGoogleIdentity()
    }

    suspend fun consentActive(): Boolean {
        val user = Firebase.auth.currentUser
        if (!sessionActive() || user == null || user.uid != uid) return false
        val verified = withTimeoutOrNull(15_000) {
            user.hasVerifiedGoogleSession() && user.hasActiveElectronicConsent(app)
        } ?: throw IOException("No se pudo verificar la autorización")
        return verified && sessionActive()
    }

    val store = ConnectedProfileStore.open(
        KianiDatabase.open(app),
        activeLease = { active.get() },
        sessionActive = ::sessionActive,
        consentActive = ::consentActive
    )
    suspend fun restoreAutomatic(): AutomaticProfileRestore {
        check(consentActive()) { "La sesión dejó de estar autorizada" }
        if (Build.VERSION.SDK_INT >= 28) {
            ConnectedProfileAutoBackup(app.filesDir, ConnectedProfileBackupRecords.open(KianiDatabase.open(app))).importStaged()
        }
        return store.restorePending(lease)
    }

    override fun close() { active.set(null) }
}
