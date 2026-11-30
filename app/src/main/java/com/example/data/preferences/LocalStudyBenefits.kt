package com.example.data.preferences

/** Purchased support and experience are separate from scores and coin rewards.
 * Preserve the original local level scale; a pack contains three uses.
 */
internal data class LocalStudyBenefits(
    val hintsUsed: Int = 0,
    val multiplierUsed: Int = 0,
    val reviewXp: Long = 0,
    val bonusXp: Long = 0
) {
    fun hintsRemaining(packs: Int): Int = 2 + packs * 3 - hintsUsed
    fun multiplierRemaining(packs: Int): Int = packs * 3 - multiplierUsed

    fun useHint(packs: Int): LocalStudyBenefits =
        if (hintsRemaining(packs) > 0) copy(hintsUsed = hintsUsed + 1) else this

    fun earnXp(packs: Int, base: Long, review: Boolean): LocalStudyBenefits {
        require(base in 1..200)
        // A purchased pack promises three lessons, not three daily review events.
        val boosted = !review && multiplierRemaining(packs) > 0
        return copy(multiplierUsed = multiplierUsed + if (boosted) 1 else 0,
            reviewXp = reviewXp + if (review) base else 0L,
            bonusXp = bonusXp + if (boosted) base else 0L)
    }

    fun valid(hintPacks: Int, xpPacks: Int): Boolean =
        hintPacks in 0..10000 && xpPacks in 0..10000 &&
            hintsUsed in 0..(2 + hintPacks * 3) &&
            multiplierUsed in 0..(xpPacks * 3) &&
            hintsRemaining(hintPacks) <= 500 && multiplierRemaining(xpPacks) <= 100 &&
            reviewXp in 0L..20_000_000L && bonusXp in 0L..(multiplierUsed * 200L)

    companion object {
        const val HINT_PACK = "ventaja_pistas"
        const val XP_PACK = "ventaja_xp_2x"
        const val LESSON_XP = 200L
        const val REVIEW_XP = 30L
    }
}
