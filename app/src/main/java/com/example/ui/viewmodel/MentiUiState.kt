package com.example.ui.viewmodel

import com.example.data.model.AdaptiveMinigame
import com.example.data.model.CoinTransaction
import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.DiagnosticQuestion
import com.example.data.model.EvaluationRecord
import com.example.data.model.GeneratedLesson
import com.example.data.model.InventoryItem
import com.example.data.model.LearningProfileAnalysis
import com.example.data.model.LearningTopic
import com.example.data.model.OpenAnswerGrade
import com.example.data.model.StudentProfile
import com.example.data.model.VirtualPet
import com.example.data.repository.AssessmentOutcome

sealed interface SyncState<out T> {
    data object Loading : SyncState<Nothing>
    data class Ready<T>(val data: T) : SyncState<T>
    data class Error(val failure: ProfileSyncFailure) : SyncState<Nothing>
}

data class DiagnosticUiState(
    val active: Boolean = false,
    val loading: Boolean = false,
    val analyzing: Boolean = false,
    val currentQuestion: DiagnosticQuestion? = null,
    val answers: List<DiagnosticAnswerRecord> = emptyList(),
    val latestInsight: String = "¡Wow! Vamos a descubrir cómo aprende tu cerebro.",
    val completedAnalysis: LearningProfileAnalysis? = null,
    val savedAnalysisAwaitingRefresh: LearningProfileAnalysis? = null,
    val adaptiveConfidencePercent: Int = 0,
    val pendingOption: com.example.data.model.DiagnosticOption? = null,
    val error: String? = null
)

data class LessonSessionUiState(
    val loading: Boolean = false,
    val lesson: GeneratedLesson? = null,
    val showingIntro: Boolean = true,
    val currentActivityIndex: Int = 0,
    val correctCount: Int = 0,
    val earnedScorePoints: Double = 0.0,
    val hintsUsedCount: Int = 0,
    val weakConcepts: List<String> = emptyList(),
    val evaluatingOpenAnswer: Boolean = false,
    val latestOpenGrade: OpenAnswerGrade? = null,
    val evaluationError: String? = null,
    val showHint: Boolean = false,
    val showExtraHint: Boolean = false,
    val extraHintPending: Boolean = false,
    val showAlternativeExample: Boolean = false,
    val outcome: AssessmentOutcome? = null,
    val error: String? = null,
    val attemptId: String? = null,
    val savedOutcome: AssessmentOutcome? = null,
    val missedIndices: List<Int> = emptyList(),
    val initialReviewIndices: List<Int> = emptyList()
)

data class MinigameUiState(
    val loading: Boolean = false,
    val game: AdaptiveMinigame? = null,
    val currentRoundIndex: Int = 0,
    val correctRounds: Int = 0,
    val outcome: AssessmentOutcome? = null,
    val error: String? = null,
    val savedOutcome: AssessmentOutcome? = null,
    val sessionId: String? = game?.let { java.util.UUID.randomUUID().toString() },
    val missedIndices: List<Int> = emptyList(),
    val roundReviewHints: List<String?> = emptyList()
)

data class DashboardData(
    val profile: StudentProfile? = null,
    val pet: VirtualPet? = null,
    val topics: List<LearningTopic> = emptyList(),
    val evaluations: List<EvaluationRecord> = emptyList(),
    val transactions: List<CoinTransaction> = emptyList(),
    val inventory: List<InventoryItem> = emptyList(),
    val partialSyncWarnings: List<String> = emptyList(),
    val hiddenTopics: Map<String, String> = emptyMap(),
    val stagnationTopicId: String? = null,
    // Local display only. Neither field changes the classic testCompleted marker.
    val hasEducationalProfile: Boolean = false,
    val hasPausedDiagnostic: Boolean = false
)
