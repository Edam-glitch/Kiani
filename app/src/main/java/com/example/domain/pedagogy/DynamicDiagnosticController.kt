package com.example.domain.pedagogy

import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.LearningApproach
import kotlin.math.abs
import kotlin.math.min

/**
 * Decision emitted by the Dynamic Diagnostic Controller after every single answer.
 * Replaces any fixed 6-question cap with adaptive information-gain bounds (4..12 questions).
 */
data class DiagnosticStepDecision(
    val shouldFinalize: Boolean,
    val nextStepIndex: Int,
    val adaptiveEstimatedTotal: Int,
    val confidencePercent: Int,
    val nextCognitiveDimension: String,
    val targetStrategiesToProbe: List<PedagogicalStrategy>,
    val reason: String
)

/**
 * Controls the adaptive length, cognitive diversity, and stopping criteria of Kiani's
 * dynamic diagnostic assessment.
 *
 * - Eliminates the rigid 6-question limit.
 * - Minimum 4 questions to guarantee real multi-dimensional evidence (not self-perception alone).
 * - Adapts up to 12 questions maximum (Cognitive Load Theory ceiling to avoid fatigue).
 * - Stops early once real evidence converges across distinct cognitive dimensions.
 */
class DynamicDiagnosticController(
    val minQuestions: Int = 4,
    val softTargetQuestions: Int = 7,
    val maxQuestions: Int = 12
) {
    private val cognitiveDimensions = listOf(
        "Situación cotidiana aplicada (comprensión contextual + experiencia)",
        "Mini reto de razonamiento lógico y resolución de problemas",
        "Reto de memoria activa y asociación significativa (Ausubel)",
        "Análisis crítico / método socrático frente a un caso real",
        "Transferencia y descubrimiento de patrones (cognitivismo)",
        "Micro-desafío de aplicación práctica interdisciplinar",
        "Reflexión metacognitiva: cómo verificas si entendiste de verdad",
        "Simulación de decisión en contexto académico real",
        "Mini reto verbal o lingüístico aplicado",
        "Síntesis de conceptos y detección de errores frecuentes",
        "Estrategia frente a un tema difícil (andamiaje ZDP)",
        "Integración final para confirmar tu combinación de estrategias"
    )

    /**
     * Evaluates all prior answers and decides whether enough evidence exists to finalize
     * or which cognitive dimension & strategies the next question must probe.
     */
    fun evaluateNextStep(answers: List<DiagnosticAnswerRecord>): DiagnosticStepDecision {
        val count = answers.size
        val confidence = computeEvidenceConfidence(answers)
        val distinctApproachesObserved = answers.flatMap { DiagnosticSelections.tags(it.approachTag) }.distinct().size
        val practicalAnswers = answers.filterNot { it.categoryLabel == "Preferencia cotidiana" }
        val practicalAccuracy = if (practicalAnswers.isEmpty()) 0.0 else practicalAnswers.count { it.solvedCorrectly }.toDouble() / practicalAnswers.size

        // Determine top vs runner-up margin to measure convergence
        val weightedTallies = mutableMapOf<String, Double>()
        answers.forEach { ans ->
            val weight = when {
                ans.categoryLabel == "Preferencia cotidiana" -> 0.5
                ans.solvedCorrectly -> 1.35
                else -> 0.75
            }
            val tags = DiagnosticSelections.tags(ans.approachTag)
            tags.forEach { tag -> weightedTallies[tag] = (weightedTallies[tag] ?: 0.0) + weight / tags.size }
        }
        val sortedCounts = weightedTallies.values.sortedDescending()
        val topMargin = if (sortedCounts.size >= 2) sortedCounts[0] - sortedCounts[1] else (sortedCounts.firstOrNull() ?: 0.0)

        // The bundled quiz has preference probes at steps 0, 6 and 10.
        // Do not finish a local session before those probes and practical coverage.
        val localCategoriesOnly = answers.isNotEmpty() && answers.all {
            it.categoryLabel == "Preferencia cotidiana" || it.categoryLabel == "Reto práctico"
        }
        val preferenceCount = answers.count { it.categoryLabel == "Preferencia cotidiana" }
        val shouldStop = when {
            count < minQuestions -> false
            count >= maxQuestions -> true
            localCategoriesOnly -> preferenceCount >= 3 && practicalAnswers.size >= 4
            count >= 5 && confidence >= 82 && topMargin >= 1.25 && distinctApproachesObserved >= 2 -> true
            count >= 8 && confidence >= 76 && topMargin >= 0.85 -> true
            count >= 10 && confidence >= 72 -> true
            else -> false
        }

        // Dynamic estimated total shown cleanly in the existing UI progress bar without hardcoding 6
        val estimatedTotal = when {
            shouldStop -> count
            localCategoriesOnly -> 11.coerceAtMost(maxQuestions)
            count < minQuestions -> softTargetQuestions
            confidence >= 76 -> (count + 1).coerceAtMost(maxQuestions)
            confidence >= 66 -> (count + 2).coerceAtMost(maxQuestions)
            else -> (count + 3).coerceAtMost(maxQuestions)
        }.coerceAtLeast(count + if (shouldStop) 0 else 1)

        // Pick under-probed strategies to ensure balanced exploration (never confirmation bias)
        val observedApproaches = answers.flatMap { DiagnosticSelections.tags(it.approachTag) }.map { LearningApproach.fromKey(it) }.toSet()
        val underProbedStrategies = PedagogicalStrategy.entries
            .filter { it.mappedApproach !in observedApproaches }
            .ifEmpty { PedagogicalStrategy.entries }
            .take(4)

        val nextDimension = cognitiveDimensions[count % cognitiveDimensions.size]

        val reason = when {
            count >= maxQuestions -> "Se alcanzó el límite adaptativo máximo ($maxQuestions) para proteger la carga cognitiva."
            shouldStop -> "Evidencia suficiente y convergente (confianza $confidence%, precisión práctica ${(practicalAccuracy * 100).toInt()}%)."
            count < minQuestions -> "Recolectando evidencia base multidimensional (${count}/$minQuestions mínimo)."
            else -> "Aún refinando hipótesis pedagógicas (confianza $confidence%); explorando $nextDimension."
        }

        return DiagnosticStepDecision(
            shouldFinalize = shouldStop,
            nextStepIndex = count,
            adaptiveEstimatedTotal = estimatedTotal,
            confidencePercent = confidence,
            nextCognitiveDimension = nextDimension,
            targetStrategiesToProbe = underProbedStrategies,
            reason = reason
        )
    }

    /**
     * Computes a heuristic evidence-coverage score (35..95%) based on answer volume,
     * consistency of top approaches, and practical task performance — NOT self-perception alone.
     */
    fun computeEvidenceConfidence(answers: List<DiagnosticAnswerRecord>): Int {
        if (answers.isEmpty()) return 0
        val count = answers.size
        val coverageFactor = min(1.0, count.toDouble() / softTargetQuestions.toDouble()) * 42.0

        val tallies = mutableMapOf<String, Double>()
        answers.forEach { answer ->
            val tags = DiagnosticSelections.tags(answer.approachTag)
            tags.forEach { tag -> tallies[tag] = (tallies[tag] ?: 0.0) + 1.0 / tags.size }
        }
        val concentration = (tallies.values.maxOrNull() ?: 0.0) / count.toDouble()
        // Healthy convergence is neither 100% noisy nor a single blind guess
        val convergenceFactor = (1.0 - abs(concentration - 0.55)).coerceIn(0.2, 1.0) * 32.0

        val practicalAnswers = answers.filterNot { it.categoryLabel == "Preferencia cotidiana" }
        val solvedRatio = if (practicalAnswers.isEmpty()) 0.0 else practicalAnswers.count { it.solvedCorrectly }.toDouble() / practicalAnswers.size
        val taskEvidenceFactor = if (practicalAnswers.isEmpty()) 0.0 else (0.35 + solvedRatio * 0.65) * 20.0

        return (coverageFactor + convergenceFactor + taskEvidenceFactor).toInt().coerceIn(35, 95)
    }

    /**
     * Deduplicates answers strictly by stepIndex, preserving first valid submission
     * (reinforcing ChatGPT's anti-duplicate answer protection at domain level).
     */
    fun appendAnswerSafely(
        existing: List<DiagnosticAnswerRecord>,
        candidate: DiagnosticAnswerRecord
    ): List<DiagnosticAnswerRecord>? {
        if (existing.any { it.stepIndex == candidate.stepIndex }) return null
        if (existing.size >= maxQuestions) return null
        return existing + candidate
    }
}
