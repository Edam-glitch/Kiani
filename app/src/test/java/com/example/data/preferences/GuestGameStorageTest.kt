package com.example.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class GuestGameStorageTest {
    @Test fun resetDeletesGuestRecordsButNotAccountRecords() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val guest = context.getSharedPreferences(GuestGameStorage.ART_PREFS, Context.MODE_PRIVATE)
        val account = context.getSharedPreferences("kiani_art_v1_test_account", Context.MODE_PRIVATE)
        val directory = GuestGameStorage.arcadeDirectory(context)
        val other = File(context.filesDir, "kiani-city-test-account-v1.json")
        GuestGameStorage.reset(context).getOrThrow()
        try {
            assertEquals(context.noBackupFilesDir.canonicalFile, directory.parentFile?.canonicalFile)
            assertTrue(directory.mkdirs())
            File(directory, "kiani-city-test-v1.json").writeText("guest")
            File(directory, "kiani-farm-test-v1.tmp").writeText("guest temporary")
            other.writeText("account")
            assertTrue(guest.edit().putInt("completed", 4).commit())
            assertTrue(account.edit().putInt("completed", 7).commit())
            GuestGameStorage.reset(context).getOrThrow()
            assertFalse(directory.exists())
            assertTrue(guest.all.isEmpty())
            assertEquals(7, account.getInt("completed", 0))
            assertEquals("account", other.readText())
            GuestGameStorage.reset(context).getOrThrow()
        } finally {
            GuestGameStorage.reset(context).getOrThrow()
            account.edit().clear().commit()
            other.delete()
        }
    }
}
