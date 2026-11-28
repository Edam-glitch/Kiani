package com.example.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LocalProgressStoreTest {
    private fun digest(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 255) }

    @Test fun scopePreservesExistingNamespacesAndSeparatesAccounts() {
        val guest = LocalProfileScope.Guest
        val a = LocalProfileScope.Google("test-account-a")
        val b = LocalProfileScope.Google("test-account-b")
        assertEquals("kiani-guest-v1.json", guest.progressFilename)
        assertEquals("guest", guest.knowledgeNamespace)
        assertEquals(GuestGameStorage.ART_PREFS, guest.artPreferences)
        assertEquals(digest("kiani-arcade-guest-v1:" + GuestGameStorage.PROFILE_ID), guest.arcadeNamespace)
        assertEquals(digest(a.uid), a.knowledgeNamespace)
        assertEquals("kiani_art_v1_" + digest(a.uid), a.artPreferences)
        assertEquals(digest("kiani-arcade-profile-v1:" + a.uid), a.arcadeNamespace)
        assertEquals(3, listOf(guest, a, b).map { it.progressFilename }.distinct().size)
        assertFalse(guest.mayUseCloudBackup)
        assertTrue(a.mayUseCloudBackup)
        assertTrue(runCatching { LocalProfileScope.Google("") }.isFailure)
    }

    @Test fun updatesReadLatestStateAndDoNotCrossProfiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val guest = GuestProgressStore(context)
        val scopeA = LocalProfileScope.Google("test-account-a")
        val scopeB = LocalProfileScope.Google("test-account-b")
        val a = LocalProgressStore(context, scopeA)
        val aAgain = LocalProgressStore(context, scopeA)
        val b = LocalProgressStore(context, scopeB)
        try {
            guest.reset().getOrThrow()
            a.reset().getOrThrow()
            b.reset().getOrThrow()
            guest.update { it.complete("fractions") }.getOrThrow()
            a.update { it.complete("fractions") }.getOrThrow()
            aAgain.update { it.complete("budget") }.getOrThrow()
            assertEquals(20, guest.load().getOrThrow().koins)
            assertEquals(40, a.load().getOrThrow().koins)
            assertEquals(0, b.load().getOrThrow().koins)
            assertTrue(File(context.noBackupFilesDir, scopeA.progressFilename).exists())
            guest.reset().getOrThrow()
            assertEquals(40, a.load().getOrThrow().koins)
            val before = a.load().getOrThrow()
            assertTrue(a.update { error("interrupted") }.isFailure)
            assertEquals(before, a.load().getOrThrow())
        } finally {
            guest.reset().getOrThrow()
            a.reset().getOrThrow()
            b.reset().getOrThrow()
        }
    }

    @Test fun corruptLocalDataIsNeverOverwrittenByNormalUpdate() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = LocalProfileScope.Google("test-corrupt-account")
        val store = LocalProgressStore(context, scope)
        val file = File(context.noBackupFilesDir, scope.progressFilename)
        try {
            store.reset().getOrThrow()
            file.writeText("broken data")
            assertTrue(store.update { it.complete("fractions") }.isFailure)
            assertEquals("broken data", file.readText())
        } finally { store.reset().getOrThrow() }
    }
}
