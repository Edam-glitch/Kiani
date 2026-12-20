package com.example.domain.pedagogy

/** Media that is actually available in the reviewed native practice. */
internal enum class KaleMediaMode(val label: String) {
    TEXT("Texto y lectura"),
    VOICE("Voz y audio"),
    MANGA("Manga visual"),
    INTERACTIVE("Actividad interactiva")
}

internal data class KaleMediaPlan(
    val primary: KaleMediaMode,
    val available: Set<KaleMediaMode>,
    val reason: String
)

/**
 * Selects a presentation route from real packaged resources only.
 * It never claims video, simulation or 3D when those resources are absent.
 */
internal object KaleMediaPlanner {
    fun plan(course: PracticeCourse, method: KaleMethod, hasManga: Boolean): KaleMediaPlan {
        val available = buildSet {
            add(KaleMediaMode.TEXT)
            add(KaleMediaMode.VOICE)
            add(KaleMediaMode.INTERACTIVE)
            if (course == PracticeCourse.WATER && hasManga) add(KaleMediaMode.MANGA)
        }
        val requested = when (method) {
            KaleMethod.AUDITIVO -> KaleMediaMode.VOICE
            KaleMethod.NARRATIVO_MANGA, KaleMethod.VISUAL -> KaleMediaMode.MANGA
            KaleMethod.LECTURA_ESCRITURA, KaleMethod.SOCRATICO -> KaleMediaMode.TEXT
            else -> KaleMediaMode.INTERACTIVE
        }
        val primary = requested.takeIf { it in available } ?: KaleMediaMode.TEXT
        val reason = when (primary) {
            KaleMediaMode.TEXT -> "Usaremos texto claro y ejemplos revisados; puedes escuchar el mismo contenido."
            KaleMediaMode.VOICE -> "La voz del dispositivo acompaña el texto accesible; no reemplaza la lectura."
            KaleMediaMode.MANGA -> "El manga revisado acompaña la explicación y los retos objetivos."
            KaleMediaMode.INTERACTIVE -> "Resolverás retos con retroalimentación y podrás consultar texto o voz."
        }
        return KaleMediaPlan(primary, available, reason)
    }
}
