package com.example.data.ai

import com.example.data.security.PrivacySanitizer
import com.example.ui.components.OfflineLearningLibrary
import kotlinx.coroutines.flow.single

/** Experimental enrichment of a known curriculum lesson, never an assessment or a reward source. */
internal object AdaptiveLessonDraft {
    const val MAX_PROMPT_CHARS = 640
    data class Draft(val objective: String, val explanation: String, val example: String, val activity: String, val review: String)

    private val strategies = mapOf(
        "concept" to "teoría breve",
        "example" to "ejemplo primero",
        "recall" to "recuerdo activo",
        "simulation" to "situación práctica",
        "reading" to "lectura guiada",
        "debate" to "reflexión",
        "visual" to "descripción visual",
        "comic" to "relato breve"
    )

    fun prompt(lesson: OfflineLearningLibrary.Lesson, format: String): String {
        val strategy = strategies[format] ?: strategies.getValue("concept")
        // Fixed curriculum, no student identity, free text, previous conversation or answer keys.
        return buildString {
            append(lesson.card.title).append(". Formato: ").append(strategy).append(".\n")
            append("Material: ").append(lesson.intro).append('\n')
            append("Ejemplo de referencia: ").append(lesson.example)
        }.also { require(it.length <= MAX_PROMPT_CHARS) }
    }

    fun parse(raw: String): Draft? {
        if (raw.length !in 1..3000) return null
        val text = PrivacySanitizer.redactPersonalData(raw).trim()
        val labels = listOf("OBJETIVO", "EXPLICACI[ÓO]N", "EJEMPLO", "ACTIVIDAD", "REPASO")
        val lines = text.lines()
        if (lines.size != labels.size) return null
        val limits = listOf(12..240, 20..1100, 15..500, 12..500, 12..350)
        val values = lines.mapIndexed { index, line ->
            val match = Regex(labels[index] + """:\s*(.+)""", RegexOption.IGNORE_CASE)
                .matchEntire(line.trim()) ?: return null
            val value = match.groupValues[1].trim()
            if (value.length !in limits[index] || value.any { it.isISOControl() }) return null
            if (value.last() !in ".?!" || value.endsWith("...") || value.none(Char::isLetter)) return null
            if (Regex("""(?:OBJETIVO|EXPLICACI[ÓO]N|EJEMPLO|ACTIVIDAD|REPASO):""", RegexOption.IGNORE_CASE).containsMatchIn(value)) return null
            value
        }
        if (values.map { it.lowercase().replace(Regex("""\s+"""), " ") }.distinct().size != values.size) return null
        if (GeneratedLessonSafety.inspect(values) != null) return null
        return Draft(values[0], values[1], values[2], values[3], values[4])
    }

    suspend fun generate(model: ExperimentalLocalTutor?, age: Int?, id: String, format: String): Draft? {
        if (age == null || age < 18 || model?.shouldUseLocal() != true) return null
        val lesson = OfflineLearningLibrary.open(id) ?: return null
        val question = prompt(lesson,format)
        val result = model.lesson(age.toLong(), lesson.card.title, question).single()
        return parse(result)
    }
}
