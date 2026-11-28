package com.example.data.preferences

import com.example.data.model.EduCoinRewards
import java.util.Calendar
import java.util.TimeZone

/** Same reward amounts as the live catalog, backed by local evidence.
 * Dates cannot be replayed backwards. This is not a server-authoritative ledger.
 */
internal data class LocalDailyKoins(
    val day: Int = -1,
    val mask: Int = 0,
    val lastStudyDay: Int = -1,
    val streak: Int = 0,
    val longest: Int = 0,
    val studyDays: Int = 0,
    val lessons: Int = 0,
    val care: Int = 0,
    val reviews: Int = 0
) {
    val total: Int get() = (studyDays * EduCoinRewards.DAILY_STREAK_MAINTAINED +
        (lessons + care + reviews) * EduCoinRewards.COMPLETE_DAILY_MISSION +
        (if (longest >= 7) EduCoinRewards.STREAK_7_DAYS else 0L) +
        (if (longest >= 30) EduCoinRewards.STREAK_30_DAYS else 0L) +
        (if (longest >= 100) EduCoinRewards.STREAK_100_DAYS else 0L)).toInt()

    fun valid(): Boolean = day in -1..100000 && mask in 0..7 &&
        lastStudyDay in -1..day && streak in 0..studyDays && longest in streak..studyDays &&
        studyDays in 0..(day + 1) && lessons in 0..studyDays && reviews in 0..studyDays &&
        care in 0..(day + 1) && (lastStudyDay == -1) == (studyDays == 0) &&
        (studyDays != 0 || streak == 0 && longest == 0) &&
        (day != -1 || mask == 0) &&
        (mask and LESSON == 0 || lessons > 0 && lastStudyDay == day) &&
        (mask and REVIEW == 0 || reviews > 0 && lastStudyDay == day) &&
        (mask and CARE == 0 || care > 0)

    fun earn(event: Int, today: Int, protectOneDay: Boolean = false): LocalDailyKoins {
        if (event !in setOf(LESSON,CARE,REVIEW) || today !in 0..100000 || today < day) return this
        val base = if (today == day) this else copy(day = today, mask = 0)
        if (base.mask and event != 0) return base
        val study = event != CARE && base.lastStudyDay != today
        val continues = base.lastStudyDay >= 0 && (base.lastStudyDay == today - 1 || (protectOneDay && base.lastStudyDay == today - 2))
        val newStreak = if (!study) base.streak else if (continues) base.streak + 1 else 1
        return base.copy(mask = base.mask or event,
            lastStudyDay = if (study) today else base.lastStudyDay,
            streak = newStreak, longest = maxOf(base.longest,newStreak),
            studyDays = base.studyDays + if (study) 1 else 0,
            lessons = base.lessons + if (event == LESSON) 1 else 0,
            care = base.care + if (event == CARE) 1 else 0,
            reviews = base.reviews + if (event == REVIEW) 1 else 0)
    }

    fun completed(event: Int, today: Int) = today == day && mask and event != 0

    companion object {
        const val LESSON = 1
        const val CARE = 2
        const val REVIEW = 4

        /** Use the device calendar day (same date convention as daily missions). */
        fun today(now: Long = System.currentTimeMillis()): Int {
            val local = Calendar.getInstance().apply { timeInMillis = now }
            val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(local.get(Calendar.YEAR),local.get(Calendar.MONTH),local.get(Calendar.DAY_OF_MONTH))
            }
            return (utc.timeInMillis / 86400000L).toInt()
        }
    }
}
