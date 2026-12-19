package com.example.domain.pedagogy

/**
 * Deterministic adaptive decision for the verified two-challenge practice.
 * It uses only correctness; time, reading speed and optional drafts never lower the result.
 */
internal enum class KaleNextAction { ADVANCE, PRACTICE, REINFORCE }

internal data class KaleEvaluationDecision(
    val action: KaleNextAction,
    val recommendedMethod: KaleMethod,
    val message: String
)

internal object KalePracticeEvaluator {
    fun decide(correct: Int, total: Int, currentMethod: KaleMethod): KaleEvaluationDecision {
        require(total in 1..20 && correct in 0..total)
        return when {
            correct == total -> KaleEvaluationDecision(
                KaleNextAction.ADVANCE,
                KaleMethod.ESPACIADA,
                "Comprendiste los dos retos. Puedes avanzar y volver después con un repaso breve."
            )
            correct * 2 >= total -> KaleEvaluationDecision(
                KaleNextAction.PRACTICE,
                KaleMethod.RECUPERACION,
                "Ya resolviste una parte. Practica otra vez recordando la regla antes de mirar el ejemplo."
            )
            else -> KaleEvaluationDecision(
                KaleNextAction.REINFORCE,
                KaleMethod.DOMINIO,
                "Vamos a reforzar el fundamento paso a paso antes de avanzar."
            )
        }.let { decision ->
            // Keep an already-more-supportive choice; never remove learner control.
            if (decision.action != KaleNextAction.ADVANCE &&
                currentMethod == KaleMethod.DOMINIO
            ) decision.copy(recommendedMethod = currentMethod) else decision
        }
    }
}
