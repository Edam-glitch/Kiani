package com.example.domain.pedagogy.profile

import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.DiagnosticQuestion
import com.example.data.model.LearningProfileAnalysis
import com.example.data.repository.LocalDiagnosticQuestions
import com.example.domain.pedagogy.DynamicDiagnosticController
import com.example.domain.pedagogy.LocalLearningRecommendation

/** Finish a pre-v1 local session with its original rules. Never regrade or coerce into v1. */
object LegacyDiagnostic {
    sealed interface State {
        data class Continue(val question: DiagnosticQuestion) : State
        data class Finished(val original: LearningProfileAnalysis) : State
    }

    fun resume(grade: String, answers: List<DiagnosticAnswerRecord>, excluded: List<String> = emptyList()): State {
        require(LocalDiagnosticQuestions.validCheckpoint(answers))
        val decision = DynamicDiagnosticController().evaluateNextStep(answers)
        if (decision.shouldFinalize) return State.Finished(LocalLearningRecommendation.analyze(answers))
        val next = LocalDiagnosticQuestions.select(0, grade, decision, answers, excluded)
            ?: LocalDiagnosticQuestions.select(0, grade, decision, answers, emptyList())
        return State.Continue(requireNotNull(next))
    }
}
