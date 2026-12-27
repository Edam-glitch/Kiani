package com.example.ui.viewmodel

import com.example.data.model.OpenAnswerGrade
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal suspend fun MutableStateFlow<LessonSessionUiState>.evaluateOnce(
    expected: LessonSessionUiState,
    evaluate: suspend () -> OpenAnswerGrade
) {
    if (expected.evaluatingOpenAnswer || expected.latestOpenGrade != null) return
    val pending = expected.copy(evaluatingOpenAnswer = true, evaluationError = null)
    if (!compareAndSet(expected, pending)) return

    fun finish(grade: OpenAnswerGrade? = null, message: String? = null) {
        update { current ->
            if (current.lesson !== expected.lesson || current.attemptId != expected.attemptId ||
                current.currentActivityIndex != expected.currentActivityIndex || !current.evaluatingOpenAnswer
            ) current else current.copy(
                evaluatingOpenAnswer = false, latestOpenGrade = grade, evaluationError = message
            )
        }
    }
    try {
        finish(grade = evaluate())
    } catch (e: TimeoutCancellationException) {
        finish(message = "La evaluación tardó demasiado. Puedes volver a enviar tu respuesta.")
    } catch (e: CancellationException) {
        finish()
        throw e
    } catch (e: Exception) {
        finish(message = "No pudimos evaluar tu respuesta. Puedes revisarla y volver a enviarla.")
    }
}
