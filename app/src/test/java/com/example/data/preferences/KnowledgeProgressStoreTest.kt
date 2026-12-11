package com.example.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.KnowledgeProgress
import com.example.data.ai.TeachingComparison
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

    @Test fun legacyEvidenceMigratesWithoutInventingRetention() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = KnowledgeProgressStore(context, null)
        val file = java.io.File(context.noBackupFilesDir, "kiani-knowledge-guest.json")
        store.reset().getOrThrow()
        try {
            file.writeText("""{"version":1,"concepts":{"math-place":{"attempts":2,"correct":2,"lastCorrect":true}}}""")
            val migrated = store.load().getOrThrow()
            assertTrue(migrated.needsReview("math-place"))
            assertTrue(migrated.concepts.getValue("math-place").successfulVariants.isEmpty())
            val next = store.record("math-place", 2, 1).getOrThrow()
            assertEquals(setOf(1), next.concepts.getValue("math-place").successfulVariants)
            assertEquals(next, KnowledgeProgressStore(context, null).load().getOrThrow())
            assertTrue(store.record("math-place", 0, 2).isFailure)
            assertEquals(next, store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun methodEvidencePersistsAndResetsWithProfile() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = KnowledgeProgressStore(context, "method-test-account")
        store.reset().getOrThrow()
        try {
            val saved = store.record("math-place", 2, 0, true, TeachingComparison.Method.EXAMPLE_FIRST).getOrThrow()
            val trial = saved.concepts.getValue("math-place").teachingTrials.getValue(TeachingComparison.Method.EXAMPLE_FIRST)
            assertTrue(trial.immediateCorrect)
            assertNull(trial.delayedCorrect)
            assertEquals(saved, KnowledgeProgressStore(context, "method-test-account").load().getOrThrow())
            store.reset().getOrThrow()
            assertEquals(KnowledgeProgress(), store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }
}
