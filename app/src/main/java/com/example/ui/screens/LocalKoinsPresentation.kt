package com.example.ui.screens

import com.example.data.model.CoinTransaction
import com.example.data.preferences.GuestProgress
import com.google.firebase.Timestamp
import java.util.Date
import kotlin.math.abs

/** Presentation adapter only. Local movements never become cloud ledger records. */
internal object LocalKoinsPresentation {
    fun transactions(progress: GuestProgress): List<CoinTransaction> {
        val history = progress.coinHistory
        val opening = history?.opening ?: progress.koins
        val movements = history?.entries.orEmpty().mapIndexed { index, entry ->
            CoinTransaction(id = "local_$index", txType = if (entry.delta > 0) "earn" else "spend",
                amount = abs(entry.delta.toLong()), reason = entry.reason, balanceAfter = entry.balanceAfter.toLong(),
                createdAt = runCatching { Timestamp(Date(entry.timeMs)) }.getOrNull())
        }.asReversed()
        return movements + if (opening > 0) listOf(CoinTransaction(id = "local_opening", txType = "opening",
            amount = opening.toLong(), reason = "Saldo anterior al historial disponible", balanceAfter = opening.toLong())) else emptyList()
    }
}
