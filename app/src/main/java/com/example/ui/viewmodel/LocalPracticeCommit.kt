package com.example.ui.viewmodel

import kotlin.coroutines.cancellation.CancellationException

/** The transaction determines success. Reloading the dashboard cannot undo it. */
internal suspend fun commitLocalPractice(
    write: suspend () -> Unit,
    reload: suspend () -> Unit,
    onStaleDashboard: () -> Unit
): Result<Unit> {
    try {
        write()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        return Result.failure(failure)
    }
    try {
        reload()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        onStaleDashboard()
    }
    return Result.success(Unit)
}
