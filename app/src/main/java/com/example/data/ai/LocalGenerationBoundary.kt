package com.example.data.ai

import com.example.data.security.PrivacySanitizer

/** Resource and privacy boundary for the optional native tutor, not a safety certification. */
internal object LocalGenerationBoundary {
    const val MAX_HISTORY_CHARS = 2400
    const val MAX_ANSWER_CHARS = 3800
    data class Turn(val role: String,val text: String)

    private fun clean(text: String, limit: Int): String =
        PrivacySanitizer.redactPersonalData(text).take(limit).trim()

    fun question(text: String): String = clean(text,512).also { require(it.isNotBlank()) }
    fun lessonSource(text: String): String = PrivacySanitizer.redactPersonalData(text).trim().also {
        require(it.length in 1..AdaptiveLessonDraft.MAX_PROMPT_CHARS)
    }
    fun subject(text: String?): String? = text?.let { clean(it,115).takeIf(String::isNotBlank) }

    /** Keep complete recent question/answer pairs, in order; never import system messages. */
    fun history(turns: List<Turn>): List<Turn> {
        val recent = turns.takeLast(8)
        val result = mutableListOf<List<Turn>>()
        var remaining = MAX_HISTORY_CHARS
        var i = recent.lastIndex
        while (i >= 1) {
            val reply = recent[i]
            val ask = recent[i-1]
            if (ask.role != "user" || reply.role != "assistant") { i--; continue }
            val q = clean(ask.text,512)
            val a = clean(reply.text,480)
            if (q.isNotBlank() && a.isNotBlank()) {
                if (q.length + a.length > remaining) break
                result.add(listOf(Turn("user",q),Turn("assistant",a)))
                remaining -= q.length+a.length
            }
            i -= 2
        }
        return result.asReversed().flatten()
    }

    /** Emit only a complete, redacted terminal result; a safety block always takes precedence. */
    class Terminal {
        private var completed: String? = null
        private var blocked: String? = null
        private var failed = false
        fun complete(text: String) {
            if (blocked != null) return
            if (completed != null) { failed = true; return }
            completed = clean(text,MAX_ANSWER_CHARS)
        }
        fun block(text: String) {
            blocked = clean(text,MAX_ANSWER_CHARS).ifBlank { "No puedo completar esta consulta. Puedes elegir otro tema educativo." }
        }
        fun fail() { failed = true }
        fun result(): String = blocked ?: checkNotNull(completed?.takeIf { !failed && it.isNotBlank() }) {
            "El tutor local no devolvió una respuesta completa."
        }
    }
}
