package com.example.domain.pedagogy.profile

import com.example.data.model.LearningApproach
import com.example.data.model.LearningProfileAnalysis

/**
 * Compatibility projection for the existing synchronized profile fields. Recommendations are
 * teaching methods to try, not fixed learning styles, psychological traits or a confidence score.
 * The full confirmed P1 evidence stays in its protected owner-scoped record.
 */
internal fun LearningProfileOutput.toConnectedAnalysis(): LearningProfileAnalysis {
    val methods = practice.flatMap { it.methods }.groupingBy { it.mappedApproach }.eachCount()
    val ordered = methods.entries.sortedWith(compareByDescending<Map.Entry<LearningApproach, Int>> { it.value }
        .thenBy { it.key.ordinal })
    val primary = ordered.firstOrNull()?.key ?: LearningApproach.ACTIVO
    val total = methods.values.sum().coerceAtLeast(1)
    val scores = ordered.associate { it.key.key to (it.value * 100L / total) }
        .ifEmpty { mapOf(primary.key to 0L) }
    val strengths = demonstrated.map { "Resolvió un reto sobre ${it.concept}." }.distinct().take(6)
    val suggestions = practice.map { it.activity + " — " + it.reason }.distinct().take(6)
    val summary = buildString {
        append("Perfil educativo P1: observaciones de las actividades realizadas. ")
        append("Las estrategias son opciones para probar, no un tipo fijo de aprendizaje. ")
        if (evidence.isEmpty()) append("Aún no hay retos con respuesta evaluable. ")
        else append("Se resolvieron ${demonstrated.size} de ${evidence.size} retos con respuesta evaluable. ")
        append("No es un diagnóstico psicológico ni una medición de inteligencia o confianza.")
    }
    return LearningProfileAnalysis(primary.key, ordered.drop(1).take(4).map { it.key.key },
        scores, strengths, suggestions, summary, 0)
}
