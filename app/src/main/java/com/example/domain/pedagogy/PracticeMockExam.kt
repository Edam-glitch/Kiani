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

    fun recommendedMethod(results: String): KaleMethod? {
        if (!complete(results)) return null
        return KalePracticeEvaluator.decide(
            results.count { it == '1' }, exercises.size, KaleMethod.RECUPERACION
        ).recommendedMethod
    }

    fun guidance(results: String): String? {
        val method = recommendedMethod(results) ?: return null
        return "Mochi recomienda ${method.label}. ${requireNotNull(KalePracticeEvaluator.reason(method))}"
    }

    fun reviewIndices(results: String, onlyMissed: Boolean): List<Int> {
        if (!complete(results)) return emptyList()
        return exercises.indices.filter { !onlyMissed || results[it] == '0' }
    }

    fun feedback(results: String, index: Int): PracticeNarration? {
        if (!complete(results) || index !in exercises.indices) return null
        val verdict = if (results[index] == '1') MathAnswer.CORRECT else MathAnswer.INCORRECT
        val exercise = exercises[index]
        val feedback = exercise.narration(verdict)
        return feedback.copy(text = "${exercise.prompt.forPracticeSpeech()} ${feedback.text}")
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

internal data class MockProgress(val results: String = "", val initial: String = "", val answer: String = "") {
    fun save(exam: PracticeMockExam): List<String> {
        val item = exam.exercises.getOrNull(exam.nextIndex(results))
        val draft = when (item) {
            null -> ""
            is ChoicePracticeExercise -> answer.takeIf { id -> item.options.any { it.id == id } }
            else -> answer.takeIf { it.matches(Regex("-?[0-9]{0,7}([.,][0-9]{0,2})?")) }
        }
        return listOf(results, initial, draft.orEmpty())
    }

    companion object {
        fun restore(exam: PracticeMockExam, data: List<String>): MockProgress? {
            if (data.size != 3) return null
            val (results, initial, answer) = data
            val size = exam.exercises.size
            if (results.length > size || results.any { it !in "01?" }) return null
            if (initial.isEmpty()) {
                if ('?' in results) return null
            } else {
                if (initial.length != size || results.length != size || '0' !in initial) return null
                // Retries reopen every miss and answer pending positions in order.
                if (results.indexOf('?') in 0 until results.lastIndexOf('0')) return null
                if (initial.any { it !in "01" }) return null
                if (initial.indices.any { initial[it] == '1' && results[it] != '1' }) return null
            }
            val progress = MockProgress(results, initial, answer)
            return progress.takeIf { it.save(exam) == data }
        }
    }
}
