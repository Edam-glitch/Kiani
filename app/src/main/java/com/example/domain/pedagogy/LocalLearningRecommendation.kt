package com.example.domain.pedagogy

import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.LearningTopic
import com.example.data.model.MasteryStatus
import com.example.data.model.LearningApproach
import com.example.data.model.LearningProfileAnalysis

/**
 * Deterministic starting recommendation, not a validated learning-style test.
 * Preferences guide engagement. Solving a task is evidence of that task's
 * comprehension, not proof that a particular teaching method works best.
 */
internal object LocalLearningRecommendation {
    private const val PREFERENCE = "Preferencia cotidiana"
    private const val TASK = "Reto práctico"

    // Use the latest mastery decision, not a historical failure or a changed passing grade.
    fun reviewTopic(topics: List<LearningTopic>): LearningTopic? = topics.asSequence()
        .filter { it.attemptsCount > 0 && it.masteryStatus == MasteryStatus.NECESITA_REPASO.key }
        .minWithOrNull(compareBy<LearningTopic> { it.averageGrade }
            .thenBy { it.nextReviewEpochMs }.thenBy { it.id })

    fun analyze(answers: List<DiagnosticAnswerRecord>): LearningProfileAnalysis {
        val valid = answers.distinctBy { it.stepIndex }
            .filter { a -> LearningApproach.entries.any { it.key == a.approachTag } }
        val preferences = valid.filter { it.categoryLabel == PREFERENCE }
        val tasks = valid.filter { it.categoryLabel == TASK }
        val chosen = preferences.groupingBy { it.approachTag }.eachCount()
        val successful = tasks.filter { it.solvedCorrectly }.groupingBy { it.approachTag }.eachCount()
        // A successful task can suggest a complementary activity to try,
        // but never outweigh a declared preference or penalize an error.
        val priorities = LearningApproach.entries.mapNotNull { approach ->
            val votes = chosen[approach.key] ?: 0
            val solved = successful[approach.key] ?: 0
            if (votes == 0 && solved == 0) null
            else approach to (votes * 20 + solved.coerceAtMost(2) * 2)
        }.sortedWith(compareByDescending<Pair<LearningApproach, Int>> { it.second }.thenBy { it.first.key })
        val ranked = priorities.map { it.first }.ifEmpty { listOf(LearningApproach.OBSERVACIONAL) }
        val primary = ranked.first()
        val alternatives = ranked.drop(1).take(2)
        val strategies = (listOf(primary) + alternatives).map(::activity)
        val strengths = buildList {
            if (preferences.isNotEmpty()) add("Expresaste tus preferencias en ${preferences.size} situaciones.")
            if (tasks.isNotEmpty()) add("Resolviste ${tasks.count { it.solvedCorrectly }} de ${tasks.size} retos prácticos.")
            add("Tus próximos ejercicios ayudarán a comprobar qué recursos te funcionan.")
        }
        // Scores are internal recommendation priorities, not ability or probability.
        val scores = priorities.associate { (approach, priority) ->
            approach.key to (40L + priority).coerceAtMost(95L)
        }.ifEmpty { mapOf(primary.key to 40L) }
        val coverage = (50L + preferences.size * 3L + tasks.size * 2L).coerceAtMost(75L)
        return LearningProfileAnalysis(
            primaryApproach = primary.key,
            secondaryApproaches = alternatives.map { it.key },
            approachScores = scores,
            strengths = strengths,
            strategies = strategies,
            explanation = "Esta es una propuesta inicial para combinar actividades según tus elecciones y los retos que realizaste. No define tu inteligencia ni un estilo fijo. Vamos a probar recursos distintos y ajustar la enseñanza según tu comprensión, retención y desempeño en cada materia.",
            confidencePercent = coverage
        )
    }

    private fun activity(approach: LearningApproach): String = when (approach) {
        LearningApproach.EXPERIENCIAL -> "Aprende con situaciones reales, casos y simulaciones."
        LearningApproach.SIGNIFICATIVO -> "Relaciona conceptos nuevos con ejemplos que ya conoces."
        LearningApproach.DESCUBRIMIENTO -> "Explora pistas, patrones y preguntas guiadas."
        LearningApproach.PROBLEMAS -> "Resuelve retos breves con retroalimentación y ejemplos."
        LearningApproach.OBSERVACIONAL -> "Observa un ejemplo resuelto y después inténtalo sin ayuda."
        LearningApproach.REFLEXIVO -> "Explica con tus palabras y revisa por qué funciona."
        LearningApproach.ACTIVO -> "Practica de inmediato y aplica lo aprendido."
        LearningApproach.MULTISENSORIAL -> "Combina texto, diagramas, narraciones o recursos visuales según el tema."
    }
}
