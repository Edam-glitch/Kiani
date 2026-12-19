package com.example.data.repository

import com.example.data.model.ActivityKind
import com.example.data.model.AdaptiveMinigame
import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.DiagnosticOption
import com.example.data.model.DiagnosticQuestion
import com.example.data.model.EvaluationRecord
import com.example.data.model.EvaluationType
import com.example.data.model.GeneratedLesson
import com.example.data.model.LearningApproach
import com.example.data.model.LearningProfileAnalysis
import com.example.data.model.LearningTopic
import com.example.data.model.LessonActivity
import com.example.data.model.MatchPair
import com.example.data.model.MinigameRound
import com.example.data.model.OpenAnswerGrade
import com.example.data.model.OrganizedTopicDraft
import com.example.data.model.ProfileEvolutionResult
import com.example.data.model.StudentProfile
import com.example.data.model.TutorMessage
import com.example.data.model.VirtualPet
import com.example.domain.pedagogy.AdaptiveInstructionalPlan
import com.example.domain.pedagogy.DiagnosticStepDecision
import kotlinx.coroutines.flow.Flow

/** Provider-independent pedagogical contract. Implementations must independently satisfy audience, privacy and safety requirements. */
interface LearningAiProvider {
    /** Discard unstarted lesson preview once an assessment begins. */
    fun clearPreparedLesson() {}
    suspend fun generateNextDiagnosticQuestion(
        nickname: String,
        age: Long,
        grade: String,
        stepDecision: DiagnosticStepDecision,
        previousAnswers: List<DiagnosticAnswerRecord>,
        excludedQuestions: List<String> = emptyList()
    ): DiagnosticQuestion

    suspend fun analyzeLearningProfile(
        nickname: String,
        age: Long,
        grade: String,
        answers: List<DiagnosticAnswerRecord>
    ): LearningProfileAnalysis

    suspend fun organizeTopicsIntoPaths(
        rawTopicsInput: String,
        profile: StudentProfile
    ): List<OrganizedTopicDraft>

    suspend fun generateAdaptiveLesson(
        profile: StudentProfile,
        pet: VirtualPet?,
        topic: LearningTopic,
        lessonIndex: Int,
        evaluationType: EvaluationType,
        recentWeakConcepts: List<String>,
        instructionalPlan: AdaptiveInstructionalPlan? = null
    ): GeneratedLesson

    suspend fun evaluateOpenAnswer(
        topicTitle: String,
        questionPrompt: String,
        expectedCriteria: String,
        studentAnswer: String,
        profile: StudentProfile
    ): OpenAnswerGrade

    suspend fun generateAdaptiveMinigame(
        profile: StudentProfile,
        pet: VirtualPet?,
        topic: LearningTopic
    ): AdaptiveMinigame

    suspend fun evaluateAdaptiveProfileEvolution(
        profile: StudentProfile,
        recentEvaluations: List<EvaluationRecord>
    ): ProfileEvolutionResult?

    suspend fun generatePetDialogue(
        profile: StudentProfile,
        pet: VirtualPet,
        topics: List<LearningTopic>,
        contextHint: String
    ): String

    fun streamTutorResponse(
        profile: StudentProfile,
        topics: List<LearningTopic>,
        evaluations: List<EvaluationRecord>,
        history: List<TutorMessage>,
        userQuestion: String,
        topicContext: String
    ): Flow<String>
}
