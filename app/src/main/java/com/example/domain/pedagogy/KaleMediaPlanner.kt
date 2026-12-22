package com.example.domain.pedagogy

import com.example.domain.pedagogy.profile.Preference

internal data class KaleProfileAdvice(val strategy: PedagogicalStrategy?, val media: KaleMediaMode? = null)

/** Media that is actually available in the reviewed native practice. */
internal enum class KaleMediaMode(val label: String) {
    TEXT("Texto y lectura"),
    VOICE("Voz y audio"),
    EXAMPLE("Ejemplo práctico"),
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
    fun preferred(course: PracticeCourse, preferences: Set<Preference>): KaleMediaMode? =
        preferences.mapNotNull {
            when (it) {
                Preference.AUDIO -> KaleMediaMode.VOICE
                Preference.EXAMPLE -> KaleMediaMode.EXAMPLE
                Preference.READING -> KaleMediaMode.TEXT
                Preference.STORY, Preference.VISUAL -> KaleMediaMode.MANGA.takeIf { course == PracticeCourse.WATER }
                else -> null
            }
        }.distinct().singleOrNull()

    fun plan(course: PracticeCourse, method: KaleMethod, hasManga: Boolean,
             preferred: KaleMediaMode? = null): KaleMediaPlan {
        val available = buildSet {
            add(KaleMediaMode.TEXT)
            add(KaleMediaMode.VOICE)
            if (course.exampleExplanation.isNotBlank()) add(KaleMediaMode.EXAMPLE)
            add(KaleMediaMode.INTERACTIVE)
            if (course == PracticeCourse.WATER && hasManga) add(KaleMediaMode.MANGA)
        }
        val requested = when (method) {
            KaleMethod.AUDITIVO -> KaleMediaMode.VOICE
            KaleMethod.NARRATIVO_MANGA, KaleMethod.VISUAL -> KaleMediaMode.MANGA
            KaleMethod.LECTURA_ESCRITURA, KaleMethod.SOCRATICO -> KaleMediaMode.TEXT
            else -> KaleMediaMode.INTERACTIVE
        }
        val primary = preferred?.takeIf { it in available } ?: requested.takeIf { it in available } ?: KaleMediaMode.TEXT
        val reason = when (primary) {
            KaleMediaMode.TEXT -> "Usaremos texto claro y ejemplos revisados; puedes escuchar el mismo contenido."
            KaleMediaMode.EXAMPLE -> "Compara el ejemplo con la regla y explica qué harías en una situación parecida."
            KaleMediaMode.VOICE -> "La voz del dispositivo acompaña el texto accesible; no reemplaza la lectura."
            KaleMediaMode.MANGA -> "El manga revisado acompaña la explicación y los retos objetivos."
            KaleMediaMode.INTERACTIVE -> "Resolverás retos con retroalimentación y podrás consultar texto o voz."
        }
        return KaleMediaPlan(primary, available, reason)
    }
}
