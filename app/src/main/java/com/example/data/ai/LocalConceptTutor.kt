package com.example.data.ai

import java.text.Normalizer
import java.util.Locale

/**
 * Deterministic two-concept tutor. No model or network. Only reviewed-in-code
 * connections are expressed; unknown relationships are delegated to the normal route.
 * The educational material still requires external educator review.
 */
internal object LocalConceptTutor {
    private enum class Intent { EXPLAIN, COMPARE, RELATE }

    private data class Connection(val relation: String, val difference: String, val exercise: String)
    private fun key(a: String, b: String) = listOf(a, b).sorted().joinToString("|")
    private val connections = mapOf(
        key("math-derivative", "uni-integral") to Connection(
            "El teorema fundamental del cálculo relaciona derivación e integración bajo condiciones apropiadas. Integrar una derivada continua en un intervalo recupera el cambio de la función entre sus extremos.",
            "La derivada mide cambio instantáneo; la integral definida acumula cantidades a lo largo de un intervalo.",
            "Si f(x) = x², ¿qué cambio de f obtienes entre x = 1 y x = 3?"),
        key("science-cell", "school-mitosis") to Connection(
            "La mitosis distribuye cromosomas duplicados durante la división del núcleo de muchas células eucariotas.",
            "La célula es una unidad estructural y funcional; la mitosis es un proceso que ocurre en ciertas células.",
            "¿Por qué es importante distribuir los cromosomas antes de que se separen dos células hijas?"),
        key("science-cell", "science-photosynthesis") to Connection(
            "La fotosíntesis es un proceso que realizan ciertos organismos y células. En las células de plantas fotosintéticas, gran parte del proceso ocurre en los cloroplastos.",
            "La célula es la unidad de organización de los seres vivos; la fotosíntesis es un proceso de transformación de energía que no todas las células realizan.",
            "¿Por qué no todas las células de un ser vivo necesitan realizar fotosíntesis?"),
        key("school-atom", "science-mole") to Connection(
            "El mol permite expresar cantidades de entidades microscópicas, como átomos, mediante un número definido de entidades.",
            "Un átomo es una entidad física; el mol es una unidad de cantidad de sustancia.",
            "¿Qué entidades estás contando si dices un mol de átomos de carbono?"),
        key("uni-correlation", "pro-stats-regression") to Connection(
            "La correlación y la regresión pueden ayudar a estudiar asociaciones entre variables. Ninguna demuestra por sí sola una relación causal.",
            "La correlación cuantifica una asociación según una medida elegida; la regresión modela una variable de respuesta a partir de predictores.",
            "Si horas de estudio y notas se asocian, ¿qué otros factores podrían explicar la relación?"),
        key("law-norm", "pro-law-precedent") to Connection(
            "Una decisión judicial anterior puede ser relevante para interpretar o aplicar normas jurídicas, de acuerdo con las reglas del sistema jurídico.",
            "La norma establece consecuencias, deberes o facultades; el precedente es una decisión anterior cuya relevancia y fuerza dependen del ordenamiento.",
            "Al analizar una sentencia, ¿qué diferencia hay entre la norma que cita y la razón de su decisión?"),
        key("practical-costs", "life-business") to Connection(
            "En un modelo simple de punto de equilibrio, la contribución por unidad cubre los costos fijos. Los costos variables por unidad afectan esa contribución.",
            "La clasificación de costos describe cómo se comportan los gastos; el punto de equilibrio estima el nivel de ventas en el que ingresos y costos se igualan.",
            "Si el costo variable por unidad aumenta y el precio no cambia, ¿qué ocurre con la contribución por unidad?"),
        key("school-ratio", "practical-recipe-scale") to Connection(
            "El escalado proporcional de los ingredientes es una aplicación de la proporcionalidad directa.",
            "La proporcionalidad directa es una relación matemática general; escalar recetas es una aplicación concreta que no implica escalar igual los tiempos de cocción.",
            "Si duplicas las porciones, ¿qué ocurre con la cantidad de harina si mantienes la proporción?")
    )

    private val prefixes = listOf(
        Intent.COMPARE to Regex("""^(?:cual es la diferencia entre|cuales son las diferencias entre|diferencia entre|diferencias entre|compara) """),
        Intent.RELATE to Regex("""^(?:como se relacionan|que relacion hay entre|cual es la relacion entre|relacion entre) """),
        Intent.EXPLAIN to Regex("""^(?:que son|que es|explicame|explica|hablame de) """)
    )
    private val separator = Regex(""" (?:y|con) """)
    private val marks = Regex("""\p{M}+""")
    private val punctuation = Regex("""[^\p{L}\p{N}]+""")

    fun answer(question: String): String? {
        if (question.length !in 1..220) return null
        val clean = Normalizer.normalize(question.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(marks, "").replace(punctuation, " ").trim()
        val (intent, prefix) = prefixes.firstOrNull { it.second.containsMatchIn(clean) } ?: return null
        val body = clean.replaceFirst(prefix, "")
        // Try every possible separator because concept names themselves may contain "y".
        // Never accept an incomplete operand, multiple valid parses or a repeated concept.
        val pairs = separator.findAll(body).mapNotNull { match ->
            val a = KianiKnowledgeBase.exact(body.substring(0, match.range.first)) ?: return@mapNotNull null
            val b = KianiKnowledgeBase.exact(body.substring(match.range.last + 1)) ?: return@mapNotNull null
            if (a.id == b.id) null else a to b
        }.distinctBy { key(it.first.id, it.second.id) }.toList()
        val (a, b) = pairs.singleOrNull() ?: return null
        val connection = connections[key(a.id, b.id)]
        if (intent != Intent.EXPLAIN && connection == null) return null

        return buildString {
            append("**").append(a.title).append("**\n").append(a.explanation)
            append("\n\n**").append(b.title).append("**\n").append(b.explanation)
            if (connection != null) {
                if (intent == Intent.COMPARE) {
                    append("\n\n**Diferencia:** ").append(connection.difference)
                    append("\n\n**Relación:** ").append(connection.relation)
                } else {
                    append("\n\n**Relación:** ").append(connection.relation)
                    append("\n\n**Diferencia:** ").append(connection.difference)
                }
                append("\n\n**Para practicar:** ").append(connection.exercise)
            } else {
                append("\n\n**Ejemplos:**\n- ").append(a.example).append("\n- ").append(b.example)
            }
            append("\n\nFuentes: ").append(a.source).append("; ").append(b.source).append(".")
        }
    }
}
