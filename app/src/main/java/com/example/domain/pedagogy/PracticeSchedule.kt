package com.example.domain.pedagogy

import java.text.DateFormat
import java.util.Date
import java.util.TimeZone

/** The existing spaced-review timestamps count UTC days since the epoch. */
internal object PracticeSchedule {
    const val PREFERENCES = "kiani_math_review"
    private const val DAY_MS = 86_400_000L

    fun today() = System.currentTimeMillis() / DAY_MS

    fun dueKey(course: PracticeCourse, owner: String) = "${course.progressScope(owner)}:due"

    fun day(value: Any?): Long = (value as? Long)?.takeIf { it in 1L..(Long.MAX_VALUE / DAY_MS) } ?: 0L

    fun notice(due: Long, today: Long): String? {
        if (day(due) == 0L) return null
        if (due <= today) return "Tu repaso está disponible."
        val date = DateFormat.getDateInstance().apply { timeZone = TimeZone.getTimeZone("UTC") }
        return "Próximo repaso sugerido: ${date.format(Date(due * DAY_MS))}"
    }
}
