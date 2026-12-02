package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.manga.PanelRect
import com.example.domain.manga.StudioChapterJson
import com.example.domain.manga.StudioGeometry
import com.example.domain.manga.StudioMode
import com.example.domain.manga.StudioSession
import com.example.ui.components.manga.StudioLibrary
import com.example.ui.components.manga.StudioArt
import com.example.ui.components.manga.StudioSave
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MangaStudioTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun everyInkBranchMatchesTheValidatedGraphAndReachesAssessment() {
        StudioLibrary.ids.forEach { id ->
            val edition = StudioLibrary.open(context, id)
            val chapter = edition.chapter
            for (branchIndex in 0..1) {
                val session = StudioSession(chapter, edition.ink, null)
                assertEquals("inicio", session.panel.id)
                session.advance()
                assertEquals(2, session.panel.choices.size)
                val choice = session.panel.choices[branchIndex]
                session.advance()
                assertEquals("borrador", session.panel.id)
                session.advance(choice.id)
                assertEquals(choice.target, session.panel.id)
                val question = checkNotNull(session.panel.question)
                session.advance()
                assertEquals(choice.target, session.panel.id)
                session.answer(question.id, question.correct)
                session.answer(question.id, question.options.first { it.id != question.correct }.id)
                assertEquals(question.correct, session.progress.answers[question.id])
                val resumed = StudioSession(chapter, edition.ink, session.progress)
                resumed.advance()
                assertEquals("cierre", resumed.panel.id)
                resumed.advance()
                assertEquals(0, resumed.progress.assessmentIndex)
                chapter.assessment.forEach { question ->
                    resumed.answer(question.id, question.correct)
                    resumed.nextQuestion()
                }
                assertEquals(chapter.assessment.size, resumed.progress.assessmentIndex)
                assertEquals(resumed.progress, StudioSession(chapter, edition.ink, resumed.progress).progress)
            }
        }
    }

    @Test fun progressIsScopedToAProfileAndEdition() {
        val edition = StudioLibrary.open(context, "peticion")
        val reader = StudioSession(edition.chapter, edition.ink, null)
        reader.advance()
        reader.preferences { it.copy(mode = StudioMode.VERTICAL, paper = true, rtl = true, fontScale = 1.35f) }
        val save = StudioSave(context, "test-user-a")
        save.store(edition, reader.progress)
        assertEquals(reader.progress, save.load(edition))
        assertNull(StudioSave(context, "test-user-b").load(edition))
        assertNull(StudioSave(context, null).load(edition))
        assertNull(save.load(edition.copy(fingerprint = "otra-edición")))
    }

    @Test fun invalidChoicesAndGutterFallbackAreHandled() {
        val raw = context.assets.open("manga/idea/chapter.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val first = root.getJSONArray("panels").getJSONObject(0)
        first.put("next", "inicio")
        assertThrows(IllegalArgumentException::class.java) { StudioChapterJson.parse(root.toString()) }
        first.put("next", "no-existe")
        assertThrows(IllegalArgumentException::class.java) { StudioChapterJson.parse(root.toString()) }
        assertEquals(listOf(PanelRect.Full), StudioGeometry.detect(IntArray(100) { -1 }, 10, 10))
        val alternate = IntArray(100 * 100) { i ->
            val y = i / 100
            if (y < 6 || y in 46..53 || y >= 94) -1 else if (i % 2 == 0) 0xFF224466.toInt() else 0xFFBB9955.toInt()
        }
        assertEquals(2, StudioGeometry.detect(alternate, 100, 100).size)
    }

    @Test fun cameraFitsAndCentersTheSourcePanelAtReferencePadding() {
        val panel = PanelRect(.12f, .50f, .57f, .27f)
        val pose = StudioGeometry.pose(1000f, 1200f, 430f, 790f, panel, .045f)
        val centerX = (panel.x + panel.width / 2) * 1000 * pose.scale + pose.x
        val centerY = (panel.y + panel.height / 2) * 1200 * pose.scale + pose.y
        assertEquals(215f, centerX, .01f)
        assertEquals(395f, centerY, .01f)
        assertTrue(panel.width * 1000 * pose.scale < 430f)
        assertTrue(panel.height * 1200 * pose.scale < 790f)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun bothImageTiersDecodeAndReuseTheCachedBitmap(): Unit = runBlocking {
        val art = StudioArt(context)
        val observations = JSONArray()
        StudioLibrary.ids.forEach { id ->
            for (page in 1..2) {
                var highWidth = 0
                for (economy in listOf(false, true)) {
                    val begin = System.nanoTime()
                    val image = checkNotNull(art.page(id, page, economy))
                    val decoded = System.nanoTime()
                    assertSame(image, art.page(id, page, economy))
                    val cached = System.nanoTime()
                    if (economy) assertTrue(image.width < highWidth) else highWidth = image.width
                    observations.put(JSONObject().put("chapter", id).put("page", page).put("economy", economy)
                        .put("width", image.width).put("height", image.height)
                        .put("allocationBytes", image.allocationByteCount)
                        .put("firstRequestMs", (decoded - begin) / 1e6).put("cachedRequestMs", (cached - decoded) / 1e6))
                }
            }
        }
        art.clear()
        System.getenv("KIANI_STUDIO_EVIDENCE")?.let { destination ->
            File(destination).mkdirs()
            File(destination, "android-bitmaps.json").writeText(observations.toString(2))
        }
    }
}
