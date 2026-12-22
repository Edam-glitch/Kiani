package com.example.domain.pedagogy

/**
 * Deterministic adaptive decision for the reviewed practice.
 * It uses only correctness; time, reading speed and optional drafts never lower the result.
 */
internal enum class KaleNextAction { ADVANCE, PRACTICE, REINFORCE }

internal data class KaleEvaluationDecision(
    val action: KaleNextAction,
    val recommendedMethod: KaleMethod,
    val message: String
)

internal object KalePracticeEvaluator {
    fun savedSuggestion(key: String?, course: PracticeCourse, hasManga: Boolean, selected: KaleMethod): KaleMethod? =
        KaleMethod.previous(key, course, hasManga)?.takeIf {
            it != selected && it in setOf(KaleMethod.ESPACIADA, KaleMethod.RECUPERACION, KaleMethod.DOMINIO)
        }


    fun decide(correct: Int, total: Int, currentMethod: KaleMethod): KaleEvaluationDecision {
        require(total in 1..20 && correct in 0..total)
        return when {
            correct == total -> KaleEvaluationDecision(
                KaleNextAction.ADVANCE,
                KaleMethod.ESPACIADA,
                "Comprendiste los $total retos. Puedes avanzar y volver después con un repaso breve."
            )
            correct * 2 >= total && currentMethod == KaleMethod.DOMINIO -> KaleEvaluationDecision(
                KaleNextAction.PRACTICE,
                KaleMethod.DOMINIO,
                "Ya resolviste una parte. Revisa paso a paso el ejemplo y vuelve a intentar el reto."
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
        }
    }
}
