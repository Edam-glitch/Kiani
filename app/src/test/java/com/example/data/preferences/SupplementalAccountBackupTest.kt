package com.example.data.preferences

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.KnowledgePractice
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SupplementalAccountBackupTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val owner = LocalProfileScope.Google("supplemental-a")
    private val other = LocalProfileScope.Google("supplemental-b")

    @Test fun knowledgeRestoreIsScopedAndRejectsStaleToken() {
        val a = KnowledgeProgressStore(context,owner.uid)
        val b = KnowledgeProgressStore(context,other.uid)
        val guest = KnowledgeProgressStore(context,null)
        try {
            a.reset().getOrThrow(); b.reset().getOrThrow(); guest.reset().getOrThrow()
            val exercise = KnowledgePractice.exercises.first()
            val original = a.record(exercise.conceptId,exercise.correct).getOrThrow()
            val token = a.accountRestoreToken().getOrThrow()
            val saved = a.accountSnapshotForToken(token).getOrThrow()
            val latest = a.record(exercise.conceptId,exercise.correct).getOrThrow()
            assertTrue(a.restoreAccountSnapshot(saved,token).isFailure)
            assertEquals(latest,a.load().getOrThrow())
            assertTrue(b.restoreAccountSnapshot(saved,b.accountRestoreToken().getOrThrow()).isFailure)
            assertTrue(guest.accountRestoreToken().isFailure)
            assertEquals(original,a.restoreAccountSnapshot(saved,a.accountRestoreToken().getOrThrow()).getOrThrow())
        } finally { a.reset().getOrThrow(); b.reset().getOrThrow(); guest.reset().getOrThrow() }
    }

    @Test fun checkpointRestoreRejectsCrossGameAndMalformedData() {
        val a = LocalArcadeCheckpoints(context,owner)
        val b = LocalArcadeCheckpoints(context,other)
        val guest = LocalArcadeCheckpoints(context,LocalProfileScope.Guest)
        try {
            a.reset().getOrThrow(); b.reset().getOrThrow(); guest.reset().getOrThrow()
            val state = JSONObject().put("index",1).put("correct",1)
            a.save("logic",state).getOrThrow()
            val token = a.accountRestoreToken("logic").getOrThrow()
            val saved = a.accountSnapshotForToken("logic",token).getOrThrow()
            assertTrue(a.restoreAccountSnapshot("pattern",saved,null).isFailure)
            assertTrue(b.restoreAccountSnapshot("logic",saved,null).isFailure)
            assertTrue(guest.restoreAccountSnapshot("logic",saved,null).isFailure)
            a.save("logic",JSONObject().put("index",2).put("correct",2)).getOrThrow()
            assertTrue(a.restoreAccountSnapshot("logic",saved,token).isFailure)
            a.restoreAccountSnapshot("logic",saved,a.accountRestoreToken("logic").getOrThrow()).getOrThrow()
            assertEquals(1,a.load("logic").getOrThrow()?.getInt("correct"))
        } finally { a.reset().getOrThrow(); b.reset().getOrThrow(); guest.reset().getOrThrow() }
    }

    @Test fun artRecordsPreserveBestTimesAndRejectStaleRestore() {
        val a = LocalArtRecords(context,owner)
        val b = LocalArtRecords(context,other)
        val guest = LocalArtRecords(context,LocalProfileScope.Guest)
        val prefs = context.getSharedPreferences(owner.artPreferences,Context.MODE_PRIVATE)
        val otherPrefs = context.getSharedPreferences(other.artPreferences,Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        otherPrefs.edit().clear().commit()
        try {
            assertEquals(1,a.record(0,1000).getOrThrow().completed)
            val token = a.accountRestoreToken().getOrThrow()
            val saved = a.accountSnapshotForToken(token).getOrThrow()
            assertEquals(2,a.record(1,2000).getOrThrow().completed)
            assertTrue(a.restoreAccountSnapshot(saved,token).isFailure)
            assertTrue(b.restoreAccountSnapshot(saved,b.accountRestoreToken().getOrThrow()).isFailure)
            assertTrue(guest.accountRestoreToken().isFailure)
            a.restoreAccountSnapshot(saved,a.accountRestoreToken().getOrThrow()).getOrThrow()
            assertEquals(mapOf(0 to 1000L),a.load().getOrThrow().best)
            assertEquals(1,a.load().getOrThrow().completed)
        } finally { prefs.edit().clear().commit(); otherPrefs.edit().clear().commit() }
    }

    @Test fun drawingAndGoalsRestoreIndependently() {
        val art = LocalArtGallery(context,owner)
        val goals = LocalArcadeAchievements(context,owner)
        val guest = LocalArtGallery(context,LocalProfileScope.Guest)
        val image = Bitmap.createBitmap(24,24,Bitmap.Config.ARGB_8888)
        try {
            art.delete().getOrThrow(); guest.delete().getOrThrow(); goals.reset().getOrThrow()
            art.save(image).getOrThrow()
            val saved = art.accountSnapshotForToken(art.accountRestoreToken().getOrThrow()).getOrThrow()
            goals.record("logic").getOrThrow()
            val goalCopy = goals.accountSnapshotForToken(goals.accountRestoreToken().getOrThrow()).getOrThrow()
            assertTrue(guest.restoreAccountSnapshot(saved,null).isFailure)
            art.delete().getOrThrow()
            art.restoreAccountSnapshot(saved,null).getOrThrow()
            requireNotNull(art.load().getOrThrow()).also { assertEquals(24,it.width); it.recycle() }
            assertEquals(setOf("logic"),goals.load().getOrThrow())
            goals.reset().getOrThrow()
            goals.restoreAccountSnapshot(goalCopy,goals.accountRestoreToken().getOrThrow()).getOrThrow()
            assertEquals(setOf("logic"),goals.load().getOrThrow())
        } finally { image.recycle(); art.delete().getOrThrow(); guest.delete().getOrThrow(); goals.reset().getOrThrow() }
    }
}
