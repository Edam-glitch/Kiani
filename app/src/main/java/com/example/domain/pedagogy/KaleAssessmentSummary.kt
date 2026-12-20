package com.example.domain.pedagogy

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
)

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
        val next = when (decision.action) {
            KaleNextAction.ADVANCE ->
                "Próxima clase: continúa con el siguiente objetivo y conserva un repaso espaciado."
            KaleNextAction.PRACTICE ->
                "Próxima clase: practica la misma habilidad con recuperación activa antes de avanzar."
            KaleNextAction.REINFORCE ->
                "Próxima clase: vuelve al fundamento paso a paso con aprendizaje por dominio."
        }
        return KaleAssessmentSummary(correct, total, percent, band, decision, next)
    }
}
