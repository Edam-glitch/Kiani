package com.example.ui.components

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.LocalEducationStore
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.ui.theme.MentiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h740dp")
class LocalEducationTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun createsIsolatedProfilesAndSchedulesReviewsWithoutPersonalFields() {
        val alice = LocalEducationStore(context, "first-google-user")
        val bob = LocalEducationStore(context, "second-google-user")
        assertFalse(alice.exists())
        assertEquals("autodidacta", alice.initialize()?.level)
        assertTrue(alice.exists())
        val selected = PedagogicalStrategy.CONSTRUCTIVISMO
        val attempt = requireNotNull(alice.update { it.withLevel("primaria").finish("fractions", "session", 1, 3, 100, selected) })
        val reopened = LocalEducationStore(context, "first-google-user")
        assertEquals(attempt, reopened.load())
        assertEquals(attempt, reopened.update { it.finish("fractions", "session", 3, 3, 200, selected) })
        assertFalse(bob.exists())
        assertTrue(bob.initialize()!!.progress.isEmpty())
        assertEquals(listOf("Primera práctica"), attempt.achievements)
        assertEquals(listOf("ecosystem", "fractions"), attempt.recommendations(listOf("fractions", "ecosystem"), 200))
        assertEquals(PedagogicalStrategy.REPETICION_ESPACIADA, recommendedLocalStrategy(attempt, "fractions", 100_000_000))
        val preferences = context.getSharedPreferences("kiani_local_education", Context.MODE_PRIVATE).all
        assertTrue(preferences.keys.none { it.contains("google-user") })
        assertTrue(preferences.values.none { value -> listOf("nickname", "email", "gender", "dateOfBirth").any { value.toString().contains(it) } })
    }

    @Test fun allFifteenMethodsHaveDistinctActivitiesForTheSameLesson() {
        val lesson = requireNotNull(OfflineLearningLibrary.open("ecosystem"))
        val activities = PedagogicalStrategy.entries.map { it.localTask(lesson) }
        assertEquals(15, activities.toSet().size)
        assertTrue(activities.all { it.isNotBlank() })
    }

    @Test fun finishesARealLessonPersistsResultsAndUnlocksLocalAchievements() {
        val store = LocalEducationStore(context, "offline-lesson-user")
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("fractions", {}, initialStrategy = PedagogicalStrategy.RECUPERACION_ACTIVA,
                    onCompleted = { session, correct, total, strategy ->
                        withContext(Dispatchers.IO) { store.update { it.finish("fractions", session, correct, total, 100, strategy) } != null }
                    })
            }
        }
        compose.onNodeWithText("Ver explicación y ejemplo").performScrollTo().performClick()
        compose.onNodeWithText("El concepto").performScrollTo().assertIsDisplayed()
        val next = compose.onNodeWithTag("offline_next")
        next.performClick()
        listOf(1, 3, 2).forEach { choice ->
            compose.onNodeWithTag("offline_option_$choice").performScrollTo().performClick()
            next.performClick()
            next.performClick()
        }
        compose.waitUntil(5_000) { store.load().progress.containsKey("fractions") }
        compose.onNodeWithText("Práctica completada").assertIsDisplayed()
        assertEquals(listOf("Primera práctica", "Primer dominio"), store.load().achievements)
    }
}
