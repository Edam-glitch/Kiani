package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.LearningTopic
import com.example.data.model.StudentProfile
import com.example.data.preferences.AccessibilitySettings
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.ui.theme.MentiTheme
import com.example.ui.viewmodel.DashboardData
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class KaleTopicPracticeUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectedTopicOpensExistingVerifiedTeacherWithoutRequestingRemoteLesson() {
        var requests = 0
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(
                        profile = StudentProfile(userId = "kale-topic-ui", testCompleted = true),
                        topics = listOf(LearningTopic(id = "water", title = "Ciclo del agua",
                            subject = "Ciencias Naturales", totalLessons = 1))
                    ),
                    onStartLesson = { _, _, _ -> requests++ },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {}
                )
            }
        }
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("topic_verified_practice_water"))
        compose.onNodeWithTag("topic_verified_practice_water").performClick()
        compose.onNodeWithText("Ciclo del agua con Mochi").assertIsDisplayed()
        assertEquals(0, requests)
    }
    @Test fun connectedProfileMethodActuallyOpensTheMatchingTeacherMethodWithoutRemoteGeneration() {
        val courses = mutableListOf<String>()
        var requests = 0
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                LearnScreen(
                    data = DashboardData(profile = StudentProfile(userId = "kale-connected-ui", grade = "secundaria",
                        testCompleted = true), hasEducationalProfile = true),
                    onStartLesson = { _, _, _ -> requests++ },
                    onStartMinigame = {}, onDeleteTopic = {}, onOpenPetWorld = {}, onGoHomeToAddTopics = {},
                    connectedRecommendation = { course ->
                        courses.add(course)
                        PedagogicalStrategy.APRENDIZAJE_DOMINIO.key
                    }
                )
            }
        }
        compose.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_open_verified_math"))
        compose.onNodeWithTag("learn_open_verified_math").performClick()
        compose.onNodeWithTag("kale_method_picker").performScrollTo().assertTextContains("Aprendizaje por dominio")
        assertEquals(listOf("percent"), courses)
        assertEquals(0, requests)
    }

}
