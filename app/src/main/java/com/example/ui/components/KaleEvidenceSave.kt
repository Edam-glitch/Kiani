package com.example.ui.components

import kotlin.coroutines.cancellation.CancellationException

internal class PracticeStorageFull(cause: Throwable) : Exception(cause)

/** Keep cancellation distinct from a recoverable storage failure. */
internal suspend fun saveKaleEvidence(write: suspend () -> Result<Unit>): String {
    val failure = try {
        write().exceptionOrNull()
    } catch (error: Exception) {
        error
    }
    return when (failure) {
        null -> "saved"
        is CancellationException -> throw failure
        is PracticeStorageFull -> "storage_full"
        is java.net.UnknownHostException, is java.net.SocketTimeoutException,
        is java.net.SocketException -> "network_error"
        else -> "error"
    }
}

internal fun needsEvidenceConfirmation(stage: Int, lastQuestion: Int, hasRecorder: Boolean, status: String) =
    stage > lastQuestion && hasRecorder && status != "saved"
