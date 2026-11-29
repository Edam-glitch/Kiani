package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.ui.components.manga.MangaStudioReader
import com.example.ui.components.manga.StudioLearningContext
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w432dp-h912dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MangaStudioComposeTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var root: View

    @Test fun opensAllReadingModesAndCompletesAPetition() {
        compose.setContent {
            val view = LocalView.current
            SideEffect { root = view.rootView }
            MangaStudioReader("peticion", null, StudioLearningContext(), {})
        }
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("studio_art_inicio").fetchSemanticsNodes().isNotEmpty() }
        waitForArtwork()
        capture("android-cine")
        compose.onNodeWithTag("studio_mode_vertical").performClick()
        compose.onNodeWithTag("studio_vertical").assertIsDisplayed()
        waitForArtwork()
        capture("android-vertical")
        compose.onNodeWithTag("studio_mode_page").performClick()
        waitForArtwork()
        capture("android-paginas")
        compose.onNodeWithTag("studio_mode_guided").performClick()
        waitForArtwork()
        compose.onNodeWithTag("studio_art_inicio").performTouchInput { swipeLeft() }
        compose.onNodeWithTag("studio_art_borrador").assertExists()
        compose.onNodeWithTag("studio_choice_ruta-2").performScrollTo().performClick()
        compose.onNodeWithTag("studio_art_reparacion").assertExists()
        compose.onNodeWithTag("studio_answer_b").performScrollTo().performClick()
        compose.onNodeWithText("Bien razonado").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("studio_next").performClick()
        compose.onNodeWithTag("studio_next").performClick()
        compose.onNodeWithTag("studio_assessment").assertIsDisplayed()
        compose.onNodeWithTag("studio_answer_a").performScrollTo().performClick()
        capture("android-evaluacion")
        compose.onNodeWithTag("studio_assessment_next").performScrollTo().performClick()
        compose.onNodeWithTag("studio_answer_b").performScrollTo().performClick()
        compose.onNodeWithTag("studio_assessment_next").performScrollTo().performClick()
        compose.onNodeWithTag("studio_score").assertTextEquals("2 de 2 correctas")
    }

    private fun waitForArtwork() {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithContentDescription("Luna y Simón miran la fuente averiada en el patio bajo la lluvia.")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun capture(filename: String) {
        val destination = System.getenv("KIANI_STUDIO_EVIDENCE") ?: return
        val directory = File(destination).apply { mkdirs() }
        val bitmap = compose.runOnIdle {
            // Native graphics draws the actual hierarchy without requiring Window PixelCopy.
            check(root.width > 0 && root.height > 0)
            Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).apply {
                root.draw(Canvas(this))
            }
        }
        File(directory, "$filename.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
