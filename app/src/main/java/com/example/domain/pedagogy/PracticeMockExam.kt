package com.example.domain.pedagogy

/** Fixed sequence so intermediate answers never reveal the difficulty of the next item. */
internal class PracticeMockExam(course: PracticeCourse) {
    val exercises = (0..2).map { course.first(it) }

    // A retry keeps correct positions and marks only missed items as pending.
    fun retry(results: String): String =
        if (complete(results)) results.replace('0', '?') else results

    fun nextIndex(results: String) = results.indexOf('?').takeIf { it >= 0 } ?: results.length

    private fun complete(results: String) =
        results.length == exercises.size && results.all { it == '0' || it == '1' }

    fun feedback(results: String, index: Int): PracticeNarration? {
        if (!complete(results) || index !in exercises.indices) return null
        val verdict = if (results[index] == '1') MathAnswer.CORRECT else MathAnswer.INCORRECT
        return exercises[index].narration(verdict)
    }

    fun submit(results: String, answer: String): String {
        val index = nextIndex(results)
        val exercise = exercises.getOrNull(index) ?: return results
        val mark = when (exercise.evaluate(answer)) {
            MathAnswer.INVALID -> return results
            MathAnswer.CORRECT -> "1"
            MathAnswer.INCORRECT -> "0"
        }
        return if (index == results.length) results + mark else results.replaceRange(index, index + 1, mark)
    }
}
