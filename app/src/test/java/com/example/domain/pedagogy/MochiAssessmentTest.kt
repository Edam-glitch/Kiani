package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MochiAssessmentTest {
    @Test fun perfectTraditionalResultAdvancesToSpacedReview() {
        val summary = MochiAssessment.summarize(3, 3, KaleMethod.EXPERIENCIAL)
        assertEquals(100, summary.percent)
        assertEquals(KaleTraditionalBand.MASTERED, summary.traditionalBand)
        assertEquals(KaleNextAction.ADVANCE, summary.decision.action)
        assertEquals(KaleMethod.ESPACIADA, summary.decision.recommendedMethod)
        assertTrue(summary.nextClass.contains("siguiente objetivo"))
        assertFalse(summary.grantsReward)
    }

    @Test fun partialTraditionalResultKeepsTheSkillAndAdaptsTheNextClass() {
        val summary = MochiAssessment.summarize(2, 3, KaleMethod.AUDITIVO)
        assertEquals(67, summary.percent)
        assertEquals(KaleTraditionalBand.DEVELOPING, summary.traditionalBand)
        assertEquals(KaleNextAction.PRACTICE, summary.decision.action)
        assertEquals(KaleMethod.RECUPERACION, summary.decision.recommendedMethod)
        assertTrue(summary.nextClass.contains("misma habilidad"))
    }

    @Test fun lowResultReinforcesWithoutAwardOrSpeedPenalty() {
        val summary = MochiAssessment.summarize(0, 2, KaleMethod.DOMINIO)
        assertEquals(0, summary.percent)
        assertEquals(KaleTraditionalBand.REINFORCEMENT, summary.traditionalBand)
        assertEquals(KaleNextAction.REINFORCE, summary.decision.action)
        assertEquals(KaleMethod.DOMINIO, summary.decision.recommendedMethod)
        assertFalse(summary.grantsReward)
        assertFalse(summary.nextClass.contains("rápido", ignoreCase = true))
        assertFalse(summary.nextClass.contains("lento", ignoreCase = true))
    }

    @Test fun invalidTraditionalCountsAreRejectedBeforeCreatingARoute() {
        listOf(-1 to 2, 3 to 2, 0 to 0).forEach { (correct, total) ->
            assertTrue(runCatching {
                MochiAssessment.summarize(correct, total, KaleMethod.DOMINIO)
            }.isFailure)
        }
    }
}
