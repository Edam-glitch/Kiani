package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Test

class KaleReviewFormatTest {
    @Test fun masteryReviewStartsWithAnAvailableExampleAndKeepsAudio() {
        for (course in PracticeCourse.entries) {
            val decision = KalePracticeEvaluator.decide(0, 3, KaleMethod.AUDITIVO)
            val audio = KaleMediaPlanner.plan(course, KaleMethod.AUDITIVO, false)
            assertEquals(KaleMediaMode.NARRATED_EXAMPLE, audio.reviewFormat(decision, null))
            assertEquals(KaleMediaMode.VOICE, audio.reviewFormat(null, null))
            val plain = KaleMediaPlanner.plan(course, KaleMethod.DOMINIO, false)
            assertEquals(KaleMediaMode.EXAMPLE, plain.reviewFormat(decision, null))
            assertEquals(plain.primary, plain.copy(available = setOf(plain.primary)).reviewFormat(decision, null))
            val reading = KaleMediaPlanner.plan(course, KaleMethod.DOMINIO, false, KaleMediaMode.TEXT)
            assertEquals(KaleMediaMode.TEXT, reading.reviewFormat(decision, KaleMediaMode.TEXT))
        }
    }

    @Test fun recallAndAdvancementKeepOriginalOrder() {
        val plan = KaleMediaPlanner.plan(PracticeCourse.PERCENTAGE, KaleMethod.RECUPERACION, false)
        for (score in 2..3) {
            val decision = KalePracticeEvaluator.decide(score, 3, KaleMethod.RECUPERACION)
            assertEquals(plan.primary, plan.reviewFormat(decision, null))
        }
    }

    @Test fun onlyPartialResultsWithRecoveryAskForRecall() {
        for (total in 2..3) for (correct in 0..total) {
            val decision = KalePracticeEvaluator.decide(correct, total, KaleMethod.AUDITIVO)
            assertEquals(correct < total && correct * 2 >= total, decision.promptsRecall)
            assertEquals(false, KalePracticeEvaluator.decide(correct, total, KaleMethod.DOMINIO).promptsRecall)
        }
    }
}
