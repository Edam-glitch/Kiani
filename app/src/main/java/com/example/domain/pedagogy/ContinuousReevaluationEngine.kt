package com.example.domain.pedagogy

import com.example.data.model.EvaluationRecord
import com.example.data.model.EvaluationType
import com.example.data.model.LearningTopic
import com.example.data.model.StudentProfile

/**
 * Structured result of continuous re-evaluation for a given topic/subject.
 * Explicitly evaluates comprehension, accuracy, recurring errors, long-term retention,
 * hint reliance, difficulty, and strategy ROI — NEVER penalizing slow response speed.
 */
data class StagnationReport(
    val topicId: String,
    val subject: String,
    val isStagnant: Boolean,
    val shouldLaunchAdaptiveMiniTest: Boolean,
    val accuracyRate: Double,
    val retentionAverage: Double?,
    val recurringWeakConcepts: List<String>,
    val averageHintsUsed: Double,
    val underperformingStrategies: List<PedagogicalStrategy>,
    val recommendedPivotStrategies: List<PedagogicalStrategy>,
    val summaryMessage: String
)

/**
 * Continuous Re-evaluation Engine.
 * Monitors real academic trajectories across lessons, exams, and spaced reviews.
 * When genuine stagnation is detected, schedules an adaptive diagnostic mini-test
 * and rotates to untried pedagogical strategies for that specific subject.
 */
class ContinuousReevaluationEngine {

    /**
     * Analyzes recent evaluations for a topic & subject.
     * Note: Response duration / slowness is intentionally NEVER used to infer lack of understanding.
     */
    fun analyzeTopicTrajectory(
        profile: StudentProfile,
        topic: LearningTopic,
        allEvaluations: List<EvaluationRecord>,
        topicsById: Map<String, LearningTopic>
    ): StagnationReport {
        val normalizedSubject = SubjectCurriculumCatalog.normalizeSubject(topic.subject)
        val topicEvals = allEvaluations.filter { it.topicId == topic.id }
        val recentTopic = topicEvals.take(4)

        val accuracyRate = if (recentTopic.isEmpty()) {
            1.0
        } else {
            val totalQ = recentTopic.sumOf { it.totalCount.coerceAtLeast(1L) }.toDouble()
            val totalCorrect = recentTopic.sumOf { it.correctCount.coerceAtLeast(0L) }.toDouble()
            (totalCorrect / totalQ).coerceIn(0.0, 1.0)
        }

        val retentionEvals = topicEvals.filter {
            val type = EvaluationType.fromKey(it.evaluationType)
            type == EvaluationType.REPASO_ESPACIADO || type == EvaluationType.EXAMEN_SORPRESA
        }
        val retentionAverage = if (retentionEvals.isNotEmpty()) {
            retentionEvals.map { it.grade }.average()
        } else null

        // Recurring weak concepts (appearing 2+ times across recent evaluations)
        val conceptFrequency = recentTopic
            .flatMap { it.weakConcepts }
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
        val recurringWeakConcepts = conceptFrequency
            .filterValues { it >= 2 }
            .keys
            .toList()

        val avgHints = if (recentTopic.isEmpty()) 0.0 else recentTopic.map { it.hintsUsed.toDouble() }.average()

        // Detect underperforming strategies used recently on this topic or subject
        val subjectEvals = allEvaluations.filter { eval ->
            val evalSubject = eval.subject.ifBlank { topicsById[eval.topicId]?.subject.orEmpty() }
            SubjectCurriculumCatalog.normalizeSubject(evalSubject) == normalizedSubject
        }

        val strategyGrades = subjectEvals.groupBy { eval ->
            PedagogicalStrategy.fromKey(eval.strategyUsed.ifBlank { eval.approachUsed })
        }.mapValues { (_, list) -> list.map { it.grade }.average() }

        val underperforming = strategyGrades
            .filterValues { avg -> avg < profile.passingGrade + 0.3 }
            .keys
            .toList()

        // Stagnation signals (requires REAL multi-attempt evidence, never triggered by a single slow answer)
        val consecutiveLowGrades = recentTopic.size >= 2 &&
            recentTopic.take(2).all { it.grade < profile.passingGrade + 0.2 }
        val flatNoImprovement = recentTopic.size >= 3 &&
            recentTopic[0].grade <= recentTopic[1].grade + 0.1 &&
            recentTopic[0].grade < 3.6
        val retentionDrop = retentionAverage != null && retentionAverage < profile.passingGrade && topic.completedLessons >= 2L
        val persistentErrors = recurringWeakConcepts.isNotEmpty() && accuracyRate < 0.72
        val heavyHintDependence = recentTopic.size >= 2 && avgHints >= 2.5 && accuracyRate < 0.75

        val signalCount = listOf(
            consecutiveLowGrades,
            flatNoImprovement,
            retentionDrop,
            persistentErrors,
            heavyHintDependence
        ).count { it }

        val isStagnant = recentTopic.size >= 2 && (signalCount >= 1 && (consecutiveLowGrades || signalCount >= 2))

        // Avoid repeating a mini-test back-to-back on the exact latest evaluation
        val lastWasMiniTest = recentTopic.firstOrNull()?.miniTestReevaluation == true
        val shouldLaunchMiniTest = isStagnant && !lastWasMiniTest

        // Recommend untried or high-contrast strategies suitable for this subject
        val triedSet = strategyGrades.keys
        val subjectPreferred = SubjectCurriculumCatalog.profileFor(topic.subject).defaultStrategies
        val pivotCandidates = buildList {
            // Prefer untried subject-aligned strategies first
            addAll(subjectPreferred.filter { it !in underperforming && it !in triedSet })
            // Add high-impact remedial strategies (Vygotsky ZPD, Ausubel analogies, Kolb cases, Socratic, Cognitive Load)
            addAll(
                listOf(
                    PedagogicalStrategy.AUSUBEL_SIGNIFICATIVO,
                    PedagogicalStrategy.VYGOTSKY_SOCIOCULTURAL,
                    PedagogicalStrategy.KOLB_EXPERIENCIAL,
                    PedagogicalStrategy.METODO_SOCRATICO,
                    PedagogicalStrategy.APRENDIZAJE_PROBLEMAS,
                    PedagogicalStrategy.CARGA_COGNITIVA,
                    PedagogicalStrategy.METACOGNICION
                ).filter { it !in underperforming }
            )
            // Finally any other strategy not marked underperforming
            addAll(PedagogicalStrategy.entries.filter { it !in underperforming })
        }.distinct().take(3)

        val summary = when {
            shouldLaunchMiniTest -> "Detectamos una oportunidad de cambiar de enfoque en ${topic.title}. Probaremos un minitest adaptativo con ${pivotCandidates.firstOrNull()?.displayName ?: "una nueva estrategia"}."
            isStagnant -> "Ajustando estrategia pedagógica en ${topic.title} hacia ${pivotCandidates.firstOrNull()?.displayName ?: "andamiaje guiado"} para reforzar comprensión."
            else -> "Progreso saludable en ${topic.title} (precisión ${(accuracyRate * 100).toInt()}%)."
        }

        return StagnationReport(
            topicId = topic.id,
            subject = normalizedSubject,
            isStagnant = isStagnant,
            shouldLaunchAdaptiveMiniTest = shouldLaunchMiniTest,
            accuracyRate = accuracyRate,
            retentionAverage = retentionAverage,
            recurringWeakConcepts = recurringWeakConcepts,
            averageHintsUsed = avgHints,
            underperformingStrategies = underperforming,
            recommendedPivotStrategies = pivotCandidates,
            summaryMessage = summary
        )
    }

    /**
     * Scans all active topics to identify if any topic currently requires an adaptive
     * re-evaluation mini-test.
     */
    fun findTopStagnationCandidate(
        profile: StudentProfile,
        topics: List<LearningTopic>,
        evaluations: List<EvaluationRecord>
    ): StagnationReport? {
        if (topics.isEmpty() || evaluations.size < 2) return null
        val byId = topics.associateBy { it.id }
        return topics
            .map { analyzeTopicTrajectory(profile, it, evaluations, byId) }
            .firstOrNull { it.shouldLaunchAdaptiveMiniTest }
    }
}
