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
    private val reasons = mapOf(
        KaleMethod.ESPACIADA to "Acertaste todos los retos. Repasa después de una pausa para recordar lo aprendido.",
        KaleMethod.RECUPERACION to "Ya resolviste parte de los retos. Intenta recordar la regla antes de mirar el ejemplo.",
        KaleMethod.DOMINIO to "Afianza la base paso a paso. Revisa un ejemplo y luego intenta resolver otro sin ayuda."
    )

    fun suggestionKey(course: PracticeCourse, profileId: String) = "${course.progressScope(profileId)}:next_method"

    fun reason(method: KaleMethod): String? = reasons[method]

    // A recall-first opening must never narrate the hidden rule or example.
    fun openingSpeech(suggested: KaleMethod?, visibleLesson: String?, label: String): PracticeNarration? {
        val advice = suggested?.let { method ->
            reason(method)?.let { "Mochi recomienda ${method.label}. $it" }
        }
        val lesson = visibleLesson?.takeIf { it.isNotBlank() }
        val action = when {
            advice == null && lesson == null -> return null
            advice == null -> label
            lesson == null -> "Escuchar recomendación"
            else -> "Escuchar recomendación y explicación"
        }
        return PracticeNarration(action, listOfNotNull(advice, lesson).joinToString(" ").forPracticeSpeech())
    }

    fun savedSuggestion(key: String?, course: PracticeCourse, hasManga: Boolean, selected: KaleMethod): KaleMethod? =
        KaleMethod.previous(key, course, hasManga)?.takeIf {
            it != selected && it in reasons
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
