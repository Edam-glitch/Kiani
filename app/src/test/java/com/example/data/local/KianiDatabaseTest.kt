package com.example.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class KianiDatabaseTest {
    @Test fun isolatesAccountsAndRejectsStaleUpdates() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KianiDatabase::class.java).build()
        try {
            val dao = db.records()
            dao.insert(KianiRecord("a", "progress", "lesson", "first", 1))
            dao.insert(KianiRecord("b", "progress", "lesson", "other", 1))
            assertNull(dao.get("c", "progress", "lesson"))
            assertEquals(1, dao.update("a", "progress", "lesson", "second", 1))
            assertEquals(0, dao.update("a", "progress", "lesson", "stale", 1))
            assertEquals("second", dao.snapshot("a").single().payload)
            assertEquals("other", dao.snapshot("b").single().payload)
            assertEquals(2L, dao.snapshot("a").single().revision)
        } finally {
            db.close()
        }
    }
}
