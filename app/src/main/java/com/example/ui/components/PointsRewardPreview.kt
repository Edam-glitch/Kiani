package com.example.ui.components

/** Points v3 display estimates only. Never authorizes a wallet credit. */
object PointsRewardPreview {
    private val lessons = longArrayOf(200, 400, 600, 1000, 1500)
    private val exams = longArrayOf(500, 1000, 1500, 2500, 4000)
    private val presentations = longArrayOf(800, 1500, 2300, 3800, 6000)
    private val examFactors = longArrayOf(100, 125, 150)
    private val repeats = longArrayOf(100, 20, 10, 5, 0)

    fun lessonMinor(difficulty: Int, previousPasses: Int): Long {
        require(difficulty in 0..4 && previousPasses >= 0)
        return lessons[difficulty] * repeats[previousPasses.coerceAtMost(4)] / 100
    }

    fun repeatPercent(previousPasses: Int, bestPriorGrade: Int?, grade: Int): Long {
        require(previousPasses >= 0 && grade in 0..500)
        require(if (previousPasses == 0) bestPriorGrade == null else bestPriorGrade != null && bestPriorGrade in 300..500)
        if (grade < 300) return 0
        return when (previousPasses) {
            0 -> 100
            1 -> when {
                bestPriorGrade!! >= 400 -> 15
                grade >= 450 -> 50
                grade > bestPriorGrade -> 30
                else -> 20
            }
            2 -> 10
            3 -> 5
            else -> 0
        }
    }

    fun assessmentMinor(topicDifficulty: Int, examDifficulty: Int, gradeHundredths: Int,
        previousPasses: Int, bestPriorGrade: Int? = if (previousPasses == 0) null else 500,
        presentation: Boolean = false): Long {
        require(topicDifficulty in 0..4 && examDifficulty in 0..2)
        val repeat = repeatPercent(previousPasses, bestPriorGrade, gradeHundredths)
        val grade = when {
            gradeHundredths < 300 -> 0L
            gradeHundredths < 400 -> 60L
            gradeHundredths < 450 -> 80L
            gradeHundredths < 500 -> 100L
            else -> 120L
        }
        val base = if (presentation) presentations else exams
        return base[topicDifficulty] * examFactors[examDifficulty] * grade * repeat / 1_000_000L
    }

    val milestoneMinor: Map<Int, Long> = mapOf(3 to 500L, 7 to 1500L, 14 to 3000L, 30 to 7500L, 60 to 15000L, 100 to 30000L, 180 to 60000L, 365 to 150000L)
    const val DAILY_STREAK_MINOR = 200L
    const val DAILY_CAP_MINOR = 12000L
    fun formatMinor(amount: Long): String {
        require(amount >= 0)
        val whole = amount / 100
        val fraction = amount % 100
        return if (fraction == 0L) "₱$whole" else "₱$whole,${fraction.toString().padStart(2, '0')}"
    }
}
