package com.example.ui.components

import kotlin.coroutines.cancellation.CancellationException

/** Keep cancellation distinct from a recoverable storage failure. */
internal suspend fun saveKaleEvidence(write: suspend () -> Result<Unit>): Boolean = try {
    val result = write()
    val failure = result.exceptionOrNull()
    if (failure is CancellationException) throw failure
    result.isSuccess
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    false
}

internal fun needsEvidenceConfirmation(stage: Int, lastQuestion: Int, hasRecorder: Boolean, status: String) =
    stage > lastQuestion && hasRecorder && status != "saved"
