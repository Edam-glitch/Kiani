package com.example.data.ai

/** Recommendation only: performance-based review overrides tentative preferences.
 * Prefer a concrete supported format from either initial strategy. Never infer mastery from a preference.
 */
internal object LocalLessonFormatPolicy {
    private val specialized = mapOf(
        "experiencial" to listOf("simulation"),
        "descubrimiento" to listOf("simulation"),
        "activo" to listOf("simulation"),
        "problemas" to listOf("simulation"),
        "reflexivo" to listOf("debate","reading"),
        "observacional" to listOf("visual"),
        "multisensorial" to listOf("visual","comic","reading")
    )
    private val exampleFirst = setOf("experiencial","significativo","activo","problemas","descubrimiento","observacional")

    fun choose(available: Set<String>, primary: String?, secondary: String?, evidenceFormat: String?): String {
        require("concept" in available)
        evidenceFormat?.takeIf { it in available }?.let { return it }
        val approaches = listOfNotNull(primary,secondary).distinct()
        for (approach in approaches) {
            specialized[approach].orEmpty().firstOrNull { it in available }?.let { return it }
        }
        return if ("example" in available && approaches.any { it in exampleFirst }) "example" else "concept"
    }
}
