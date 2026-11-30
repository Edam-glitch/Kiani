package com.example.data.ai

import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale

/** Deterministic percentage calculations, with full-string matches only. */
internal object LocalPercentageTutor {
    private const val NUMBER = """[0-9]{1,9}(?:[.,][0-9]{1,4})?"""
    private val discount = Regex("""(?:precio final con )?descuento (?:del? )?($NUMBER)\s*%\s+(?:sobre|de|en)\s+($NUMBER)""")
    private val increase = Regex("""(?:precio final con )?(?:aumento|incremento) (?:del? )?($NUMBER)\s*%\s+(?:sobre|de|en)\s+($NUMBER)""")
    private val proportion = Regex("""qu[eé] porcentaje (?:es|representa) ($NUMBER)\s+de\s+($NUMBER)""")
    private val change = Regex("""(?:cambio|variaci[oó]n) porcentual de ($NUMBER) a ($NUMBER)""")
    private val ambiguous = Regex("""\d\.\d{3}(?!\d)""")
    private fun number(raw: String) = BigDecimal(raw.replace(',', '.'))
    private fun show(n: BigDecimal) = n.stripTrailingZeros().toPlainString().replace('.', ',')

    private fun ratio(numerator: BigDecimal, denominator: BigDecimal): Pair<String, String> {
        val scaled = numerator.movePointRight(2)
        val exact = try { scaled.divide(denominator) } catch (_: ArithmeticException) { null }
        return (if (exact == null) "≈" else "=") to show(exact ?: scaled.divide(denominator, MathContext.DECIMAL64))
    }

    fun answer(question: String): String? {
        if (question.length !in 1..120) return null
        val clean = question.trim().lowercase(Locale.ROOT).removePrefix("¿").trimEnd('?', '.', ' ')
        if (ambiguous.containsMatchIn(clean)) return null
        discount.matchEntire(clean)?.let { m ->
            val percent = number(m.groupValues[1])
            val base = number(m.groupValues[2])
            if (percent > BigDecimal("100")) return "El descuento debe estar entre 0 y 100 %. (Cálculo local)"
            val saving = base.multiply(percent).movePointLeft(2)
            return "Descuento: " + show(base) + " × " + show(percent) + " ÷ 100 = " + show(saving) +
                ".\nPrecio final: " + show(base) + " − " + show(saving) + " = **" + show(base.subtract(saving)) + "**. (Cálculo local)"
        }
        increase.matchEntire(clean)?.let { m ->
            val percent = number(m.groupValues[1])
            val base = number(m.groupValues[2])
            val extra = base.multiply(percent).movePointLeft(2)
            return "Aumento: " + show(base) + " × " + show(percent) + " ÷ 100 = " + show(extra) +
                ".\nValor final: " + show(base) + " + " + show(extra) + " = **" + show(base.add(extra)) + "**. (Cálculo local)"
        }
        proportion.matchEntire(clean)?.let { m ->
            val part = number(m.groupValues[1])
            val total = number(m.groupValues[2])
            if (total.signum() == 0) return "No se puede calcular un porcentaje respecto de un total de cero. (Cálculo local)"
            val (symbol, value) = ratio(part, total)
            return "Divide " + show(part) + " entre " + show(total) + " y multiplica por 100: $symbol **$value %**. (Cálculo local)"
        }
        change.matchEntire(clean)?.let { m ->
            val before = number(m.groupValues[1])
            val after = number(m.groupValues[2])
            if (before.signum() == 0) return "No se puede calcular una variación porcentual respecto de un valor inicial de cero. (Cálculo local)"
            val (symbol, value) = ratio(after.subtract(before), before)
            return "Resta el valor inicial al final, divide por el inicial y multiplica por 100: $symbol **$value %**. (Cálculo local)"
        }
        return null
    }
}
