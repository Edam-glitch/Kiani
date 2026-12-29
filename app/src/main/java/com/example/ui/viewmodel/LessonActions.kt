package com.example.ui.viewmodel

import kotlinx.coroutines.flow.MutableStateFlow
import com.example.data.model.EvaluationType
import com.example.data.model.GeneratedLesson
import com.example.data.model.LearningTopic
import java.util.UUID
import com.example.data.model.ActivityKind
import com.example.data.model.LessonActivity
import com.example.ui.components.OfflineLearningLibrary

private fun LessonSessionUiState.active(): Boolean =
    attemptId != null && !extraHintPending && !loading && !showingIntro && outcome == null && error == null &&
        lesson != null && currentActivityIndex in lesson.activities.indices

internal suspend fun LessonSessionUiState.requestExtraHint(
    flow: MutableStateFlow<LessonSessionUiState>,
    spend: suspend () -> Boolean
) {
    if (!active() || !showHint || showExtraHint) return
    val pending = copy(extraHintPending = true)
    if (!flow.compareAndSet(this, pending)) return
    var paid = false
    try {
        paid = spend()
    } finally {
        flow.compareAndSet(pending, copy(showExtraHint = paid))
    }
}

internal fun LessonSessionUiState.revealHint(flow: MutableStateFlow<LessonSessionUiState>): Boolean =
    active() && !showHint && flow.compareAndSet(this, copy(showHint = true, hintsUsedCount = hintsUsedCount + 1))

internal fun LessonSessionUiState.toggleExample(flow: MutableStateFlow<LessonSessionUiState>) {
    if (active()) flow.compareAndSet(this, copy(showAlternativeExample = !showAlternativeExample))
}

internal fun LessonSessionUiState.submitActivity(
    flow: MutableStateFlow<LessonSessionUiState>, correct: Boolean, score: Double, weak: String?
): LessonSessionUiState? {
    if (!active() || !score.isFinite()) return null
    val last = currentActivityIndex == requireNotNull(lesson).activities.lastIndex
    val next = copy(
        loading = last,
        missedIndices = if (correct) missedIndices else missedIndices +
            requireNotNull(lesson).activities[currentActivityIndex].id.removePrefix("local_")
                .toIntOrNull().let { it ?: currentActivityIndex },
        currentActivityIndex = if (last) currentActivityIndex else currentActivityIndex + 1,
        correctCount = correctCount + if (correct) 1 else 0,
        earnedScorePoints = earnedScorePoints + score.coerceIn(0.0, 1.0),
        weakConcepts = if (!correct && weak != null) weakConcepts + weak else weakConcepts,
        showHint = false,
        showExtraHint = false,
        showAlternativeExample = false
    )
    return if (flow.compareAndSet(this, next)) next else null
}

internal fun OfflineLearningLibrary.Lesson.privateActivities(guided: Boolean = false) = questions.mapIndexed { index, question ->
    LessonActivity(
        id = "local_$index", kind = ActivityKind.MULTIPLE_CHOICE, prompt = question.prompt,
        contextCard = if (guided) listOfNotNull(
            question.passage,
            if (question.passage.isNullOrBlank()) "¿Qué datos necesitas y qué paso darías primero?"
            else "Busca en el texto una frase que justifique tu elección."
        ).joinToString("\n\n") else question.passage.orEmpty(),
        options = question.choices,
        correctAnswer = question.choices[question.correctIndex],
        hint = question.reviewHint?.takeIf { it.isNotBlank() } ?: intro,
        explanation = question.explanation, alternativeExample = example
    )
}

internal fun LessonSessionUiState.retrySave(
    flow: MutableStateFlow<LessonSessionUiState>
): LessonSessionUiState? {
    if (error == null || !copy(error = null).active() ||
        currentActivityIndex != lesson?.activities?.lastIndex) return null
    val pending = copy(loading = true, error = null)
    return pending.takeIf { flow.compareAndSet(this, pending) }
}

internal suspend fun LessonSessionUiState.finishPrivateSave(
    record: suspend () -> com.example.data.repository.AssessmentOutcome,
    refresh: suspend () -> Unit
): LessonSessionUiState {
    return savePractice(savedOutcome, record, refresh) { result, failure ->
        copy(loading = false, outcome = result.takeIf { failure == null },
            savedOutcome = result.takeIf { failure != null }, error = failure)
    }
}

internal suspend fun <T> savePractice(
    savedOutcome: com.example.data.repository.AssessmentOutcome?,
    record: suspend () -> com.example.data.repository.AssessmentOutcome,
    refresh: suspend () -> Unit,
    complete: (com.example.data.repository.AssessmentOutcome?, String?) -> T
): T {
    var confirmed = savedOutcome
    return try {
        confirmed = confirmed ?: record()
        refresh()
        complete(confirmed, null)
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (_: Exception) {
        complete(confirmed, if (confirmed == null)
            "No pudimos confirmar el guardado. Reintenta antes de salir para conservar tu resultado."
        else "Tu práctica está guardada. Reintenta para actualizar tu progreso.")
    }
}

internal fun OfflineLearningLibrary.Lesson.privateSession(
    topic: LearningTopic, type: EvaluationType
): LessonSessionUiState {
    require(card.id == topic.id)
    val guided = type == EvaluationType.MINITEST_ADAPTATIVO
    val missed = if (guided) retryOrder(topic.localReviewIndices.toIntArray()) else intArrayOf()
    val guidance = missed.asList().mapNotNull { questions[it].reviewHint }.distinct().joinToString(" ")
    val ordered = privateActivities(guided).withIndex().sortedBy { it.index !in missed }.map { it.value }
    return LessonSessionUiState(attemptId = UUID.randomUUID().toString(),
        initialReviewIndices = missed.toList(), lesson = GeneratedLesson(
        topicId = topic.id, topicTitle = topic.title, lessonIndex = 0, lessonTitle = when (type) {
            EvaluationType.MINITEST_ADAPTATIVO -> "Repaso guiado · ${topic.title}"
            EvaluationType.REPASO_ESPACIADO -> "Práctica espaciada · ${topic.title}"
            else -> topic.title
        },
        evaluationType = type, approachUsed = topic.recommendedApproach, estimatedMinutes = 5,
        microIntroTitle = topic.title, microIntroBody = guidance.ifBlank { intro }, colombianExample = example,
        petEncouragement = if (guided) "Antes de elegir, explica con tus palabras cómo lo resolverías."
            else if (type == EvaluationType.REPASO_ESPACIADO)
                "Intenta recordar la idea principal antes de consultar una pista."
            else "Practica a tu ritmo con Mochi.",
        activities = ordered, learningObjective = card.summary, reviewSummary = intro))
}

internal fun LessonSessionUiState.resultReview(): String {
    val current = lesson ?: return ""
    val summary = current.reviewSummary.orEmpty()
    if (current.activities.any { !it.id.startsWith("local_") }) return summary
    val corrected = initialReviewIndices.count { it !in missedIndices }
    val progress = when {
        outcome == null || corrected == 0 -> ""
        initialReviewIndices.size == 1 -> "Corregiste el reto pendiente. "
        else -> "Corregiste $corrected de ${initialReviewIndices.size} retos pendientes. "
    }
    if (missedIndices.isEmpty()) return progress + summary
    val advice = OfflineLearningLibrary.open(current.topicId)?.reviewAdvice(missedIndices.toIntArray())
        ?: return progress + summary
    return progress + "Repasa estos retos según su número original. $advice"
}
