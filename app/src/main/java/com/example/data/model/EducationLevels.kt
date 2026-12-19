package com.example.data.model

/** Stable persisted keys; old grade values remain compatible. */
object EducationLevels {
    const val MIN_AGE = 10
    const val MAX_AGE = 120
    val labels = linkedMapOf(
        "primaria" to "Primaria",
        "secundaria" to "Secundaria (6.° a 9.°)",
        "decimo" to "Décimo (10.°)",
        "undecimo" to "Undécimo (11.°)",
        "tecnico" to "Técnico o tecnológico",
        "universitario" to "Universidad",
        "posgrado" to "Posgrado",
        "autodidacta" to "Aprendizaje independiente",
        "otro" to "Otro nivel"
    )
    fun requireValid(key: String): String {
        require(key in labels) { "Selecciona un nivel educativo válido." }
        return key
    }
    fun label(key: String): String = labels[key] ?: "Nivel no especificado"
}
