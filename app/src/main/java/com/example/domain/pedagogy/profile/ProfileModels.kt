package com.example.domain.pedagogy.profile

import com.example.domain.pedagogy.PedagogicalStrategy

enum class Skill(val label: String) {
    READING("comprensión lectora"), MATH("matemáticas"), LOGIC("razonamiento lógico"),
    DATA("interpretación de datos"), PATTERN("patrones"), APPLICATION("aplicación de reglas"),
    SITUATION("solución de situaciones")
}

enum class Preference(val description: String) {
    VISUAL("Ver un dibujo o un mapa"),
    READING("Leer a mi ritmo"),
    AUDIO("Escuchar una explicación"),
    EXAMPLE("Seguir un ejemplo práctico"),
    STORY("Seguir una historia en viñetas o manga"),
    EXPLORE("Buscar pistas"),
    EXPERIMENT("Hacer una prueba y ver qué pasa"),
    PROBLEM("Resolver un problema"),
    TOGETHER("Conversar y trabajar en equipo"),
    AUTONOMY("Elegir mi propio camino")
}

enum class Habit(val description: String) {
    PLAN("Decido por dónde empezar"),
    REVIEW("Vuelvo al tema otro día"),
    CHECK("Compruebo mi respuesta"),
    STRATEGY("Explico la idea sin mirar los apuntes"),
    NOTICE("Señalo el paso que me causa dudas"),
    HELP("Pido una pista"),
    PERSIST("Descanso y lo intento de nuevo")
}

enum class Format { CHOICE, STORY, VISUAL, READING, LOGIC, AUDIO, VIDEO, MANGA }

// A future renderer must verify local resources and rights before binding a reference.
data class LocalResource(val assetId: String, val version: Int, val accessibleText: String) {
    init {
        require(assetId.matches(Regex("[A-Za-z0-9_-]{1,64}")) && version > 0 && accessibleText.isNotBlank())
    }
}

enum class Dimension { PREFERENCE, HABIT, CHALLENGE }

/** No answer key or personal information goes to the renderer. Empty selection means skip. */
data class Prompt(
    val id: String,
    val dimension: Dimension,
    val format: Format,
    val text: String,
    val options: List<String>,
    val maxSelections: Int,
    val resource: LocalResource? = null,
    // Optional tiles in reading order. The question always includes the equivalent text.
    val visualSequence: List<String> = emptyList()
) {
    val instruction: String get() = when (dimension) {
        Dimension.CHALLENGE -> "Elige una respuesta o pasa. Puedes tomarte el tiempo que necesites."
        else -> "Marca las que quieras o pasa. Aquí no hay respuestas correctas."
    }
}

/** Transport only. Indices refer to the displayed order in this version. */
data class Response(val step: Int, val promptId: String, val selections: List<Int>)

data class ProfileCheckpoint(
    val grade: String,
    val attempt: Int = 0,
    val responses: List<Response> = emptyList(),
    val version: Int = 1
)

enum class Stage { IN_PROGRESS, COVERED, LIMIT }

data class Observation(
    val step: Int,
    val itemId: String,
    val skill: Skill,
    val difficulty: Int,
    val concept: String,
    val correct: Boolean?,
    val explanation: String?
)

enum class Signal { UNSEEN, FIRST_SUCCESS, TRY_WITH_HELP, MIXED, REPEATED_DIFFICULTY }

data class Suggestion(
    val methods: Set<PedagogicalStrategy>,
    val evidenceSteps: Set<Int>,
    val reason: String,
    val activity: String
)

data class EducationalProfile(
    val grade: String,
    val attempt: Int,
    val stage: Stage,
    val preferences: Map<Preference, Int>,
    val habits: Map<Habit, Int>,
    val observations: List<Observation>,
    val suggestions: List<Suggestion>
) {
    val signals = Skill.entries.associateWith { skill ->
        val outcomes = observations.filter { it.skill == skill }.mapNotNull { it.correct }
        when {
            outcomes.isEmpty() -> Signal.UNSEEN
            outcomes.all { it } -> Signal.FIRST_SUCCESS
            outcomes.any { it } -> Signal.MIXED
            outcomes.size > 1 -> Signal.REPEATED_DIFFICULTY
            else -> Signal.TRY_WITH_HELP
        }
    }
    /** Evidence of a successful attempt, never a claim of mastery. */
    val priorKnowledge get() = demonstrated.associate { it.concept to it.step }
    val unassessed get() = signals.filterValues { it == Signal.UNSEEN }.keys
    val demonstrated get() = observations.filter { it.correct == true }
    val toPractice get() = observations.filter { it.correct == false }
    /** Compact result card. Detailed evidence remains available for later review. */
    val highlights: List<Suggestion> get() {
        val needs = toPractice.map { it.step }.toSet()
        val reports = preferences.values + habits.values
        return listOfNotNull(
            suggestions.firstOrNull { it.evidenceSteps.any(needs::contains) &&
                PedagogicalStrategy.REPETICION_ESPACIADA !in it.methods },
            suggestions.firstOrNull { PedagogicalStrategy.REPETICION_ESPACIADA in it.methods },
            suggestions.firstOrNull { it.evidenceSteps.any(reports::contains) },
            suggestions.firstOrNull { it.evidenceSteps.any { step -> demonstrated.any { it.step == step } } &&
                PedagogicalStrategy.REPETICION_ESPACIADA !in it.methods }
        ).distinct().take(3)
    }
    val summary: String get() = when {
        demonstrated.isNotEmpty() ->
            "Ya resolviste un reto sobre ${demonstrated.first().concept}. Probemos otra situación cuando quieras."
        toPractice.isNotEmpty() ->
            "Podemos practicar ${toPractice.first().concept} con una pista y luego probar de nuevo."
        else -> "Vamos a tu ritmo. Todavía podemos explorar qué te ayuda a aprender."
    }
}

data class ProfileState(val next: Prompt?, val profile: EducationalProfile)

data class SkillComparison(val skill: Skill, val earlier: Observation, val later: Observation)

/** Compare self-reports only when a learner made selections in both corresponding prompts. */
data class ReportChange<T>(val step: Int, val earlier: Set<T>, val later: Set<T>)

data class ProfileChanges(
    val tasks: List<SkillComparison>,
    val preferences: List<ReportChange<Preference>>,
    val habits: List<ReportChange<Habit>>
)
