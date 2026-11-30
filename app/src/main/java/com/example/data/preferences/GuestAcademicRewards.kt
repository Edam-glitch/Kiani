package com.example.data.preferences

import com.example.data.ai.KnowledgePractice
import com.example.data.ai.KnowledgeProgress
import com.example.data.model.EduCoinRewards

/** Finite rewards for objective local evidence, not formal marks or cloud-authoritative transactions.
 * Stable IDs survive practice-only reset; full guest deletion removes them.
 */
internal object GuestAcademicRewards {
    val CONCEPT_REWARD = EduCoinRewards.PASS_QUIZ.toInt()
    val ROUTE_REWARD = EduCoinRewards.COMPLETE_TOPIC.toInt()

    val values: Map<String, Int> get() =
        KnowledgePractice.exercises.associate { "concept:" + it.conceptId to CONCEPT_REWARD } +
            KnowledgePractice.routes.associate { "route:" + it.id to ROUTE_REWARD }

    fun eligible(evidence: KnowledgeProgress): Set<String> {
        val successful = KnowledgePractice.exercises.map { it.conceptId }.filter { id ->
            evidence.concepts[id]?.successfulVariants?.isNotEmpty() == true
        }.toSet()
        return successful.map { "concept:$it" }.toSet() +
            KnowledgePractice.routes.filter { route -> route.steps.all { it in successful } }
                .map { "route:" + it.id }
    }
}
