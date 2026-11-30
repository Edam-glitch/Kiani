package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.model.ActivityKind
import com.example.data.model.EvaluationType
import com.example.data.model.GeneratedLesson
import com.example.data.model.LessonActivity
import com.example.ui.screens.LessonPlayerScreen
import com.example.ui.theme.MentiTheme
import com.example.ui.viewmodel.LessonSessionUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h640dp")
class LessonPlayerAssessmentTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun identicalOrderingTokensCanBeSelectedAndGradedIndependently() {
        val activity = LessonActivity(
            id = "repeated",
            kind = ActivityKind.ORDER_STEPS,
            prompt = "Forma la secuencia",
            contextCard = "",
            options = listOf("Más", "Uno", "Uno"),
            correctAnswer = "Uno|Más|Uno",
            hint = "",
            explanation = "La secuencia conserva las dos fichas Uno.",
            alternativeExample = ""
        )
        val lesson = GeneratedLesson(
            topicId = "sequence",
            topicTitle = "Secuencias",
            lessonIndex = 0,
            lessonTitle = "Orden",
            evaluationType = EvaluationType.QUIZ_LECCION,
            approachUsed = "",
            estimatedMinutes = 1,
            microIntroTitle = "",
            microIntroBody = "",
            colombianExample = "",
            petEncouragement = "",
            activities = listOf(activity)
        )
        val results = mutableListOf<Pair<Boolean, Double>>()
        composeRule.setContent {
            MentiTheme {
                LessonPlayerScreen(
                    state = LessonSessionUiState(lesson = lesson, showingIntro = false),
                    pet = null,
                    extraHintsAvailable = 0,
                    passingGrade = 3.0,
                    hapticsEnabled = false,
                    onBeginActivities = {},
                    onRequestHint = {},
                    onToggleAlternativeExample = {},
                    onEvaluateOpenAnswer = {},
                    onAdvanceActivity = { correct, score, _ -> results += correct to score },
                    onClose = {}
                )
            }
        }

        fun press(tag: String) {
            composeRule.onNodeWithTag(tag).performScrollTo().performClick()
        }

        composeRule.onNodeWithTag("lesson_check_button").assertIsNotEnabled()
        press("order_available_1")
        press("order_available_0")
        press("order_available_2")
        press("lesson_check_button")
        composeRule.onNodeWithText(activity.explanation).performScrollTo().assertIsDisplayed()
        press("lesson_next_button")
        composeRule.runOnIdle { assertEquals(listOf(true to 1.0), results) }
    }
}
