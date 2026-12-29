package com.example.ui.screens

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.ui.components.WaterJourneyComic
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class ComicCompletionUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun libraryKeepsSeparateLessonsAndDiscardsOnlyTheSelectedReview() {
        val restoration = androidx.compose.ui.test.junit4.StateRestorationTester(compose)
        restoration.setContent {
            DiagnosticBankLab(onClose = { error("Unexpected exit") }, profileId = "library", persistReading = false)
        }
        fun open(id: String, status: String = "3 retos · Escuchar o leer") {
            compose.waitUntil(10000) {
                compose.onAllNodesWithTag("practice_library_scroll").fetchSemanticsNodes().isNotEmpty()
            }
            val tag = "offline_lesson_$id"
            compose.onNodeWithTag("practice_library_scroll").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).assertTextContains(status).performClick()
        }
        fun next() = compose.onNodeWithTag("offline_next").performClick()
        fun leave() = compose.onNodeWithTag("lesson_return").performClick()
        fun answer(choice: Int) {
            compose.onNodeWithTag("offline_option_$choice").performScrollTo().performClick()
            next()
            next()
        }
        open("savings")
        next()
        answer(0)
        answer(0)
        answer(2)
        leave()
        open("fractions")
        next()
        answer(1)
        leave()
        val filter = compose.onNodeWithTag("library_pending_filter")
        filter.assertTextContains("Solo pendientes (2)").performClick()
        restoration.emulateSavedInstanceStateRestore()
        filter.assertIsSelected()
        open("savings", "Repasar 1 reto pendiente")
        compose.onNodeWithTag("lesson_evaluator_recommendation").assertTextContains("reto 2", substring = true)
        compose.onNodeWithTag("lesson_discard_review").performScrollTo().performClick()
        filter.assertIsSelected().assertTextContains("Solo pendientes (1)")
        compose.onNodeWithTag("offline_lesson_savings").assertDoesNotExist()
        filter.performClick()
        open("savings")
        compose.onNodeWithText("Comenzar práctica").assertExists()
        leave()
        open("fractions", "Continuar práctica · Reto 2 de 3")
        compose.onNodeWithText("Reto 2 de 3").assertExists()
        answer(3)
        answer(0)
        compose.onNodeWithTag("lesson_teacher_review").performScrollTo().performClick()
        leave()
        filter.performClick()
        open("fractions", "Continuar con Mochi Profesor · Reto 1 de 1")
        answer(2)
        next()
        filter.assertDoesNotExist()
        open("fractions")
        compose.onNodeWithText("Comenzar práctica").assertExists()
    }

    @Test fun libraryOffersWaterPracticeOnlyAfterSubmittingTheChallenge() {
        val speed = mutableStateOf(1.15f)
        var selected: String? = null
        compose.setContent {
            DiagnosticBankLab(onClose = {}, profileId = "library", persistReading = false,
                narrationSpeed = speed, onPractice = { selected = it })
        }
        compose.waitUntil(10000) {
            compose.onAllNodesWithTag("practice_library_scroll").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("practice_library_scroll").performScrollToNode(hasTestTag("local_comic_water_cycle"))
        compose.onNodeWithTag("local_comic_water_cycle").performClick()
        compose.onNodeWithTag("narration_speed").assertTextEquals("1,15×").performClick()
        compose.runOnIdle { assertEquals(.8f, speed.value) }
        repeat(3) { compose.onNodeWithTag("manga_next").performClick() }
        compose.onNodeWithTag("manga_practice_mochi").assertDoesNotExist()
        compose.onNodeWithTag("manga_option_${WaterJourneyComic.correctId}").performScrollTo().performClick()
        compose.onNodeWithTag("manga_submit").performClick()
        compose.onNodeWithTag("narration_speed").assertTextEquals("0,8×")
        compose.onNodeWithTag("manga_practice_mochi").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("water", selected) }
    }

    @Test fun completionAndReplayAreIsolatedWhenSwitchingStudents() {
        val comic = WaterJourneyComic.content
        fun key(id: String) = "$id:${comic.activityId}:${comic.activityVersion}"
        val reading = RuntimeEnvironment.getApplication()
            .getSharedPreferences("kiani_manga_reading", Context.MODE_PRIVATE)
        reading.edit().putInt(key("ana"), ComicBookmark.CHALLENGE).putInt(key("luz"), 1).apply()
        val owner = mutableStateOf("ana")
        compose.setContent {
            DiagnosticBankLab(onClose = {}, profileId = owner.value, openWaterComic = true, onPractice = { error("Unexpected practice") })
        }
        compose.onNodeWithTag("manga_option_${WaterJourneyComic.correctId}").performScrollTo().performClick()
        compose.onNodeWithTag("manga_submit").performClick()
        compose.onNodeWithTag("manga_practice_mochi").assertDoesNotExist()
        compose.onNodeWithText("¡Descubriste el ciclo!").assertIsDisplayed()
        compose.runOnIdle {
            assertFalse(reading.contains(key("ana")))
            assertTrue(reading.getBoolean(key("ana") + ":read", false))
            assertEquals(1, reading.getInt(key("luz"), -1))
            assertFalse(reading.contains(key("luz") + ":read"))
            owner.value = "luz"
        }
        compose.onNodeWithText("Viñeta 2 de 3").assertIsDisplayed()
        compose.runOnIdle { owner.value = "ana" }
        compose.onNodeWithText("Viñeta 1 de 3").assertIsDisplayed()
        compose.onNodeWithTag("manga_practice_mochi").assertDoesNotExist()
        compose.onNodeWithText("¡Descubriste el ciclo!").assertDoesNotExist()
    }
}
