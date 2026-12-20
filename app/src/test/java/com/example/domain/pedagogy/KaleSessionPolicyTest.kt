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
        assertEquals(course.next(false).prompt, support.first(course, 2).prompt)
        assertEquals(course.next(false).prompt, support.followUp(course, true).prompt)
        assertEquals(course.next(true).prompt, challenge.first(course, 0).prompt)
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
