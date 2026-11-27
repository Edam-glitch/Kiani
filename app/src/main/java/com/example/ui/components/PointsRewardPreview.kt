package com.example.ui.components

/** Preview-only arithmetic for the Points v2 product contract.
 * Authoritative rewards must be calculated by the trusted backend.
 * All amounts are integer hundredths of a Point.
 */
object PointsRewardPreview {
    private val base = longArrayOf(500, 1000, 1500, 2500, 4000)
    private val exam = longArrayOf(100, 125, 150)
    private val repeat = longArrayOf(100, 20, 10, 5, 0)
    fun assessmentMinor(topicDifficulty: Int, examDifficulty: Int, gradeHundredths: Int, previousPasses: Int): Long {
        require(topicDifficulty in 0..4 && examDifficulty in 0..2)
        require(gradeHundredths in 0..500 && previousPasses >= 0)
        val grade = when {
            gradeHundredths < 300 -> 0L
            gradeHundredths < 400 -> 60L
            gradeHundredths < 450 -> 80L
            gradeHundredths < 500 -> 100L
            else -> 120L
        }
        return base[topicDifficulty] * exam[examDifficulty] * grade * repeat[previousPasses.coerceAtMost(4)] / 1_000_000L
    }
    val milestoneMinor: Map<Int, Long> = mapOf(3 to 500L, 7 to 1500L, 14 to 3000L, 30 to 7500L, 60 to 15000L, 100 to 30000L, 180 to 60000L, 365 to 150000L)
    const val DAILY_STREAK_MINOR = 200L
    const val DAILY_CAP_MINOR = 12000L
    fun formatMinor(amount: Long): String {
        require(amount >= 0)
        val whole = amount / 100
        val fraction = amount % 100
        return if (fraction == 0L) "$whole P" else "$whole,${fraction.toString().padStart(2, '0')} P"
    }
}
