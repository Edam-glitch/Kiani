package com.example.domain.pedagogy

import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.DiagnosticQuestion
import com.example.data.model.LearningProfileAnalysis
import com.example.data.preferences.GuestStudentProfile
import com.example.data.repository.LocalDiagnosticQuestions

/** Shared bundled bank and controller; no account or remote transport. */
internal object GuestDiagnostic {
    private val controller = DynamicDiagnosticController()

    fun next(student: GuestStudentProfile, answers: List<DiagnosticAnswerRecord>): DiagnosticQuestion? {
        val decision = controller.evaluateNextStep(answers)
        return LocalDiagnosticQuestions.select(
            student.age?.toLong() ?: 10L, student.educationLevel.orEmpty(),
            decision, answers, emptyList()
        )
    }

    fun valid(student: GuestStudentProfile, answers: List<DiagnosticAnswerRecord>): Boolean {
        if (answers.size > controller.maxQuestions) return false
        return answers.withIndex().all { (index, record) ->
            val question = next(student, answers.take(index))
            question != null && record.stepIndex == index &&
                question.questionText == record.questionText &&
                LocalDiagnosticQuestions.containsAnswer(record)
        }
    }

    fun submit(student: GuestStudentProfile, answers: List<DiagnosticAnswerRecord>,
               expectedStep: Int, optionId: String): List<DiagnosticAnswerRecord> {
        val q = next(student, answers) ?: return answers
        if (q.stepIndex != expectedStep) return answers
        val option = q.options.firstOrNull { it.id == optionId } ?: return answers
        val record = DiagnosticAnswerRecord(
            stepIndex = q.stepIndex, categoryLabel = q.categoryLabel, questionText = q.questionText,
            selectedOptionText = option.text, approachTag = option.approachTag,
            solvedCorrectly = option.correctForMiniTask
        )
        return controller.appendAnswerSafely(answers, record) ?: answers
    }

    fun recommendation(answers: List<DiagnosticAnswerRecord>): LearningProfileAnalysis? =
        if (answers.isNotEmpty() && controller.evaluateNextStep(answers).shouldFinalize)
            LocalLearningRecommendation.analyze(answers)
        else null
}
