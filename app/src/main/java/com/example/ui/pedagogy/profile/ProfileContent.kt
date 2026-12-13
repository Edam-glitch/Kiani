package com.example.ui.pedagogy.profile

import com.example.domain.pedagogy.profile.ChallengeBank
import com.example.domain.pedagogy.profile.Dimension
import com.example.domain.pedagogy.profile.Habit
import com.example.domain.pedagogy.profile.Preference
import com.example.domain.pedagogy.profile.ProfileCheckpoint
import com.example.domain.pedagogy.profile.ProfileEngine
import com.example.domain.pedagogy.profile.Prompt
import com.example.domain.pedagogy.profile.Signal
import com.example.domain.pedagogy.profile.Skill
import java.util.Collections

private fun <T> List<T>.snapshot(): List<T> = Collections.unmodifiableList(toList())

data class Option(val id: Int, val text: String)

data class ActivityCard(
    val id: String,
    val step: Int,
    val topic: String,
    val text: String,
    val options: List<Option>,
    val instruction: String,
    val multiple: Boolean,
    val tiles: List<String>
) {
    val spokenText get() = listOf(topic, text, instruction,
        options.mapIndexed { i, option -> "Opción ${i + 1}. ${option.text}" }.joinToString(". ")
    ).joinToString(". ")
}

// Display edition E1. Never change the P1 answer indices stored by the engine.
private val displayOffsets = mapOf(
    "DATA-2-0" to 1, "PATTERN-1-0" to 3, "PATTERN-2-0" to 3,
    "APPLICATION-0-0" to 3, "SITUATION-0-1" to 3, "SITUATION-3-1" to 2
)

private val wording = mapOf(
    "READING-0-0" to "Empezó a llover y Lina tapó el canasto. ¿Qué pasó primero?",
    "READING-4-1" to "Las hipótesis A y B predicen que la temperatura bajará al retirar la cubierta. En el ensayo se retiró y la temperatura bajó. ¿Qué se puede concluir?",
    "LOGIC-4-1" to "Una red tiene cuatro estaciones. La regla dice que al menos una opera cada día. ¿Qué registro basta para refutarla?",
    "MATH-1-1" to "Se reparten 35 semillas por igual en 5 materas o macetas. ¿Cuántas van en cada una?",
    "DATA-2-0" to "Llegaron a tiempo 8 de 10 buses de la ruta A y 15 de 20 de la B. ¿En cuál fue mayor la proporción de buses puntuales?",
    "DATA-3-2" to "Páginas leídas en cinco días, de menor a mayor, 2, 4, 6, 7 y 20. ¿Cuál es la mediana?",
    "PATTERN-4-2" to "Al final de cada semana quedan dos tercios del inventario y luego llegan 9 unidades. ¿Qué cantidad inicial permanece constante tras ambos cambios?",
    "APPLICATION-0-2" to "En la plaza hay dos filas. La fila uno es para frutas y la dos para verduras. ¿Cuál eliges para comprar una manzana?",
    "SITUATION-0-2" to "Hay 9 plantas y solo 6 materas o macetas. Cada planta necesita una. ¿Cuántas materas faltan?",
    "SITUATION-2-0" to "Van 26 personas a la feria. Cada bus tiene 8 puestos para pasajeros. ¿Cuántos buses se necesitan como mínimo para salir todos al mismo tiempo?",
    "SITUATION-3-2" to "Necesitas 10 fotos de un solo local. A cobra 900 pesos por foto. B cobra 700 por foto y 3.000 por el pedido. ¿Cuál es el menor costo total?"
)

// More plausible alternatives, with no new interpretation of the correct choice.
private val distractors = mapOf(
    "DATA-4-0" to mapOf(1 to "La falta de una tercera modalidad", 2 to "El orden de presentación de las notas",
        3 to "La decisión de comparar tasas de aprobación"),
    "DATA-4-1" to mapOf(0 to "Se incluyeron lectores de varios géneros",
        1 to "La encuesta acepta opiniones diferentes", 3 to "Los usuarios leen con distinta frecuencia"),
    "DATA-4-2" to mapOf(0 to "No se anotó el destino de cada viaje",
        2 to "Los conteos no separan autos y buses", 3 to "No se registró la ocupación de cada vehículo")
)

internal fun present(prompt: Prompt, step: Int): ActivityCard {
    val objective = prompt.dimension == Dimension.CHALLENGE
    val item = if (objective) prompt.id.split('-').takeLast(3).joinToString("-") else ""
    val topic = when (prompt.dimension) {
        Dimension.PREFERENCE -> if (step == 0) "Tus preferencias" else "Cómo participas"
        Dimension.HABIT -> if (step == 3) "Tus hábitos" else "Cuando algo cuesta"
        Dimension.CHALLENGE -> when (Skill.valueOf(item.substringBefore('-'))) {
            Skill.READING -> "Lee y descubre"
            Skill.MATH -> "Entre números"
            Skill.LOGIC -> "Piensa y conecta"
            Skill.DATA -> "Explora los datos"
            Skill.PATTERN -> "Sigue el patrón"
            Skill.APPLICATION -> "Ponlo en práctica"
            Skill.SITUATION -> "Un reto cotidiano"
        }
    }
    val offset = displayOffsets[item] ?: 0
    val options = prompt.options.indices.map { position ->
        val index = (position + offset) % prompt.options.size
        Option(index, distractors[item]?.get(index) ?: prompt.options[index])
    }
    val tiles = if (item == "DATA-3-2") listOf("2", "4", "6", "7", "20") else prompt.visualSequence
    return ActivityCard(prompt.id, step, topic, wording[item] ?: prompt.text, options.snapshot(),
        if (objective) "Elige una opción o pasa." else "Puedes marcar varias opciones o pasar.",
        !objective, tiles.snapshot())
}

data class ReportSection(val title: String, val lines: List<String>)
data class StudyIdea(val activity: String, val reason: String, val source: String)
data class WorkedExample(val question: String, val explanation: String, val solution: String)
data class StudentReport(
    val summary: String,
    val sections: List<ReportSection>,
    val ideas: List<StudyIdea>,
    val practice: List<WorkedExample>,
    val changes: List<String>?,
    val canRepeat: Boolean
)

private fun changes(old: ProfileCheckpoint, new: ProfileCheckpoint): List<String> {
    val comparison = ProfileEngine.compare(old, new)
    val lines = mutableListOf<String>()
    for (pair in comparison.tasks) {
        val a = pair.earlier.correct == true
        val b = pair.later.correct == true
        val text = when {
            a && b -> "Resolviste los dos ejemplos."
            b -> "Esta vez resolviste el ejemplo."
            a -> "Resolviste el ejemplo anterior. Podemos practicar este."
            else -> "Podemos probar otra forma de practicar."
        }
        lines += "${pair.skill.label.replaceFirstChar { it.uppercase() }}. $text"
    }
    fun <T> describe(a: Set<T>, b: Set<T>, label: (T) -> String) {
        lines += "Antes elegiste «${a.joinToString(", ", transform = label)}». Ahora elegiste «${b.joinToString(", ", transform = label)}»."
    }
    comparison.preferences.forEach { describe(it.earlier, it.later, Preference::description) }
    comparison.habits.forEach { describe(it.earlier, it.later, Habit::description) }
    return lines.ifEmpty { listOf("Aún no hay cambios que podamos comparar con estos ejemplos.") }.snapshot()
}

internal fun report(completed: ProfileCheckpoint, old: ProfileCheckpoint?): StudentReport {
    val result = ProfileEngine.resume(completed)
    require(result.next == null)
    val p = result.profile
    val sections = mutableListOf<ReportSection>()
    fun section(title: String, lines: List<String>, fallback: String) {
        sections += ReportSection(title, lines.ifEmpty { listOf(fallback) }.snapshot())
    }
    section("Lo que prefieres", p.preferences.keys.map { it.description }, "Puedes contarme tus preferencias cuando quieras.")
    section("Conocimientos previos", p.demonstrated.map {
        if (p.signals[it.skill] == Signal.MIXED)
            "Resolviste uno de dos ejemplos sobre ${it.concept}. Podemos probar otro."
        else "Resolviste un ejemplo sobre ${it.concept}."
    },
        "Todavía podemos explorar qué conocimientos traes.")
    section("Comprensión y desempeño", p.signals.mapNotNull { (skill, signal) ->
        val line = when (signal) {
            Signal.FIRST_SUCCESS -> "Resolviste el ejemplo."
            Signal.TRY_WITH_HELP -> "Podemos probar con una pista."
            Signal.REPEATED_DIFFICULTY -> "Practiquemos paso a paso con apoyo."
            Signal.MIXED -> "Los dos ejemplos dieron resultados distintos."
            Signal.UNSEEN -> return@mapNotNull null
        }
        "${skill.label.replaceFirstChar { it.uppercase() }}. $line"
    }, "Aún no hay retos respondidos.")
    val reflection = setOf(Habit.NOTICE, Habit.CHECK, Habit.HELP, Habit.PERSIST)
    section("Hábitos de estudio", p.habits.keys.filterNot { it in reflection }.map { it.description },
        "Podemos explorar cómo organizas tu estudio y tu repaso.")
    section("Cómo revisas y pides apoyo", p.habits.keys.filter { it in reflection }.map { it.description },
        "Podemos explorar cómo reconoces una duda y qué haces después.")
    val gaps = p.unassessed.map { "Queda por explorar la habilidad de ${it.label}." } +
        p.signals.filterValues { it == Signal.MIXED }.keys.map { "Necesitamos otro ejemplo de ${it.label}." }
    section("Lo que falta explorar", gaps, "Una actividad por tema es una primera pista. Aún falta probar qué recuerdas otro día.")
    val ideas = (p.highlights + p.suggestions).distinct().map {
        val label = if (it.evidenceSteps.size == 1) "Actividad " else "Actividades "
        StudyIdea(it.activity, it.reason, label + it.evidenceSteps.sorted().joinToString(", ") { n -> (n + 1).toString() })
    }
    // Only reveal a worked example after explicit confirmation, never during a retry.
    val examples = (p.toPractice + p.demonstrated).map { observation ->
        val prefix = completed.copy(responses = completed.responses.take(observation.step))
        val question = present(requireNotNull(ProfileEngine.resume(prefix).next), observation.step)
        WorkedExample(question.text, requireNotNull(observation.explanation), ChallengeBank.solution(observation))
    }
    val summary = when {
        p.demonstrated.isNotEmpty() && p.demonstrated.all { p.signals[it.skill] == Signal.MIXED } ->
            "En ${p.demonstrated.first().skill.label} resolviste uno de dos ejemplos. Podemos repasarlos juntos."
        p.demonstrated.isNotEmpty() -> "Resolviste un reto de ${p.demonstrated.first().skill.label}. ¡Probemos otro ejemplo cuando quieras!"
        p.toPractice.isNotEmpty() -> "Vamos paso a paso. Te acompañaré a practicar ${p.toPractice.first().skill.label}."
        p.preferences.isNotEmpty() -> "Gracias por contarme qué te interesa. Podemos explorar más cuando quieras."
        else -> "Gracias por compartir cómo estudias. Podemos explorar otras actividades cuando quieras."
    }
    return StudentReport(summary, sections.snapshot(), ideas.snapshot(), examples.snapshot(), old?.let { changes(it, completed) },
        completed.attempt < Int.MAX_VALUE)
}
