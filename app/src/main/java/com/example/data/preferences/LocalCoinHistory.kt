package com.example.data.preferences

/** Bounded audit trail. It records the balance change in the same atomic write as progress.
 * Older profiles have an opening balance; do not fabricate their historical dates.
 */
internal data class LocalCoinMovement(val delta: Int, val balanceAfter: Int, val reason: String, val timeMs: Long)

internal data class LocalCoinHistory(val opening: Int, val entries: List<LocalCoinMovement> = emptyList()) {
    val balance: Int get() = entries.lastOrNull()?.balanceAfter ?: opening

    fun valid(expectedBalance: Int): Boolean {
        if (opening < 0 || entries.size > LIMIT) return false
        var running = opening.toLong()
        for (entry in entries) {
            if (entry.delta == 0 || entry.reason.isBlank() || entry.reason.length > 135 || entry.timeMs < 0) return false
            running += entry.delta
            if (running !in 0L..Int.MAX_VALUE.toLong() || running != entry.balanceAfter.toLong()) return false
        }
        return running == expectedBalance.toLong()
    }

    fun record(after: Int, reason: String, now: Long): LocalCoinHistory {
        require(after >= 0 && reason.isNotBlank() && reason.length <= 135 && now >= 0)
        require(valid(balance)) { "El historial de Koins no coincide con sus movimientos." }
        if (after == balance) return this
        val updated = entries + LocalCoinMovement(after - balance, after, reason, now)
        val removed = (updated.size - LIMIT).coerceAtLeast(0)
        return LocalCoinHistory(if (removed == 0) opening else updated[removed - 1].balanceAfter, updated.drop(removed))
    }

    companion object { const val LIMIT = 250 }
}
