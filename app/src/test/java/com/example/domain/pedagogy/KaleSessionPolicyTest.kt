package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KaleSessionPolicyTest {
    @Test fun automaticPaceUsesBriefMicrolearningAndCompleteOtherMethods() {
        val brief = KaleSessionPolicy.plan(KaleMethod.MICROAPRENDIZAJE)
        val complete = KaleSessionPolicy.plan(KaleMethod.EXPERIENCIAL)
        assertEquals(KalePaceChoice.BRIEF, brief.pace)
        assertEquals(2, brief.maxStage)
        assertEquals(KalePaceChoice.COMPLETE, complete.pace)
        assertEquals(3, complete.maxStage)
        assertTrue(brief.description.contains("sin límite de tiempo"))
    }

    @Test fun learnerChoicesOverrideAutomaticPlanAndRemainReversible() {
        for (method in KaleMethod.entries) {
            assertEquals(2, KaleSessionPolicy.plan(method, KalePaceChoice.BRIEF).maxStage)
            assertEquals(3, KaleSessionPolicy.plan(method, KalePaceChoice.COMPLETE).maxStage)
        }
        assertEquals(KalePaceChoice.AUTO, KalePaceChoice.fromKey("unknown"))
        assertEquals(KaleChallengeChoice.AUTO, KaleChallengeChoice.fromKey("unknown"))
    }

    @Test fun personalBestsKeepCourseOwnerAndLengthSeparate() {
        val brief = KaleSessionPolicy.plan(KaleMethod.MICROAPRENDIZAJE)
        val full = KaleSessionPolicy.plan(KaleMethod.DOMINIO)
        val scope = PracticeCourse.WATER.progressScope("ana")
        val keys = listOf(brief.bestKey(scope), full.bestKey(scope),
            brief.bestKey(PracticeCourse.WATER.progressScope("luz")),
            brief.bestKey(PracticeCourse.READING.progressScope("ana")))
        assertEquals(4, keys.distinct().size)
        assertEquals(2, brief.previousBest(2, 3))
        assertEquals(3, full.previousBest(-1, 3))
        assertEquals(0, full.previousBest(0, 2))
        assertEquals(null, brief.previousBest(-1, 2))
        assertEquals(null, full.previousBest(-1, 2))
        assertEquals(null, brief.previousBest(3, 3))
    }

    @Test fun noSessionCountsTheSameExerciseTwice() {
        for (course in PracticeCourse.entries) for (level in KaleChallengeChoice.entries) {
            val plan = KaleSessionPolicy.plan(KaleMethod.EXPERIENCIAL, challengeChoice = level)
            for (review in listOf(null, 0, 1, 2)) for (correct in listOf(true, false)) {
                assertFalse("$course / $level / $review / $correct",
                    plan.first(course, review).prompt == plan.followUp(course, correct).prompt)
            }
        }
    }

    @Test fun challengeControlSelectsOnlyReviewedSupportOrChallengeExercises() {
        val support = KaleSessionPolicy.plan(
            KaleMethod.EXPERIENCIAL,
            KalePaceChoice.COMPLETE,
            KaleChallengeChoice.SUPPORT
        )
        val challenge = KaleSessionPolicy.plan(
            KaleMethod.EXPERIENCIAL,
            KalePaceChoice.COMPLETE,
            KaleChallengeChoice.CHALLENGE
        )
        val course = PracticeCourse.READING
        assertEquals(course.first(null).prompt, support.first(course, 2).prompt)
        assertEquals(course.next(false).prompt, support.followUp(course, true).prompt)
        assertEquals(course.first(2).prompt, challenge.first(course, 0).prompt)
        assertEquals(course.next(true).prompt, challenge.followUp(course, false).prompt)
    }

    @Test fun automaticDifficultyUsesCorrectnessAndNeverReceivesResponseTime() {
        val plan = KaleSessionPolicy.plan(KaleMethod.EXPERIENCIAL)
        val course = PracticeCourse.WATER
        assertEquals(course.next(false).prompt, plan.followUp(course, false).prompt)
        assertEquals(course.next(true).prompt, plan.followUp(course, true).prompt)
        assertFalse(plan.description.contains("rápido", ignoreCase = true))
        assertFalse(plan.description.contains("lento", ignoreCase = true))
    }
}
