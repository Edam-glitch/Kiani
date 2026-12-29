package com.example.domain.pedagogy

import java.text.DateFormat
import java.util.Date
import java.util.TimeZone

internal enum class PracticeEntry {
    PRACTICE, REMINDER, WATER_CYCLE_REMINDER, TOPIC_REVIEW;

    fun opensReader(due: Long, today: Long) =
        this == TOPIC_REVIEW || ((this == REMINDER || this == WATER_CYCLE_REMINDER) && PracticeSchedule.isDue(due, today))
}

/** The existing spaced-review timestamps count UTC days since the epoch. */
internal object PracticeSchedule {
    const val PREFERENCES = "kiani_math_review"
    // Keep existing practice keys for the first level seen after upgrading.
    @Synchronized
    fun owner(prefs: android.content.SharedPreferences, id: String, grade: String): String {
        val key = "$id:review_grade"
        val initial = prefs.getString(key, null)
        if (initial == null) prefs.edit().putString(key, grade).apply()
        return if (initial == null || initial == grade) id else "$id:grade:$grade"
    }

    private const val DAY_MS = 86_400_000L

    fun millisUntilNextDay(now: Long = System.currentTimeMillis()): Long =
        DAY_MS - Math.floorMod(now, DAY_MS)

    fun today() = System.currentTimeMillis() / DAY_MS

    fun dueKey(course: PracticeCourse, owner: String) = "${course.progressScope(owner)}:due"

    fun day(value: Any?): Long = (value as? Long)?.takeIf { it in 1L..(Long.MAX_VALUE / DAY_MS) } ?: 0L

    fun isDue(due: Long, today: Long): Boolean = day(due) in 1L..today

    fun level(value: Any?): Int = (value as? Int)?.takeIf { it in 0..2 } ?: 0

    fun startingLevel(due: Long, level: Int, startDay: Long): Int? =
        level.takeIf { isDue(due, startDay) }

    /** The exercise set is fixed when practice begins, even across process restoration. */
    fun afterPractice(
        previous: MathReview?,
        sessionReviewLevel: Int?,
        completedDay: Long,
        mastered: Boolean
    ): MathReview? {
        if (previous != null && sessionReviewLevel == null && isDue(previous.dueDay, completedDay)) {
            // A regular attempt cannot complete a review that only became due mid-session.
            return previous
        }
        return VerifiedMathTutor.nextReview(previous, completedDay, mastered)
    }

    data class ScheduledCourse(val course: PracticeCourse, val date: Long)

    /** Stable sorting keeps the catalog order for courses due on the same day. */
    fun calendar(owner: String, stored: Map<String, *>, shown: Set<String> = emptySet()): List<ScheduledCourse> {
        if (owner.isBlank() || stored.isEmpty()) return emptyList()
        return PracticeCourse.entries.mapNotNull { course ->
            val date = day(stored[dueKey(course, owner)])
            if (date > 0 && course.id !in shown) ScheduledCourse(course, date) else null
        }.sortedBy { it.date }
    }

    fun dueCourses(owner: String, stored: Map<String, *>, today: Long, shown: Set<String>): List<PracticeCourse> =
        calendar(owner, stored, shown).takeWhile { it.date <= today }.map { it.course }

    data class UpcomingReview(val date: Long, val courses: List<PracticeCourse>)

    fun laterNotice(owner: String, course: PracticeCourse, stored: Map<String, *>, today: Long, nearest: Long?): String? {
        if (owner.isBlank() || nearest == null) return null
        val due = day(stored[dueKey(course, owner)])
        return if (due > nearest && due > today) notice(due, today) else null
    }

    fun nextReview(owner: String, stored: Map<String, *>, today: Long): UpcomingReview? {
        val future = calendar(owner, stored).dropWhile { it.date <= today }
        val nearest = future.firstOrNull()?.date ?: return null
        return UpcomingReview(nearest, future.takeWhile { it.date == nearest }.map { it.course })
    }

    data class HomeReviews(val onCards: Set<PracticeCourse>, val pending: List<PracticeCourse>)

    fun homeReviews(owner: String, stored: Map<String, *>, today: Long, cards: Set<String>): HomeReviews {
        val (visible, pending) = dueCourses(owner, stored, today, emptySet()).partition { it.id in cards }
        return HomeReviews(visible.toSet(), pending)
    }

    fun reviewInterval(days: Long): String {
        require(days > 0)
        return if (days == 1L) "mañana" else "en $days días"
    }

    fun spokenNotice(due: Long, today: Long): String? {
        if (day(due) == 0L || isDue(due, today)) return notice(due, today)
        val date = DateFormat.getDateInstance(DateFormat.LONG, java.util.Locale("es", "CO"))
        date.timeZone = TimeZone.getTimeZone("UTC")
        val whenToReview = reviewInterval(due - today)
        return "Te sugiero repasar $whenToReview, el ${date.format(Date(due * DAY_MS))}."
    }

    fun notice(due: Long, today: Long): String? {
        if (day(due) == 0L) return null
        if (isDue(due, today)) return "Tu repaso está disponible."
        val date = DateFormat.getDateInstance().apply { timeZone = TimeZone.getTimeZone("UTC") }
        return "Próximo repaso sugerido: ${date.format(Date(due * DAY_MS))}"
    }
}
