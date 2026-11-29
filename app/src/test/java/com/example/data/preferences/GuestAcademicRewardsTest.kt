package com.example.data.preferences

import com.example.data.ai.KnowledgePractice
import com.example.data.ai.KnowledgeProgress
import com.example.data.model.EduCoinRewards
import org.junit.Assert.*
import org.junit.Test

class GuestAcademicRewardsTest {
    @Test fun onlyUnassistedCorrectEvidenceGrantsOncePerConcept() {
        val id = "math-place"
        val exercise = requireNotNull(KnowledgePractice.exercise(id))
        val wrong = exercise.options.indices.first { it != exercise.correct }
        val initial = GuestProgress().complete("fractions")
        val assisted = KnowledgeProgress().record(id, exercise.correct, assisted = true)
        assertEquals(initial, initial.reconcileAcademicRewards(assisted))
        val failed = assisted.record(id, wrong)
        assertEquals(initial, initial.reconcileAcademicRewards(failed))
        val passed = failed.record(id, exercise.correct)
        val earned = initial.reconcileAcademicRewards(passed)
        assertEquals(initial.koins + EduCoinRewards.PASS_QUIZ.toInt(), earned.koins)
        assertEquals(earned, earned.reconcileAcademicRewards(passed.record(id, exercise.correct)))
        assertEquals(earned, earned.reconcileAcademicRewards(KnowledgeProgress()))
    }

    @Test fun routesAndConceptsHaveFiniteDistinctRewards() {
        var evidence = KnowledgeProgress()
        KnowledgePractice.exercises.forEach { exercise ->
            evidence = evidence.record(exercise.conceptId, exercise.correct)
        }
        val initial = GuestProgress.ALLOWED_LESSONS.fold(GuestProgress()) { p, id -> p.complete(id) }
        val earned = initial.reconcileAcademicRewards(evidence)
        assertEquals(KnowledgePractice.exercises.size + KnowledgePractice.routes.size, earned.academicRewardIds.size)
        assertEquals(20 * GuestProgress.ALLOWED_LESSONS.size + 25 * KnowledgePractice.exercises.size + 50 * KnowledgePractice.routes.size, earned.koins)
        assertEquals(earned, earned.reconcileAcademicRewards(evidence))
        val bought = earned.purchaseSharedCosmetic("skin_especial")
        assertEquals(earned.koins - 350, bought.koins)
        assertEquals("skin_especial", bought.equippedColor)
        assertEquals(bought, bought.reconcileAcademicRewards(evidence))
    }
}
