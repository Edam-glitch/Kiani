package com.example.domain.pedagogy

/**
 * A reversible presentation preference. AUTO follows the current evidence-based
 * recommendation; the other options are explicit learner choices, never labels.
 */
internal enum class KalePresentationChoice(val key: String, val label: String) {
    AUTO("auto", "Automática"),
    CLASSIC("classic", "Clásica"),
    FOCUS("focus", "Enfocada"),
    GUIDED("guided", "Guiada");

    companion object {
        fun fromKey(raw: String?): KalePresentationChoice =
            entries.firstOrNull { it.key == raw } ?: AUTO
    }
}

internal enum class KalePresentationMode(val label: String) {
    CLASSIC("Clásica"),
    FOCUS("Enfocada"),
    GUIDED("Guiada")
}

internal data class KalePresentationPlan(
    val mode: KalePresentationMode,
    val spacingDp: Int,
    val revealRuleInitially: Boolean,
    val description: String,
    val automatic: Boolean
)

/**
 * Changes only layout density and the initial availability of help. It never
 * changes font scale, contrast, grading, rewards, stored evidence or difficulty.
 */
internal object KalePresentationPolicy {
    fun plan(
        recommendedStrategy: PedagogicalStrategy,
        choice: KalePresentationChoice = KalePresentationChoice.AUTO
    ): KalePresentationPlan {
        val automatic = choice == KalePresentationChoice.AUTO
        val mode = when (choice) {
            KalePresentationChoice.CLASSIC -> KalePresentationMode.CLASSIC
            KalePresentationChoice.FOCUS -> KalePresentationMode.FOCUS
            KalePresentationChoice.GUIDED -> KalePresentationMode.GUIDED
            KalePresentationChoice.AUTO -> when (recommendedStrategy) {
                PedagogicalStrategy.CARGA_COGNITIVA,
                PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                PedagogicalStrategy.VYGOTSKY_SOCIOCULTURAL -> KalePresentationMode.GUIDED
                PedagogicalStrategy.RECUPERACION_ACTIVA,
                PedagogicalStrategy.REPETICION_ESPACIADA,
                PedagogicalStrategy.METODO_SOCRATICO -> KalePresentationMode.FOCUS
                else -> KalePresentationMode.CLASSIC
            }
        }
        return when (mode) {
            KalePresentationMode.CLASSIC -> KalePresentationPlan(
                mode, 12, false,
                if (automatic) "Distribución clásica recomendada; puedes cambiarla cuando quieras."
                else "Distribución clásica elegida por ti.", automatic
            )
            KalePresentationMode.FOCUS -> KalePresentationPlan(
                mode, 18, false,
                if (automatic) "Más espacio y una idea por vez; la regla aparece cuando la solicitas."
                else "Más espacio y una idea por vez, elegidos por ti.", automatic
            )
            KalePresentationMode.GUIDED -> KalePresentationPlan(
                mode, 16, true,
                if (automatic) "La regla y el ejemplo quedan visibles desde el inicio como apoyo."
                else "La regla y el ejemplo quedan visibles desde el inicio por tu elección.", automatic
            )
        }
    }
}
