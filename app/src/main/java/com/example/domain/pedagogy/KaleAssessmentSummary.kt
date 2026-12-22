package com.example.domain.pedagogy

internal enum class AssessmentView {
    SUMMARY, CORRECTIONS, EXAMPLE;

    fun toggle(target: AssessmentView): AssessmentView = if (this == target) SUMMARY else target
}

internal enum class KaleTraditionalBand(val label: String) {
    MASTERED("Dominio comprobado"),
    DEVELOPING("En progreso"),
    REINFORCEMENT("Necesita refuerzo")
}

internal data class KaleAssessmentSummary(
    val correct: Int,
    val total: Int,
    val percent: Int,
    val traditionalBand: KaleTraditionalBand,
    val decision: KaleEvaluationDecision,
    val nextClass: String,
    val grantsReward: Boolean = false
) {
    fun missedStages(results: List<Boolean>): List<Int> {
        require(results.size == total && results.count { it } == correct)
        return results.mapIndexedNotNull { index, passed -> if (passed) null else index + 1 }
    }

    fun spokenCorrections(results: List<Boolean>, exerciseAt: (Int) -> CheckedPracticeExercise): String =
        missedStages(results).joinToString(" ") { number ->
            val item = exerciseAt(number)
            "Reto $number. ${item.prompt} Corrección. ${item.explanation}"
        }.forPracticeSpeech()

    fun spokenSummary(course: PracticeCourse): String =
        "Acertaste $correct de $total. $percent por ciento. ${traditionalBand.label}. " +
            "${decision.message} ${guidanceFor(course).replace(" · ", ". ")}"

    fun guidanceFor(course: PracticeCourse): String {
        val activity = when (decision.action) {
            KaleNextAction.REINFORCE -> course.reinforcement
            KaleNextAction.PRACTICE -> "Vuelve a intentarlo con otro ejemplo. ${course.openResponse().prompt}"
            KaleNextAction.ADVANCE -> "En el próximo repaso, recuerda esta idea sin mirar tus apuntes. ${course.objective}"
        }
        return "${course.title} · $nextClass $activity"
    }
}

/**
 * Combines a conventional score with KALE's adaptive route. Only reviewed
 * correctness is used: duration, reading speed and optional drafts are absent.
 * This summary never grants coins or grades by itself.
 */
internal object MochiAssessment {
    fun summarize(correct: Int, total: Int, currentMethod: KaleMethod): KaleAssessmentSummary {
        val decision = KalePracticeEvaluator.decide(correct, total, currentMethod)
        val percent = (correct * 100 + total / 2) / total
        val band = when (decision.action) {
            KaleNextAction.ADVANCE -> KaleTraditionalBand.MASTERED
            KaleNextAction.PRACTICE -> KaleTraditionalBand.DEVELOPING
            KaleNextAction.REINFORCE -> KaleTraditionalBand.REINFORCEMENT
        }
        val next = when (decision.recommendedMethod) {
            KaleMethod.ESPACIADA ->
                "En la próxima clase, continúa con el siguiente objetivo y haz un repaso espaciado."
            KaleMethod.RECUPERACION ->
                "Practica la misma habilidad con recuperación activa antes de avanzar."
            KaleMethod.DOMINIO ->
                "Usa el aprendizaje por dominio. Revisa cada paso y comprueba que puedes repetirlo sin ayuda."
            else -> "Practica la misma habilidad con el método ${decision.recommendedMethod.label}."
        }
        return KaleAssessmentSummary(correct, total, percent, band, decision, next)
    }
}
