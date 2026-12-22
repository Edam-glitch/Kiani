package com.example.domain.pedagogy

internal data class LessonRecall(val question: String, val hint: String) {
    fun speech(includeHint: Boolean) = if (includeHint) "$question Pista. $hint" else question
}
