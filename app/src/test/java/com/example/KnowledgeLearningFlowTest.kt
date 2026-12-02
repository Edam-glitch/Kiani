package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.KianiKnowledgeBase
import com.example.data.ai.KnowledgePractice
import com.example.data.ai.KnowledgeProgress
import com.example.ui.components.manga.StudioLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Covers the recovered library -> route -> exercise -> Manga assessment path without inference. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KnowledgeLearningFlowTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun everyRouteStepHasAConceptAndAnExercise() {
        assertTrue(KnowledgePractice.routes.isNotEmpty())
        KnowledgePractice.routes.forEach { route ->
            assertTrue("Ruta vacía: ${route.id}", route.steps.isNotEmpty())
            route.steps.forEach { id ->
                assertNotNull("Concepto ausente: $id", KianiKnowledgeBase.concepts.firstOrNull { it.id == id })
                assertNotNull("Ejercicio ausente: $id", KnowledgePractice.exercise(id))
                assertTrue("Variantes ausentes: $id", KnowledgeProgress.available(id).isNotEmpty())
            }
        }
    }

    @Test
    fun routeEvaluationScoresOnlySubmittedAnswersAndKeepsReviewSeparate() {
        val route = KnowledgePractice.routes.first()
        val correct = route.steps.associateWith { id -> KnowledgePractice.exercise(id)!!.correct }
        val result = KnowledgePractice.evaluate(route, correct)
        assertNotNull(result)
        assertEquals(route.steps.size, result!!.correct)
        assertTrue(result.reviewIds.isEmpty())

        val withOneMiss = correct + (route.steps.first() to
            (KnowledgePractice.exercise(route.steps.first())!!.correct + 1) % 3)
        val partial = KnowledgePractice.evaluate(route, withOneMiss)
        assertNotNull(partial)
        assertEquals(listOf(route.steps.first()), partial!!.reviewIds)
        assertEquals(route.steps.size - 1, partial.correct)
    }

    @Test
    fun unseenRouteStartsAtItsFirstStepAndDoesNotInventMastery() {
        val route = KnowledgePractice.routes.first()
        assertEquals(route.steps.distinct(), KnowledgeProgress().plan(route))
        assertTrue(KnowledgeProgress().recommendedRoute() != null)
    }

    @Test
    fun fiveBundledMangaChaptersExposeCurriculumAndAssessment() {
        assertEquals(5, StudioLibrary.ids.size)
        StudioLibrary.ids.forEach { id ->
            val edition = StudioLibrary.open(context, id)
            assertEquals(id, edition.chapter.id)
            assertTrue("Ink vacío: $id", edition.ink.isNotBlank())
            assertTrue("Inicio ausente: $id", edition.chapter.byId.containsKey(edition.chapter.start))
            assertTrue("Evaluación ausente: $id", edition.chapter.assessment.isNotEmpty())
            assertTrue("Objetivos ausentes: $id", edition.chapter.objectives.isNotEmpty())
            assertTrue("Estrategias ausentes: $id", edition.chapter.strategies.isNotEmpty())
        }
    }
}
