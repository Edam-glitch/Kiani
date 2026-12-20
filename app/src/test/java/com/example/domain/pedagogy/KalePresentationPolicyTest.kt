package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KalePresentationPolicyTest {
    @Test fun automaticModeUsesCurrentRecommendationWithoutCreatingALabel() {
        val guided = KalePresentationPolicy.plan(PedagogicalStrategy.APRENDIZAJE_DOMINIO)
        val focused = KalePresentationPolicy.plan(PedagogicalStrategy.RECUPERACION_ACTIVA)
        val classic = KalePresentationPolicy.plan(PedagogicalStrategy.CONSTRUCTIVISMO)
        assertEquals(KalePresentationMode.GUIDED, guided.mode)
        assertTrue(guided.revealRuleInitially && guided.automatic)
        assertEquals(KalePresentationMode.FOCUS, focused.mode)
        assertFalse(focused.revealRuleInitially)
        assertEquals(KalePresentationMode.CLASSIC, classic.mode)
    }

    @Test fun explicitChoiceAlwaysOverridesRecommendationAndRemainsReversible() {
        for (strategy in PedagogicalStrategy.entries) {
            assertEquals(KalePresentationMode.CLASSIC,
                KalePresentationPolicy.plan(strategy, KalePresentationChoice.CLASSIC).mode)
            assertEquals(KalePresentationMode.FOCUS,
                KalePresentationPolicy.plan(strategy, KalePresentationChoice.FOCUS).mode)
            assertEquals(KalePresentationMode.GUIDED,
                KalePresentationPolicy.plan(strategy, KalePresentationChoice.GUIDED).mode)
        }
        assertEquals(KalePresentationChoice.AUTO, KalePresentationChoice.fromKey("unknown"))
        assertTrue(KalePresentationPolicy.plan(
            PedagogicalStrategy.CARGA_COGNITIVA,
            KalePresentationChoice.CLASSIC
        ).automatic.not())
    }

    @Test fun everyPlanKeepsTouchFriendlySpacingAndOnlyGuidedRevealsHelp() {
        for (strategy in PedagogicalStrategy.entries) {
            for (choice in KalePresentationChoice.entries) {
                val plan = KalePresentationPolicy.plan(strategy, choice)
                assertTrue(plan.spacingDp in 12..18)
                assertEquals(plan.mode == KalePresentationMode.GUIDED, plan.revealRuleInitially)
                assertTrue(plan.description.isNotBlank())
            }
        }
    }
}
