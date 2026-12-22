package com.example.domain.pedagogy

/** Fixed sequence so intermediate answers never reveal the difficulty of the next item. */
internal class PracticeMockExam(course: PracticeCourse) {
    val exercises = (0..2).map { course.first(it) }

    fun submit(results: String, answer: String): String {
        val exercise = exercises.getOrNull(results.length) ?: return results
        return when (exercise.evaluate(answer)) {
            MathAnswer.INVALID -> results
            MathAnswer.CORRECT -> results + "1"
            MathAnswer.INCORRECT -> results + "0"
        }
    }
}
