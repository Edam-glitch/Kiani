package com.example.ui.viewmodel

import kotlinx.coroutines.flow.MutableStateFlow
import com.example.ui.components.OfflineLearningLibrary

import com.example.data.model.ActivityKind
import com.example.data.model.EvaluationType
import com.example.data.model.GeneratedLesson
import com.example.data.model.LessonActivity
import org.junit.Assert.*
import org.junit.Test

class LessonActionsTest {
    @Test fun retryClaimsOnlyFailedFinalSaveAndPreservesResult() {
        val last = start().copy(currentActivityIndex = 1)
        val flow = MutableStateFlow(last)
        val pending = requireNotNull(last.submitActivity(flow, true, 1.0, null))
        val failed = pending.copy(loading = false, error = "error")
        flow.value = failed
        assertNull(failed.submitActivity(flow, true, 1.0, null))
        assertEquals(pending, failed.retrySave(flow))
        assertEquals(pending, flow.value)
        assertNull(failed.retrySave(flow))
        flow.value = failed.copy(attemptId = "B")
        assertNull(failed.retrySave(flow))
        flow.value = start().copy(error = "error")
        assertNull(flow.value.retrySave(flow))
    }

    private fun lesson() = GeneratedLesson(
        topicId = "test", topicTitle = "Agua", lessonIndex = 0, lessonTitle = "El ciclo",
        evaluationType = EvaluationType.QUIZ_LECCION, approachUsed = "experiencial",
        strategyUsed = "kolb_experiencial", estimatedMinutes = 4,
        microIntroTitle = "Evaporación", microIntroBody = "El agua pasa a vapor.",
        colombianExample = "Un charco se seca.", petEncouragement = "¡Vamos!",
        activities = listOf(LessonActivity(id = "1", kind = ActivityKind.MULTIPLE_CHOICE,
            prompt = "¿Qué se forma?", contextCard = "", options = listOf("Vapor","Hielo"),
            correctAnswer = "Vapor", hint = "", explanation = "", alternativeExample = ""))
    )

    private fun start(): LessonSessionUiState {
        val content = lesson()
        val activities = content.activities + content.activities.single().copy(id = "2")
        return LessonSessionUiState(lesson = content.copy(activities = activities), showingIntro = false, attemptId = "A")
    }

    @Test fun extraHintRequiresFreeHintAndOneSuccessfulDebit() = kotlinx.coroutines.runBlocking {
        val flow = MutableStateFlow(start())
        flow.value.requestExtraHint(flow) { error("No free hint yet") }
        assertTrue(flow.value.revealHint(flow))
        val shown = flow.value
        shown.requestExtraHint(flow) { false }
        assertFalse(flow.value.showExtraHint)
        shown.requestExtraHint(flow) { true }
        assertTrue(flow.value.showExtraHint)
        shown.requestExtraHint(flow) { error("Repeated tap") }
        flow.value.requestExtraHint(flow) { error("Already visible") }
        assertNotNull(flow.value.submitActivity(flow, true, 1.0, null))
        assertFalse(flow.value.showExtraHint)
        shown.requestExtraHint(flow) { error("Previous activity") }
    }

    @Test fun staleHintsAndAnswersNeverReachTheNextQuestion() {
        val first = start()
        val flow = MutableStateFlow(first)
        assertTrue(first.revealHint(flow))
        assertFalse(first.revealHint(flow))
        assertFalse(flow.value.revealHint(flow))
        assertNotNull(flow.value.submitActivity(flow, false, 0.0, "agua"))
        assertFalse(first.revealHint(flow))
        first.toggleExample(flow)
        assertFalse(flow.value.showAlternativeExample)
        assertEquals(1, flow.value.hintsUsedCount)
        assertFalse(flow.value.showHint)
        assertNull(first.submitActivity(flow, true, 1.0, null))
        assertEquals(1, flow.value.currentActivityIndex)
        assertEquals(0, flow.value.correctCount)
        assertTrue(flow.value.revealHint(flow))
        assertEquals(2, flow.value.hintsUsedCount)
    }

    @Test fun onlyOneFinalSubmissionAndNoActionsWhileSaving() {
        val last = start().copy(currentActivityIndex = 1)
        val flow = MutableStateFlow(last)
        assertNotNull(last.submitActivity(flow, true, 1.0, null))
        assertNull(last.submitActivity(flow, true, 1.0, null))
        assertTrue(flow.value.loading)
        assertEquals(1, flow.value.correctCount)
        assertEquals(1.0, flow.value.earnedScorePoints, 0.0)
        assertFalse(flow.value.revealHint(flow))
        assertNull(flow.value.submitActivity(flow, true, 1.0, null))
    }

    @Test fun restartingTheSameLessonRejectsPreviousCallbacks() {
        val old = start()
        val flow = MutableStateFlow(old.copy(attemptId = "B"))
        assertFalse(old.revealHint(flow))
        assertNull(old.submitActivity(flow, true, 1.0, null))
        assertNull(flow.value.submitActivity(flow, true, Double.NaN, null))
        assertEquals(0, flow.value.currentActivityIndex)
    }

    @Test fun privateActivitiesKeepReviewedHintsAndPassagesAcrossTheCatalog() {
        for (card in OfflineLearningLibrary.cards) {
            val content = requireNotNull(OfflineLearningLibrary.open(card.id))
            val activities = content.privateActivities()
            val guided = content.privateActivities(guided = true)
            activities.forEachIndexed { index, original ->
                val adapted = guided[index]
                assertTrue(adapted.contextCard.startsWith(original.contextCard))
                assertNotEquals(original.contextCard, adapted.contextCard)
                assertEquals(original, adapted.copy(contextCard = original.contextCard))
            }
            assertEquals(content.questions.size, activities.size)
            content.questions.forEachIndexed { index, question ->
                val activity = activities[index]
                assertEquals(question.passage.orEmpty(), activity.contextCard)
                assertEquals(question.reviewHint?.takeIf { it.isNotBlank() } ?: content.intro, activity.hint)
                assertEquals(question.choices[question.correctIndex], activity.correctAnswer)
                assertNotEquals(question.explanation, activity.hint)
            }
        }
    }
}
