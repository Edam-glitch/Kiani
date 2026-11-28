package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test

class ArcadeMissionPlanTest {
    @Test fun everyRouteUsesUniqueRealExercisesAndRestoresExactly() {
        KnowledgePractice.routes.forEach { route ->
            val initial = KnowledgeProgress()
            val plan = ArcadeMissionPlan.create(route.id,initial,100)
            assertEquals(route.steps.toSet(),plan.map { it.conceptId }.toSet())
            assertEquals(route.steps.size,plan.size)
            assertTrue(plan.all { it.variant == 0 })
            assertEquals(plan,ArcadeMissionPlan.restore(route.id,plan.map { it.token }))
            assertEquals(route.steps,initial.plan(route,100))
            assertTrue(initial.concepts.isEmpty())
        }
    }

    @Test fun priorSuccessRaisesVariantAndDueQuestionsComeFirst() {
        val route = KnowledgePractice.routes.first()
        val id = route.steps.first()
        val exercise = requireNotNull(KnowledgePractice.exercise(id))
        val progress = KnowledgeProgress().record(id,exercise.correct,day=100)
        val plan = ArcadeMissionPlan.create(route.id,progress,100)
        assertEquals(id,plan.last().conceptId)
        assertEquals(progress.challenge(id)?.variant,plan.last().variant)
        assertEquals(1,plan.last().variant)
        assertEquals(0,ArcadeMissionPlan.create(route.id,KnowledgeProgress(),100).first().variant)
        val due = ArcadeMissionPlan.create(route.id,progress,101)
        assertEquals(id,due.first().conceptId)
        assertEquals(1,progress.concepts.getValue(id).attempts)
    }

    @Test fun rejectsForeignDuplicateAndInvalidRestoredQuestions() {
        val route = KnowledgePractice.routes.first()
        val token = "${route.steps.first()}:0"
        assertNull(ArcadeMissionPlan.restore(route.id,listOf(token,token)))
        assertNull(ArcadeMissionPlan.restore(route.id,listOf("unknown:0")))
        assertNull(ArcadeMissionPlan.restore(route.id,listOf("${route.steps.first()}:100")))
        assertNull(ArcadeMissionPlan.restore(route.id,emptyList()))
        assertNull(ArcadeMissionPlan.restore("unknown",listOf(token)))
        assertEquals(1,ArcadeMissionPlan.restore(route.id,listOf(token))!!.size)
    }
}
