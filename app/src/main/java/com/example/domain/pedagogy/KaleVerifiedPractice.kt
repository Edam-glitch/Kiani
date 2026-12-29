package com.example.domain.pedagogy

import com.example.data.model.LearningApproach
import com.example.data.model.StudentProfile
import com.example.domain.pedagogy.profile.LessonBrief
import com.example.domain.pedagogy.profile.Recommendations
import com.example.domain.pedagogy.profile.Signal
import com.example.domain.pedagogy.profile.Skill
import java.text.Normalizer
import java.util.Locale

/**
 * KALE's verified-content entry. It reuses the existing native catalog and
 * teacher; nothing is generated, sent to a provider or counted as a grade.
 */
internal data class KaleVerifiedRecommendation(
    val strategy: PedagogicalStrategy,
    val attemptCount: Int,
    val preferredMedia: KaleMediaMode? = null
) {
    val usedVerifiedEvidence: Boolean get() = attemptCount > 0

    val notice: String? get() = when (attemptCount) {
        0 -> null
        1 -> when (strategy) {
            PedagogicalStrategy.APRENDIZAJE_DOMINIO ->
                "Por tu resultado verificado anterior, Mochi sugiere reforzar la base paso a paso. Puedes cambiar el método."
            PedagogicalStrategy.RECUPERACION_ACTIVA ->
                "Por tu resultado verificado anterior, Mochi sugiere recordar lo aprendido sin mirar los apuntes. Puedes cambiar el método."
            PedagogicalStrategy.REPETICION_ESPACIADA ->
                "Acertaste todo en la práctica anterior. Mochi sugiere espaciar los repasos. Puedes cambiar el método."
            else -> "Mochi adaptó esta práctica con tu resultado verificado anterior. Puedes cambiar el método."
        }
        else -> "Mochi usó tus últimos $attemptCount resultados verificados de este tema para sugerir el método. Puedes cambiarlo."
    }
}

internal object KaleVerifiedPractice {
    private fun normalized(value: String): String =
        Normalizer.normalize(value.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("\\s+"), " ")

    private val titles = mapOf(
        PracticeCourse.PERCENTAGE to setOf("porcentaje", "porcentajes", "porcentajes y descuentos"),
        PracticeCourse.EQUATIONS to setOf("ecuaciones lineales", "ecuaciones de primer grado"),
        PracticeCourse.READING to setOf("comprension lectora", "inferencias de lectura"),
        PracticeCourse.WATER to setOf("ciclo del agua", "el ciclo del agua", "ciclo hidrologico"),
        PracticeCourse.BUDGET to setOf("presupuesto personal", "presupuesto mensual"),
        PracticeCourse.SAVINGS to setOf("ahorro con una meta", "plan de ahorro"),
        PracticeCourse.DIGITAL_SAFETY to setOf("seguridad digital", "proteccion de cuentas"),
        PracticeCourse.CITIZENSHIP to setOf("ciudadania y convivencia", "derechos y deberes"),
        PracticeCourse.FIRST_AID to setOf("primeros auxilios", "respuesta segura a emergencias"),
        PracticeCourse.PROBLEM_SOLVING to setOf("resolucion de problemas cotidianos", "solucion de problemas")
    )
    private val subjects = mapOf(
        PracticeCourse.PERCENTAGE to setOf("matematicas", "matematica", "aritmetica"),
        PracticeCourse.EQUATIONS to setOf("matematicas", "matematica", "algebra"),
        PracticeCourse.READING to setOf("lengua castellana", "espanol", "castellano", "lenguaje"),
        PracticeCourse.WATER to setOf("ciencias naturales", "ciencias", "biologia"),
        PracticeCourse.BUDGET to setOf("finanzas para la vida", "finanzas", "economia"),
        PracticeCourse.SAVINGS to setOf("finanzas para la vida", "finanzas", "economia"),
        PracticeCourse.DIGITAL_SAFETY to setOf("conocimientos para la vida", "seguridad digital", "tecnologia"),
        PracticeCourse.CITIZENSHIP to setOf("conocimientos para la vida", "ciudadania", "ciencias sociales"),
        PracticeCourse.FIRST_AID to setOf("conocimientos para la vida", "primeros auxilios", "salud"),
        PracticeCourse.PROBLEM_SOLVING to setOf("conocimientos para la vida", "habilidades cotidianas", "orientacion")
    )

    /** Strict whitelist: no arbitrary topics masquerading as verified lessons. */
    fun courseForTopic(title: String, subject: String): PracticeCourse? {
        val name = normalized(title)
        val area = normalized(subject)
        return PracticeCourse.entries.firstOrNull {
            name in titles.getValue(it) && area in subjects.getValue(it)
        }
    }

    private fun knownStrategy(raw: String?): PedagogicalStrategy? {
        val key = raw?.trim() ?: return null
        return PedagogicalStrategy.entries.firstOrNull { it.key.equals(key, true) }
            ?: LearningApproach.entries.firstOrNull { it.key.equals(key, true) }
                ?.let { PedagogicalStrategy.fromKey(it.key) }
    }

    fun forConfirmedProfile(
        course: PracticeCourse,
        ownerId: String,
        evaluations: List<KaleVerifiedEvidenceSnapshot>,
        advice: KaleProfileAdvice?
    ) = recommendationFromVerifiedEvidence(
        course, ownerId, evaluations, advice?.strategy ?: PedagogicalStrategy.CONSTRUCTIVISMO
    ).copy(preferredMedia = advice?.media)

    /**
     * Uses the existing synchronized profile projection only after test completion.
     * A chosen format is an invitation to try a method, never an ability label.
     */
    fun recommendation(course: PracticeCourse, profile: StudentProfile): PedagogicalStrategy {
        if (!profile.testCompleted) return PedagogicalStrategy.CONSTRUCTIVISMO
        val area = normalized(course.subject)
        val strategies = profile.subjectStrategyMap.entries
        return strategies.firstNotNullOfOrNull {
            if (normalized(it.key) == area) knownStrategy(it.value) else null
        } ?: strategies.firstNotNullOfOrNull {
            if (normalized(it.key) in subjects.getValue(course)) knownStrategy(it.value) else null
        }
            ?: knownStrategy(profile.primaryApproach) ?: PedagogicalStrategy.CONSTRUCTIVISMO
    }

    /**
     * Applies up to five recent immutable results of this reviewed course.
     * The caller supplies records in newest-first order. Invalid, foreign or ordinary
     * lesson evaluations are ignored. Response time is deliberately absent, and the
     * rolling window is only a temporary route suggestion, never an ability label.
     */
    fun recommendationFromVerifiedEvidence(
        course: PracticeCourse,
        ownerId: String,
        evaluations: List<KaleVerifiedEvidenceSnapshot>,
        fallback: PedagogicalStrategy
    ): KaleVerifiedRecommendation {
        val recent = evaluations.asSequence().filter {
            it.validFor(ownerId) && it.topicId == "verified_${course.id}"
        }.take(5).toList()
        if (recent.isEmpty()) return KaleVerifiedRecommendation(fallback, 0)
        val latest = recent.first()
        val correct = recent.sumOf { it.correct }
        val total = recent.sumOf { it.total }
        val strategy = when {
            latest.correct == latest.total && correct * 5 >= total * 4 ->
                PedagogicalStrategy.REPETICION_ESPACIADA
            correct * 2 >= total -> PedagogicalStrategy.RECUPERACION_ACTIVA
            else -> PedagogicalStrategy.APRENDIZAJE_DOMINIO
        }
        return KaleVerifiedRecommendation(strategy, recent.size)
    }

    fun focusForCourse(course: PracticeCourse): Skill = when (course) {
        PracticeCourse.PERCENTAGE, PracticeCourse.EQUATIONS -> Skill.MATH
        PracticeCourse.READING -> Skill.READING
        // P1 situation tasks cover planning, shortfalls and cost comparisons.
        PracticeCourse.BUDGET, PracticeCourse.SAVINGS, PracticeCourse.PROBLEM_SOLVING -> Skill.SITUATION
        PracticeCourse.WATER, PracticeCourse.DIGITAL_SAFETY,
        PracticeCourse.CITIZENSHIP, PracticeCourse.FIRST_AID -> Skill.APPLICATION
    }

    /** A freshly authorized P1 LessonBrief; never retain or transfer the projection. */
    fun recommendation(course: PracticeCourse, brief: LessonBrief): PedagogicalStrategy? {
        val focus = focusForCourse(course)
        if (brief.focus != focus) return null
        val scoped = brief.observations.filter { it.skill == focus }
        if (brief.signal == Signal.UNSEEN || scoped.isEmpty()) return null
        // P1 exports one-based activity numbers. Do not count a replay twice
        // or use ambiguous evidence to pick a learning route.
        val activities = scoped.map { it.activity }.toSet()
        if (activities.any { it < 1 } || activities.size != scoped.size) return null
        if (brief.signal == Signal.REPEATED_DIFFICULTY && scoped.count { !it.resolved } >= 2)
            return PedagogicalStrategy.APRENDIZAJE_DOMINIO
        // Only methods traceable to the current skill's observations survive.
        val candidates = brief.practice.filter { it.sources.isNotEmpty() && activities.containsAll(it.sources) }
            .flatMap { it.methods }.toSet()
        // Preferences only break ties between routes supported by the same skill.
        val preferred = brief.preferences.map { Recommendations.preferenceRoute(it).first }
            .distinct().filter { it in candidates }.singleOrNull()
        return preferred ?: candidates.minByOrNull { it.ordinal }
    }
}
