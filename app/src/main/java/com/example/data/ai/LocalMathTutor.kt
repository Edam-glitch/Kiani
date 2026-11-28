package com.example.data.ai

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.util.Locale

/** Bounded exact arithmetic; never evaluates arbitrary code or guesses units. */
internal object LocalMathTutor {
    private val fraction = Regex("""(?:calcula |resuelve |cu[aá]nto es )?(-?\d{1,6})\s*/\s*(\d{1,6})\s*([+\-−×*÷])\s*(-?\d{1,6})\s*/\s*(\d{1,6})""")
    private val simplify = Regex("""simplifica (?:la fracci[oó]n )?(-?\d{1,6})\s*/\s*(\d{1,6})""")
    private val equation = Regex("""(?:resuelve (?:la ecuaci[oó]n )?)?(-?\d{0,6})\s*x\s*(?:([+\-−])\s*(\d{1,6}))?\s*=\s*(-?\d{1,6})""")
    private val conversion = Regex("""(?:convierte |convertir )?(-?\d{1,9}(?:[.,]\d{1,4})?)\s*(km|m|cm|mm|kg|g|mg|l|ml|h|min|s)\s+(?:a|en)\s+(km|m|cm|mm|kg|g|mg|l|ml|h|min|s)""")
    private val ambiguous = Regex("""\d\.\d{3}(?!\d)""")
    private data class UnitFactor(val dimension: String, val factor: BigDecimal)
    private val units = mapOf(
        "km" to UnitFactor("length", BigDecimal("1000")),
        "m" to UnitFactor("length", BigDecimal.ONE),
        "cm" to UnitFactor("length", BigDecimal("0.01")),
        "mm" to UnitFactor("length", BigDecimal("0.001")),
        "kg" to UnitFactor("mass", BigDecimal("1000")),
        "g" to UnitFactor("mass", BigDecimal.ONE),
        "mg" to UnitFactor("mass", BigDecimal("0.001")),
        "l" to UnitFactor("volume", BigDecimal.ONE),
        "ml" to UnitFactor("volume", BigDecimal("0.001")),
        "h" to UnitFactor("time", BigDecimal("3600")),
        "min" to UnitFactor("time", BigDecimal("60")),
        "s" to UnitFactor("time", BigDecimal.ONE)
    )
    private fun rational(n: BigInteger, d: BigInteger): String {
        require(d.signum() != 0)
        val sign = if (d.signum() < 0) BigInteger.valueOf(-1) else BigInteger.ONE
        val gcd = n.gcd(d)
        val top = n.divide(gcd).multiply(sign)
        val bottom = d.divide(gcd).multiply(sign)
        return if (bottom == BigInteger.ONE) top.toString() else "$top/$bottom"
    }
    private fun decimal(v: BigDecimal) = v.stripTrailingZeros().toPlainString().replace('.', ',')

    fun answer(question: String): String? {
        if (question.length !in 1..120) return null
        val clean = question.trim().lowercase(Locale.ROOT).removePrefix("¿").trimEnd('?', ' ', '.')
        if (ambiguous.containsMatchIn(clean)) return null
        simplify.matchEntire(clean)?.let { m ->
            val n = m.groupValues[1].toBigInteger()
            val d = m.groupValues[2].toBigInteger()
            if (d.signum() == 0) return "Una fracción no puede tener denominador cero. (Cálculo local)"
            val gcd = n.gcd(d)
            return "Divide numerador y denominador entre su máximo común divisor, $gcd.\n\n$n/$d = **" + rational(n,d) + "**. (Cálculo local)"
        }
        fraction.matchEntire(clean)?.let { m ->
            val a = m.groupValues[1].toBigInteger()
            val b = m.groupValues[2].toBigInteger()
            val op = m.groupValues[3]
            val c = m.groupValues[4].toBigInteger()
            val d = m.groupValues[5].toBigInteger()
            if (b.signum() == 0 || d.signum() == 0) return "Una fracción no puede tener denominador cero. (Cálculo local)"
            if (op == "÷" && c.signum() == 0) return "No se puede dividir entre cero. (Cálculo local)"
            val (n, den, steps) = when(op) {
                "+" -> Triple(a*d+c*b,b*d,"Usa el denominador común $b × $d = "+(b*d)+". Suma los numeradores "+(a*d)+" + "+(c*b)+".")
                "-", "−" -> Triple(a*d-c*b,b*d,"Usa el denominador común $b × $d = "+(b*d)+". Resta los numeradores "+(a*d)+" − "+(c*b)+".")
                "×", "*" -> Triple(a*c,b*d,"Multiplica los numeradores entre sí y los denominadores entre sí.")
                else -> Triple(a*d,b*c,"Multiplica la primera fracción por el inverso de la segunda.")
            }
            return "$steps\n\nFracción intermedia: $n/$den. Simplifica: **"+rational(n,den)+"**. (Cálculo local)"
        }
        equation.matchEntire(clean)?.let { m ->
            val a = when(val raw=m.groupValues[1]) { "" -> BigInteger.ONE; "-" -> BigInteger.valueOf(-1); else -> raw.toBigInteger() }
            val unsigned = m.groupValues[3].ifEmpty { "0" }.toBigInteger()
            val b = if(m.groupValues[2] in listOf("-","−")) unsigned.negate() else unsigned
            val c = m.groupValues[4].toBigInteger()
            val rhs = c-b
            if(a.signum()==0) return if(rhs.signum()==0) "La igualdad es verdadera para cualquier x: infinitas soluciones. (Cálculo local)" else "La igualdad es imposible: no tiene solución. (Cálculo local)"
            return "1. Resta ($b) en ambos lados: $a x = $rhs.\n2. Divide ambos lados entre $a.\n\n**x = "+rational(rhs,a)+"**. (Cálculo local)"
        }
        conversion.matchEntire(clean)?.let { m ->
            val amount = BigDecimal(m.groupValues[1].replace(',','.'))
            val from = m.groupValues[2]
            val to = m.groupValues[3]
            val a = units.getValue(from)
            val b = units.getValue(to)
            if(a.dimension != b.dimension) return null
            val base = amount.multiply(a.factor)
            val exact = try { base.divide(b.factor) } catch (_: ArithmeticException) { null }
            val result = exact ?: base.divide(b.factor, MathContext.DECIMAL64)
            val symbol = if(exact == null) "≈" else "="
            return "Multiplica por el factor de la unidad inicial (" + decimal(a.factor) + ") y divide por el de destino (" + decimal(b.factor) + "), usando la misma unidad de referencia.\n\n" + decimal(amount) + " $from $symbol **" + decimal(result) + " $to**. (Cálculo local)"
        }
        return null
    }
}
