package com.example.domain.pedagogy

import java.text.DateFormat
import java.util.Date
import java.util.TimeZone

internal enum class PracticeEntry {
    PRACTICE, REMINDER, TOPIC_REVIEW;

    fun opensReader(due: Long, today: Long) =
        this == TOPIC_REVIEW || (this == REMINDER && PracticeSchedule.isDue(due, today))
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

    fun dueCourses(owner: String, stored: Map<String, *>, today: Long, shown: Set<String>): List<PracticeCourse> {
        if (owner.isBlank() || stored.isEmpty()) return emptyList()
        return PracticeCourse.entries.mapNotNull { course ->
            val due = day(stored[dueKey(course, owner)])
            if (course.id !in shown && isDue(due, today)) course to due else null
        }.sortedBy { it.second }.map { it.first }
    }

    data class UpcomingReview(val date: Long, val courses: List<PracticeCourse>)

    fun laterNotice(owner: String, course: PracticeCourse, stored: Map<String, *>, today: Long, nearest: Long?): String? {
        if (owner.isBlank() || nearest == null) return null
        val due = day(stored[dueKey(course, owner)])
        return if (due > nearest && due > today) notice(due, today) else null
    }

    fun nextReview(owner: String, stored: Map<String, *>, today: Long): UpcomingReview? {
        if (owner.isBlank()) return null
        val future = PracticeCourse.entries.mapNotNull { course ->
            val due = day(stored[dueKey(course, owner)])
            if (due > 0 && due > today) course to due else null
        }
        val nearest = future.minOfOrNull { it.second } ?: return null
        return UpcomingReview(nearest, future.filter { it.second == nearest }.map { it.first })
    }

    data class HomeReviews(val onCards: Set<PracticeCourse>, val pending: List<PracticeCourse>)

    fun homeReviews(owner: String, stored: Map<String, *>, today: Long, cards: Set<String>): HomeReviews {
        val (visible, pending) = dueCourses(owner, stored, today, emptySet()).partition { it.id in cards }
        return HomeReviews(visible.toSet(), pending)
    }

    fun spokenNotice(due: Long, today: Long): String? {
        if (day(due) == 0L || isDue(due, today)) return notice(due, today)
        val date = DateFormat.getDateInstance(DateFormat.LONG, java.util.Locale("es", "CO"))
        date.timeZone = TimeZone.getTimeZone("UTC")
        val whenToReview = if (due == today + 1L) "mañana," else "el"
        return "Te sugiero repasar $whenToReview ${date.format(Date(due * DAY_MS))}."
    }

    fun notice(due: Long, today: Long): String? {
        if (day(due) == 0L) return null
        if (isDue(due, today)) return "Tu repaso está disponible."
        val date = DateFormat.getDateInstance().apply { timeZone = TimeZone.getTimeZone("UTC") }
        return "Próximo repaso sugerido: ${date.format(Date(due * DAY_MS))}"
    }
}
