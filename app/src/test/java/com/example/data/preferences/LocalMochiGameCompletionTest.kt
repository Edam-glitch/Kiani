package com.example.data.preferences

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LocalMochiGameCompletionTest {
    @Test fun uniqueLessonProgressAndGentleWelcomePreserveBalance() {
        val start = GuestProgress(mochi = LocalMochiState(xp = 110, lastVisit = 1))
        val next = start.complete("fractions")
        assertEquals(125L,next.mochi.xp)
        assertEquals(next,next.complete("fractions"))
        val returned = LocalMochiActions.welcome(next, 7 * 24 * 3600000L)
        assertTrue(returned.food >= 35)
        assertEquals(next.mochi.xp,returned.mochi.xp)
        assertEquals(next.koins,returned.koins)
        assertEquals(returned,LocalMochiActions.welcome(returned,1))
    }

    @Test fun arcadeGoalsPersistAndCannotDuplicateOrCrossProfiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val guest = LocalArcadeAchievements(context,LocalProfileScope.Guest)
        val google = LocalArcadeAchievements(context,LocalProfileScope.Google("arcade-test"))
        guest.reset().getOrThrow(); google.reset().getOrThrow()
        try {
            LocalArcadeAchievements.GOALS.forEach { guest.record(it).getOrThrow() }
            assertEquals(LocalArcadeAchievements.GOALS,guest.record("memory").getOrThrow())
            assertTrue(guest.record("invalid").isFailure)
            assertEquals(LocalArcadeAchievements.GOALS,LocalArcadeAchievements(context,LocalProfileScope.Guest).load().getOrThrow())
            assertTrue(google.load().getOrThrow().isEmpty())
            google.record("logic").getOrThrow()
            guest.reset().getOrThrow()
            assertEquals(setOf("logic"),google.load().getOrThrow())
        } finally { guest.reset().getOrThrow(); google.reset().getOrThrow() }
    }

    @Test fun drawingIsPrivateBoundedAndDeletedWithoutTouchingOtherProfile() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val guest = LocalArtGallery(context,LocalProfileScope.Guest)
        val google = LocalArtGallery(context,LocalProfileScope.Google("art-test"))
        val bitmap = Bitmap.createBitmap(24,24,Bitmap.Config.ARGB_8888)
        val oversized = Bitmap.createBitmap(513,1,Bitmap.Config.ARGB_8888)
        guest.delete().getOrThrow();google.delete().getOrThrow()
        try {
            guest.save(bitmap).getOrThrow()
            google.save(bitmap).getOrThrow()
            assertTrue(guest.save(oversized).isFailure)
            val restored = requireNotNull(guest.load().getOrThrow())
            assertEquals(24,restored.width)
            restored.recycle()
            guest.delete().getOrThrow()
            assertNull(guest.load().getOrThrow())
            requireNotNull(google.load().getOrThrow()).recycle()
        } finally {
            bitmap.recycle();oversized.recycle();guest.delete().getOrThrow();google.delete().getOrThrow()
        }
    }
}
