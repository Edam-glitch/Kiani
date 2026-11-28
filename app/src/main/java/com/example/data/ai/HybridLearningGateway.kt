package com.example.data.ai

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

/** Route exact local tools before any generative transport, with no silent paid fallback. */
internal class HybridLearningGateway(private val delegate: LearningTextGateway) : LearningTextGateway {
    override suspend fun complete(task: String, prompt: String, json: Boolean): String =
        delegate.complete(task, prompt, json)

    override fun tutor(system: String, history: List<LearningTextGateway.Message>, question: String): Flow<String> = flow {
        val localAnswer = LocalArithmeticTutor.answer(question)
        if (localAnswer != null) emit(localAnswer)
        else emitAll(delegate.tutor(system, history, question))
    }
}
