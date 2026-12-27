package com.example.data.model

data class DiagnosticOption(
    val id: String,
    val text: String,
    val approachTag: String,
    val correctForMiniTask: Boolean = false
)

data class DiagnosticQuestion(
    val stepIndex: Int,
    val totalSteps: Int,
    val categoryLabel: String, // e.g., "Situación cotidiana", "Reto práctico", "Razonamiento", "Memoria"
    val questionText: String,
    val scenarioContext: String,
    val liveInsightBanner: String, // Dynamic message based on actual previous answers
    val options: List<DiagnosticOption>
)

data class DiagnosticAnswerRecord(
    val stepIndex: Int,
    val categoryLabel: String,
    val questionText: String,
    val selectedOptionText: String,
    val approachTag: String,
    val solvedCorrectly: Boolean
)

data class LearningProfileAnalysis(
    val primaryApproach: String,
    val secondaryApproaches: List<String>,
    val approachScores: Map<String, Long>,
    val strengths: List<String>,
    val strategies: List<String>,
    val explanation: String,
    val confidencePercent: Long
)

data class OrganizedTopicDraft(
    val title: String,
    val subject: String,
    val summary: String,
    val recommendedApproach: String,
    val lessonTitles: List<String>
)

enum class ActivityKind(val key: String, val label: String) {
    MULTIPLE_CHOICE("multiple_choice", "Selección múltiple"),
    FILL_BLANK("fill_blank", "Completar oración"),
    TRUE_FALSE("true_false", "Verdadero o falso"),
    ORDER_STEPS("order_steps", "Ordenar elementos"),
    MATCH_PAIRS("match_pairs", "Relacionar conceptos"),
    CASE_SCENARIO("case_scenario", "Situación cotidiana"),
    OPEN_ENDED("open_ended", "Respuesta abierta (IA)");

    companion object {
        fun fromKey(raw: String?): ActivityKind =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: MULTIPLE_CHOICE
    }
}

data class MatchPair(
    val left: String,
    val right: String
)

data class LessonActivity(
    val id: String,
    val kind: ActivityKind,
    val prompt: String,
    val contextCard: String,
    val options: List<String>, // Used for multiple_choice, true_false, case_scenario, or shuffled items in order_steps
    val correctAnswer: String, // Exact option for choice/tf/case, expected word for fill_blank, or "|" joined order
    val matchPairs: List<MatchPair> = emptyList(),
    val hint: String,
    val explanation: String,
    val alternativeExample: String
)

data class GeneratedLesson(
    val topicId: String,
    val topicTitle: String,
    val lessonIndex: Int,
    val lessonTitle: String,
    val evaluationType: EvaluationType,
    val approachUsed: String,
    val strategyUsed: String = "",
    val contentFormatsUsed: List<String> = emptyList(),
    val estimatedMinutes: Int,
    val microIntroTitle: String,
    val microIntroBody: String,
    val colombianExample: String,
    val petEncouragement: String,
    val activities: List<LessonActivity>,
    val learningObjective: String = "",
    val reviewSummary: String = ""
)

data class OpenAnswerGrade(
    val understood: Boolean,
    val scoreOutOfFive: Double,
    val feedback: String,
    val improvementTip: String,
    val alternativeExample: String
)

data class MinigameRound(
    val prompt: String,
    val petActionCue: String,
    val options: List<String>,
    val correctOption: String,
    val feedbackWin: String,
    val feedbackTryAgain: String,
    val passage: String? = null
)

data class AdaptiveMinigame(
    val title: String,
    val topicId: String,
    val topicTitle: String,
    val approachUsed: String,
    val gameModeLabel: String,
    val storyIntro: String,
    val rounds: List<MinigameRound>
)

data class ProfileEvolutionResult(
    val evolved: Boolean,
    val newPrimaryApproach: String,
    val updatedScores: Map<String, Long>,
    val noticeMessage: String,
    val updatedStrategyScores: Map<String, Long> = emptyMap(),
    val updatedSubjectStrategies: Map<String, String> = emptyMap()
)
