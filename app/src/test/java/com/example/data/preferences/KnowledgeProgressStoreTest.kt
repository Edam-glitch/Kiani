package com.example.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.KnowledgeProgress
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class KnowledgeProgressStoreTest {
    @Test fun progressSurvivesReopeningAndIsIsolatedByAccount() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val a = KnowledgeProgressStore(context, "test-account-a")
        val b = KnowledgeProgressStore(context, "test-account-b")
        val guest = KnowledgeProgressStore(context, null)
        try {
            a.reset().getOrThrow(); b.reset().getOrThrow(); guest.reset().getOrThrow()
            val stored = a.record("math-place", 2).getOrThrow()
            assertTrue(stored.concepts.getValue("math-place").lastCorrect)
            assertEquals(stored, KnowledgeProgressStore(context, "test-account-a").load().getOrThrow())
            assertEquals(KnowledgeProgress(), b.load().getOrThrow())
            assertEquals(KnowledgeProgress(), guest.load().getOrThrow())
            guest.record("math-place", 0).getOrThrow()
            assertTrue(guest.load().getOrThrow().needsReview("math-place"))
            assertFalse(a.load().getOrThrow().needsReview("math-place"))
            assertTrue(a.record("math-place", -1).isFailure)
            assertEquals(stored, a.load().getOrThrow())
            guest.reset().getOrThrow()
            assertEquals(stored, a.load().getOrThrow())
        } finally {
            a.reset().getOrThrow(); b.reset().getOrThrow(); guest.reset().getOrThrow()
        }
    }
}
