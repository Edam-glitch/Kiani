package com.example.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GuestProgressStoreTest {
    @Test fun localSessionAndProgressSurviveReopening() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            val p = GuestProgress(active = true).complete("fractions").feed()
            store.save(p).getOrThrow()
            assertEquals(p, GuestProgressStore(context).load().getOrThrow())
            store.save(p.copy(active = false)).getOrThrow()
            val reopened = GuestProgressStore(context).load().getOrThrow()
            assertFalse(reopened.active)
            assertEquals(setOf("fractions"), reopened.completed)
        } finally { store.reset().getOrThrow() }
    }

    @Test fun corruptFileIsNotSilentlyReplacedByLoad() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = java.io.File(context.noBackupFilesDir, "kiani-guest-v1.json")
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            file.writeText("invalid-progress")
            assertTrue(store.load().isFailure)
            assertEquals("invalid-progress", file.readText())
            store.reset().getOrThrow()
            assertEquals(GuestProgress(), store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun repeatingOrInventingLessonDoesNotGrantMoreProgress() {
        val p = GuestProgress().complete("fractions")
        assertEquals(p, p.complete("fractions"))
        assertEquals(p, p.complete("fake"))
        assertEquals(100, GuestProgress(food = 98).feed().food)
        assertEquals(100, GuestProgress(happiness = 98).play().happiness)
    }
}
