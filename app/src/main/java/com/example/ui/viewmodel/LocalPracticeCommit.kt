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

/** A fresh request lets a failed reload offer another explicit retry. */
internal class PracticeReload<T>(val owner: T, val purchaseReceipt: String? = null) {
    suspend fun retry(current: () -> T?, reload: suspend () -> Unit): PracticeReload<T>? {
        if (current() != owner) return null
        return try {
            reload()
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (current() == owner) PracticeReload(owner, purchaseReceipt) else null
        }
    }
}

/** Independent of snackbar lifetime. Only a fresh inventory read releases a paid purchase. */
internal class PendingInventory {
    class Receipt(val account: String, val message: String)
    private val pending = mutableMapOf<String, Receipt>()

    suspend fun purchase(account: String, buy: suspend () -> PurchaseConfirmation): PurchaseConfirmation {
        pending[account]?.let { return PurchaseConfirmation(it.message, true) }
        val result = buy()
        if (result.needsReload) pending[account] = Receipt(account, result.message)
        return result
    }

    fun snapshot(account: String): Receipt? = pending[account]

    fun refreshed(snapshot: Receipt?) {
        if (snapshot != null && pending[snapshot.account] === snapshot) pending.remove(snapshot.account)
    }
}
