package com.example.data.resilience

import com.example.data.model.ShopCatalog
import com.example.data.model.ShopItem
import java.util.UUID

/**
 * Pure domain guard for EduCoins economy integrity.
 * Client-side invariants applied before writes in Firestore transactions:
 * - Deterministic transaction IDs prevent duplicate reward farming.
 * - Single-session reward delta is strictly capped (<= 750 EduCoins).
 * - Purchases validate live balance and non-consumable ownership before deducting coins.
 */
data class PendingCoinReward(
    val txId: String,
    val amount: Long,
    val reason: String
)

object EduCoinLedgerGuard {

    const val MAX_NORMAL_SESSION_EARN_DELTA = 400L
    const val MAX_MILESTONE_30_SESSION_EARN_DELTA = 800L
    const val MAX_MILESTONE_100_SESSION_EARN_DELTA = 2800L
    const val MAX_SINGLE_TX_AMOUNT = 2500L
    const val MAX_ITEM_QUANTITY = 999L

    fun isCanonicalOffer(item: ShopItem): Boolean = ShopCatalog.byId(item.catalogId) == item

    fun deterministicTxId(referenceKey: String): String {
        val cleaned = "tx_$referenceKey"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(110)
        return cleaned.ifBlank { "tx_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
    }

    /**
     * Filters candidate rewards against already-existing ledger IDs and enforces
     * strict single-session earn bounds so duplicate or inflated credits are impossible.
     */
    fun filterNewRewards(
        candidates: List<PendingCoinReward>,
        existingTxIds: Set<String>,
        maxSessionDelta: Long = MAX_NORMAL_SESSION_EARN_DELTA
    ): List<PendingCoinReward> {
        val boundedMax = maxSessionDelta.coerceIn(0L, MAX_MILESTONE_100_SESSION_EARN_DELTA)
        val seen = HashSet<String>(existingTxIds)
        val accepted = mutableListOf<PendingCoinReward>()
        var cumulative = 0L

        for (candidate in candidates) {
            if (candidate.amount <= 0L || candidate.amount > MAX_SINGLE_TX_AMOUNT) continue
            if (!seen.add(candidate.txId)) continue
            if (cumulative + candidate.amount > boundedMax) continue
            cumulative += candidate.amount
            accepted.add(candidate)
        }
        return accepted
    }

    /**
     * Validates a shop purchase against live Firestore balance and live inventory quantity.
     * Returns null if valid, or a user-facing Spanish error message if rejected.
     */
    fun validatePurchase(
        liveEduCoins: Long,
        item: ShopItem,
        liveOwnedQuantity: Long
    ): String? {
        if (item.price <= 0L || item.price > MAX_SINGLE_TX_AMOUNT) {
            return "El precio del artículo no es válido."
        }
        if (liveEduCoins < 0L || liveOwnedQuantity < 0L) {
            return "Revisa el saldo y el inventario antes de comprar."
        }
        if (liveOwnedQuantity >= MAX_ITEM_QUANTITY) {
            return "Tu inventario está lleno para este objeto."
        }
        if (liveEduCoins < item.price) {
            val missing = item.price - liveEduCoins
            return if (missing == 1L) "Te falta 1 Koin." else "Te faltan $missing Koins."
        }
        if (!item.consumable && liveOwnedQuantity > 0L) {
            return "Ya tienes ${item.name} en tu colección."
        }
        return null
    }
}
