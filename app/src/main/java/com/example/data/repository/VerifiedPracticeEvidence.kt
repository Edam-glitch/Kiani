package com.example.data.repository

import com.example.data.model.EvaluationType
import com.example.data.model.LearningTopic
import com.example.data.model.StudentProfile
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.KalePracticeEvaluator
import com.example.domain.pedagogy.PracticeCourse
import java.util.UUID
import kotlin.math.roundToInt

/**
 * One immutable, reward-free record produced by the reviewed native practice.
 * The attempt UUID makes a network retry idempotent without trusting the client for Koins.
 */
internal data class VerifiedPracticeEvidence(
    val course: PracticeCourse,
    val method: KaleMethod,
    val correct: Int,
    val total: Int,
    val attemptId: String
) {
    init {
        require(total in 1..20 && correct in 0..total)
        require(UUID.fromString(attemptId).toString() == attemptId)
    }

    val documentId: String =
        "verified_${course.id}_${attemptId.replace("-", "")}".also {
            require(it.matches(Regex("[A-Za-z0-9_-]{1,128}")))
        }

    val grade: Double = ((correct.toDouble() / total) * 50.0).roundToInt() / 10.0
    val decision get() = KalePracticeEvaluator.decide(correct, total, method)

    fun fields(uid: String, profile: StudentProfile, topic: LearningTopic?): Map<String, Any> {
        require(uid.isNotBlank() && profile.userId == uid)
        // Keep reviewed-practice evidence separate from ordinary topic evaluations so
        // KALE can identify it without trusting titles or mutating topic progress.
        val topicId = "verified_${course.id}"
        val title = (topic?.title ?: course.title).take(115).ifBlank { course.title }
        val subject = (topic?.subject ?: course.subject).take(58).ifBlank { course.subject }
        return mapOf(
            "userId" to uid,
            "topicId" to topicId,
            "topicTitle" to title,
            "subject" to subject,
            "evaluationType" to EvaluationType.QUIZ_LECCION.key,
            "approachUsed" to method.strategy.key,
            "strategyUsed" to method.strategy.key,
            "grade" to grade,
            "passed" to (grade >= profile.passingGrade),
            "correctCount" to correct.toLong(),
            "totalCount" to total.toLong(),
            "hintsUsed" to 0L,
            "miniTestReevaluation" to false,
            "aiFeedback" to decision.message,
            "weakConcepts" to if (correct == total) emptyList<String>() else listOf(course.id)
        )
    }
}
