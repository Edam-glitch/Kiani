package com.example.data.ai

import com.example.ui.components.OfflineLearningLibrary
import java.text.Normalizer
import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * Exact, deliberately narrow arithmetic tool. Full-string matching avoids
 * answering a different question or interpreting arbitrary student text as code.
 * No model, network, or personal data storage.
 */
internal object LocalArithmeticTutor {
    private val percent = Regex("""(?:cu[aá]nto es\s+)?([0-9]{1,9}(?:[.,][0-9]{1,4})?)\s*%\s+de\s+([0-9]{1,9}(?:[.,][0-9]{1,4})?)""")
    private val binary = Regex("""(?:cu[aá]nto es\s+)?([0-9]{1,9}(?:[.,][0-9]{1,4})?)\s*([+×x*÷/−-])\s*([0-9]{1,9}(?:[.,][0-9]{1,4})?)""")
    private fun number(raw: String) = BigDecimal(raw.replace(',', '.'))
    private fun show(value: BigDecimal) = value.stripTrailingZeros().toPlainString().replace('.', ',')

    fun answer(question: String): String? {
        if (question.length > 100) return null
        val clean = question.trim().lowercase(Locale.ROOT).removePrefix("¿").trimEnd('?', '.', ' ')
        // A dot followed by three digits may be a Colombian thousands separator.
        // Abstain instead of silently reading 1.000 as one.
        if (Regex("""\d\.\d{3}(?!\d)""").containsMatchIn(clean)) return null
        percent.matchEntire(clean)?.let { match ->
            val a = number(match.groupValues[1])
            val b = number(match.groupValues[2])
            val result = a.multiply(b).movePointLeft(2)
            return "El ${show(a)} % de ${show(b)} es **${show(result)}**. Multiplica ${show(b)} por ${show(a)} y divide entre 100. (Cálculo local)"
        }
        binary.matchEntire(clean)?.let { match ->
            val a = number(match.groupValues[1])
            val b = number(match.groupValues[3])
            val op = match.groupValues[2]
            if (op in listOf("÷", "/") && b.signum() == 0) return "No se puede dividir entre cero. (Cálculo local)"
            val exact = when (op) {
                "+" -> a.add(b)
                "-", "−" -> a.subtract(b)
                "×", "x", "*" -> a.multiply(b)
                else -> runCatching { a.divide(b) }.getOrNull()
            }
            val result = exact ?: a.divide(b, MathContext.DECIMAL64)
            val symbol = if (exact == null) "≈" else "="
            return "${show(a)} $op ${show(b)} $symbol **${show(result)}**. (Cálculo local)"
        }
        return null
    }
}

/** The same deterministic educational engine for local guests and signed-in students.
 * No network, authentication, or cloud fallback.
 */
internal object LocalTutorAnswers {
    fun answer(question: String): String? =
        LocalMathTutor.answer(question)
            ?: LocalPercentageTutor.answer(question)
            ?: LocalScienceTutor.answer(question)
            ?: LocalArithmeticTutor.answer(question)
            ?: LocalCurriculumTutor.answer(question)
            ?: KianiKnowledgeBase.answer(question)
            ?: LocalConceptTutor.answer(question)
}

/** Route exact local tools before any generative transport, with no silent paid fallback. */
internal class HybridLearningGateway(
    private val delegate: LearningTextGateway,
    private val local: LearningTextGateway? = null,
    private val certifiedLocalTasks: Set<String> = emptySet(),
    private val experimentalTutor: ExperimentalLocalTutor? = null,
    private val localReady: () -> Boolean = { false }
) : LearningTextGateway {
    // Certification is per operation, never inferred from parameter count or RAM.
    // Do not repeat a failed generation on a remote transport: explicit retry is required.
    private fun route(task: String): LearningTextGateway =
        if (local != null && task in certifiedLocalTasks && localReady()) local else delegate

    override suspend fun complete(task: String, prompt: String, json: Boolean): String =
        route(task).complete(task, prompt, json)

    override fun tutor(system: String, history: List<LearningTextGateway.Message>, question: String): Flow<String> =
        tutorForStudent(system, history, question, null, null)

    internal fun tutorForStudent(system: String, history: List<LearningTextGateway.Message>, question: String, age: Long?, subject: String?): Flow<String> = flow {
        val localAnswer = LocalTutorAnswers.answer(question) ?: LocalTutorConversation.answer(question,history.filter { it.role == "user" }.map { it.text })
        if (localAnswer != null) emit(localAnswer)
        else if (age == null || age < 18) {
            // No generative fallback for minors or unknown age, even with a configured endpoint.
            emit("Todavía no tengo una respuesta local para esta consulta. Prueba un concepto concreto o consulta la biblioteca. No se enviará a internet.")
        } else if (experimentalTutor?.shouldUseLocal() == true) {
            emitAll(experimentalTutor.answer(age, subject, history, question))
        } else {
            val references = KianiKnowledgeBase.retrievalContext(question)
            val groundedSystem = if (references.isBlank()) system else
                system + "\nMaterial educativo original de Kiani en revisión. Úsalo solo si es pertinente; no inventes citas ni lo presentes como validación docente.\n" + references
            emitAll(route("tutor_chat").tutor(groundedSystem, history, question))
        }
    }
}

/** Reuse original packaged educational material; answer only unambiguous topic lookups. */
internal object LocalCurriculumTutor {
    private val aliases = mapOf(
        "fracciones equivalentes" to "fractions",
        "idea principal" to "main-idea",
        "la idea principal" to "main-idea",
        "energia en un ecosistema" to "ecosystem",
        "presupuesto" to "budget",
        "organiza tu presupuesto" to "budget",
        "porcentajes" to "percent",
        "descuentos y porcentajes" to "percent",
        "prueba una idea de negocio" to "business",
        "cuida el agua" to "water",
        "proporciones en una receta" to "recipe",
        "comprueba antes de compartir" to "sources"
    )
    fun resolve(question: String): OfflineLearningLibrary.Lesson? {
        if (question.length > 120) return null
        val normalized = Normalizer.normalize(question.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("""\p{M}+"""), "").trim().removePrefix("¿").trimEnd('?', '.', ' ')
            .replace(Regex("""\s+"""), " ")
        val topic = normalized.replaceFirst(Regex("""^(?:que (?:es|son) |explicame |explica |hablame de )"""), "")
        val id = aliases[topic] ?: OfflineLearningLibrary.cards.firstOrNull { card ->
            val title = Normalizer.normalize(card.title.lowercase(Locale.ROOT), Normalizer.Form.NFD)
                .replace(Regex("""\p{M}+"""), "")
            title == topic
        }?.id ?: return null
        return OfflineLearningLibrary.open(id)
    }
    fun answer(question: String): String? {
        val lesson = resolve(question) ?: return null
        return "**${lesson.card.title}**\n\n${lesson.intro}\n\nEjemplo: ${lesson.example}\n\nFuente: Biblioteca local de Kiani, v${OfflineLearningLibrary.VERSION}."
    }
}
