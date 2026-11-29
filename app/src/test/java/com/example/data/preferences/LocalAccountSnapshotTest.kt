package com.example.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class LocalAccountSnapshotTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Test fun onlyTheMatchingGoogleProfileCanRestoreAndGuestRemainsPrivate() {
        val a = LocalProgressStore(context,LocalProfileScope.Google("snapshot-owner-a"))
        val b = LocalProgressStore(context,LocalProfileScope.Google("snapshot-owner-b"))
        val guest = LocalProgressStore(context,LocalProfileScope.Guest)
        try {
            a.reset().getOrThrow(); b.reset().getOrThrow(); guest.reset().getOrThrow()
            a.update { it.complete("fractions").copy(active = true) }.getOrThrow()
            guest.update { it.complete("budget") }.getOrThrow()
            val backup = a.accountSnapshot().getOrThrow()
            assertFalse(backup.toString().contains(backup.payload))
            assertTrue(guest.accountSnapshot().isFailure)
            assertTrue(guest.accountRestoreToken().isFailure)
            assertTrue(guest.restoreAccountSnapshot(backup,null).isFailure)
            assertTrue(b.restoreAccountSnapshot(backup,b.accountRestoreToken().getOrThrow()).isFailure)
            assertEquals(setOf("budget"),guest.load().getOrThrow().completed)
            assertEquals(emptySet<String>(),b.load().getOrThrow().completed)
            a.reset().getOrThrow()
            val restored = a.restoreAccountSnapshot(backup,a.accountRestoreToken().getOrThrow()).getOrThrow()
            assertEquals(setOf("fractions"),restored.completed)
            assertFalse(restored.active)
            assertEquals(20,restored.koins)
            assertEquals(restored,a.load().getOrThrow())
        } finally { a.reset().getOrThrow(); b.reset().getOrThrow(); guest.reset().getOrThrow() }
    }

    @Test fun staleTokenAndDamagedPayloadNeverOverwriteProgress() {
        val scope = LocalProfileScope.Google("snapshot-conflict")
        val store = LocalProgressStore(context,scope)
        val file = File(context.noBackupFilesDir,scope.progressFilename)
        try {
            store.reset().getOrThrow()
            val snapshot = store.accountSnapshot().getOrThrow()
            val before = store.accountRestoreToken().getOrThrow()
            val latest = store.update { it.complete("budget") }.getOrThrow()
            assertTrue(store.restoreAccountSnapshot(snapshot,before).isFailure)
            assertTrue(store.restoreAccountSnapshot(snapshot.copy(payload = snapshot.payload + "!"),store.accountRestoreToken().getOrThrow()).isFailure)
            assertEquals(latest,store.load().getOrThrow())
            file.writeText("corrupt")
            assertTrue(store.restoreAccountSnapshot(snapshot,null).isFailure)
            assertEquals("corrupt",file.readText())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun initializationNeverReplacesExistingOrCorruptAccountAndReviewedCopyIsStable() {
        val scope = LocalProfileScope.Google("pilot-init-test")
        val store = LocalProgressStore(context,scope)
        val file = File(context.noBackupFilesDir,scope.progressFilename)
        try {
            file.delete()
            File(file.path + ".bak").delete()
            val fresh = store.initializeAccount().getOrThrow()
            assertFalse(fresh.mochi.hatched)
            assertFalse(fresh.active)
            assertEquals(0,fresh.koins)
            assertTrue(store.initializeAccount().isFailure)
            val reviewed = store.accountRestoreToken().getOrThrow()
            val snapshot = store.accountSnapshotForToken(reviewed).getOrThrow()
            assertEquals(scope.knowledgeNamespace,snapshot.ownerNamespace)
            val updated = store.update { it.copy(active = true) }.getOrThrow()
            assertTrue(store.accountSnapshotForToken(reviewed).isFailure)
            assertEquals(updated,store.load().getOrThrow())
            file.writeText("corrupt")
            assertTrue(store.initializeAccount().isFailure)
            assertEquals("corrupt",file.readText())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun restorePreservesPurchaseReceiptsInventoryAndCoinHistory() {
        val scope = LocalProfileScope.Google("snapshot-inventory-test")
        val store = LocalProgressStore(context,scope)
        try {
            store.reset().getOrThrow()
            store.save((20000..20010).fold(GuestProgress()) { p, day ->
                p.earnDaily(LocalDailyKoins.REVIEW,day)
            }).getOrThrow()
            val purchased = store.update { LocalMochiActions.buy(it,LocalStudyBenefits.HINT_PACK) }.getOrThrow()
            assertEquals(1,purchased.petPurchases[LocalStudyBenefits.HINT_PACK])
            val before = store.update { it.useHint() }.getOrThrow()
            val backup = store.accountSnapshot().getOrThrow()
            store.reset().getOrThrow()
            val restored = store.restoreAccountSnapshot(backup,store.accountRestoreToken().getOrThrow()).getOrThrow()
            assertEquals(before.copy(active = false),restored)
            assertEquals(before.koins,restored.koins)
            assertEquals(before.petPurchaseCosts,restored.petPurchaseCosts)
            assertEquals(before.hintsRemaining,restored.hintsRemaining)
            assertEquals(before.coinHistory,restored.coinHistory)
            assertEquals(LocalMochiActions.inventory(before,scope),LocalMochiActions.inventory(restored,scope))
        } finally { store.reset().getOrThrow() }
    }

    @Test fun localPresentationDoesNotChangeEconomyOrLeakGuestIdentity() {
        val scope = LocalProfileScope.Google("snapshot-ui")
        val progress = GuestProgress().complete("fractions")
        val guest = progress.mochi.toPet(progress)
        val account = progress.mochi.toPet(progress,scope)
        assertEquals(guest.copy(userId = scope.uid),account)
        val bought = LocalMochiActions.buy(progress,"fruta_lulo")
        assertEquals(LocalMochiActions.inventory(bought).map { it.copy(userId = scope.uid) },
            LocalMochiActions.inventory(bought,scope))
        assertEquals(GuestGameStorage.PROFILE_ID,LocalProfileScope.Guest.profileId)
        assertNull(LocalProfileScope.Guest.ownerId)
        assertEquals(scope.uid,scope.ownerId)
    }
}
