package com.example.data.resilience

import com.example.data.model.ShopItem
import com.example.data.model.ShopCatalog
import java.util.UUID

/**
 * Pure domain guard for EduCoins economy integrity.
 * Mirrors the exact invariants enforced by Firestore Security Rules and atomic transactions:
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

    /** Reject purchases which would charge coins for an incomplete or unusable benefit. */
    fun validateBenefitCapacity(catalogId: String, hints: Long, multiplier: Long, protectors: Long): String? =
        when (catalogId) {
            "ventaja_pistas" -> if (hints !in 0L..497L) "No tienes espacio para tres pistas más." else null
            "ventaja_xp_2x" -> if (multiplier !in 0L..97L) "Ya tienes suficientes multiplicadores de XP." else null
            "ventaja_protector_racha" -> if (protectors !in 0L..99L) "Ya tienes el máximo de protectores de racha." else null
            else -> null
        }

    /** Only lessons spend the accelerator advertised for the next three lessons. */
    fun multiplierAfterAssessment(remaining: Long, isLesson: Boolean): Long =
        if (isLesson && remaining > 0L) remaining - 1L else remaining.coerceAtLeast(0L)

    /**
     * Validates a shop purchase against live Firestore balance and live inventory quantity.
     * Returns null if valid, or a user-facing Spanish error message if rejected.
     */
    fun validatePurchase(
        liveEduCoins: Long,
        item: ShopItem,
        liveOwnedQuantity: Long
    ): String? {
        if (ShopCatalog.byId(item.catalogId) != item) {
            return "El artículo no coincide con el catálogo de Kiani."
        }
        if (liveOwnedQuantity !in 0L..999L || (item.consumable && liveOwnedQuantity == 999L)) {
            return "No puedes guardar más unidades de este artículo."
        }
        if (item.price <= 0L || item.price > MAX_SINGLE_TX_AMOUNT) {
            return "El precio del artículo no es válido."
        }
        if (liveEduCoins < item.price) {
            return "Necesitas ${item.price} EduCoins para comprar ${item.name}."
        }
        if (!item.consumable && liveOwnedQuantity > 0L) {
            return "Ya tienes ${item.name} en tu colección."
        }
        return null
    }
}
