package com.example.data.ai

import com.example.data.security.PrivacySanitizer
import com.example.ui.components.OfflineLearningLibrary
import kotlinx.coroutines.flow.single

/** Experimental enrichment of a known curriculum lesson, never an assessment or a reward source. */
internal object AdaptiveLessonDraft {
    data class Draft(val explanation: String, val activity: String)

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
        val instruction = "Adapta ($strategy) al texto base. Solo dos líneas: EXPLICACION: explicación; ACTIVIDAD: reto sin respuesta. No inventes hechos. Base: "
        return (instruction + lesson.intro).also { require(it.length <= 512) }
    }

    fun parse(raw: String): Draft? {
        if (raw.length !in 1..1800) return null
        val text = PrivacySanitizer.redactPersonalData(raw).trim()
        val match = Regex("""EXPLICACI[ÓO]N:\s*([^\r\n]+)\r?\nACTIVIDAD:\s*([^\r\n]+)""",RegexOption.IGNORE_CASE)
            .matchEntire(text) ?: return null
        val explanation = match.groupValues[1].trim()
        val activity = match.groupValues[2].trim()
        if (explanation.length !in 20..1100 || activity.length !in 12..500) return null
        if (explanation == activity) return null
        return Draft(explanation,activity)
    }

    suspend fun generate(model: ExperimentalLocalTutor?, age: Int?, id: String, format: String): Draft? {
        if (age == null || age < 18 || model?.shouldUseLocal() != true) return null
        val lesson = OfflineLearningLibrary.open(id) ?: return null
        val question = prompt(lesson,format)
        val result = model.answer(age.toLong(),lesson.card.title,emptyList(),question).single()
        return parse(result)
    }
}
