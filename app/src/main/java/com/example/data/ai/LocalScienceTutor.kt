package com.example.data.ai

import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale

/** Exact unit formulas for closed-form school science questions. No network or model. */
internal object LocalScienceTutor {
    private const val NUMBER = """-?\d{1,9}(?:[.,]\d{1,4})?"""
    private const val UNIT = """(?:°\s*)?[cfk]"""
    private val temperature = Regex("""(?:convierte |convertir )?($NUMBER)\s*($UNIT)\s+(?:a|en)\s+($UNIT)""")
    private val speed = Regex("""(?:calcula (?:la )?)?velocidad:?\s+($NUMBER)\s*(m|km)\s+en\s+($NUMBER)\s*(s|min|h)""")
    private val density = Regex("""(?:calcula (?:la )?)?densidad:?\s+($NUMBER)\s*(g|kg)\s+en\s+($NUMBER)\s*(ml|l|cm3|cm³|m3|m³)""")
    private val ambiguous = Regex("""\d\.\d{3}(?!\d)""")
    private val five = BigDecimal("5")
    private val nine = BigDecimal("9")
    private val freezingF = BigDecimal("32")
    private val offsetK = BigDecimal("273.15")
    private fun number(raw: String) = BigDecimal(raw.replace(',', '.'))
    private fun show(value: BigDecimal) = value.stripTrailingZeros().toPlainString().replace('.', ',')
    private fun unit(raw: String) = raw.last()
    private fun symbol(u: Char) = when (u) { 'c' -> "°C"; 'f' -> "°F"; else -> "K" }

    /** Numerator and denominator remain exact until the final display. */
    private fun ratio(n: BigDecimal,d: BigDecimal): String {
        val exact = try { n.divide(d) } catch (_: ArithmeticException) { null }
        return (if (exact == null) "≈ " else "= ") + "**" + show(exact ?: n.divide(d,MathContext.DECIMAL64))
    }

    fun answer(question: String): String? {
        if (question.length !in 1..120) return null
        val clean = question.trim().lowercase(Locale.ROOT).removePrefix("¿").trimEnd('?', '.', ' ')
        if (ambiguous.containsMatchIn(clean)) return null
        temperature.matchEntire(clean)?.let { m ->
            val value = number(m.groupValues[1])
            val from = unit(m.groupValues[2])
            val to = unit(m.groupValues[3])
            // Represent Celsius as an exact fraction.
            val (c,d) = when (from) {
                'f' -> value.subtract(freezingF).multiply(five) to nine
                'k' -> value.subtract(offsetK) to BigDecimal.ONE
                else -> value to BigDecimal.ONE
            }
            if (c.add(offsetK.multiply(d)).signum() < 0) return "La temperatura indicada está por debajo del cero absoluto. Revisa el dato. (Cálculo local)"
            val (n,den) = when (to) {
                'f' -> c.multiply(nine).add(freezingF.multiply(d).multiply(five)) to d.multiply(five)
                'k' -> c.add(offsetK.multiply(d)) to d
                else -> c to d
            }
            return "Usa C = (F − 32) × 5/9 y K = C + 273,15; para pasar a Fahrenheit, F = C × 9/5 + 32.\n\n" +
                show(value) + " " + symbol(from) + " " + ratio(n,den) + " " + symbol(to) + "**. (Cálculo local)"
        }
        speed.matchEntire(clean)?.let { m ->
            val distance = number(m.groupValues[1])
            val time = number(m.groupValues[3])
            if (distance.signum() < 0 || time.signum() <= 0) return "La distancia debe ser no negativa y el tiempo mayor que cero. (Cálculo local)"
            val metres = if(m.groupValues[2] == "km") distance.movePointRight(3) else distance
            val seconds = time.multiply(when(m.groupValues[4]) { "h" -> BigDecimal("3600"); "min" -> BigDecimal("60"); else -> BigDecimal.ONE })
            return "Rapidez media = distancia recorrida ÷ tiempo. En unidades SI: " + show(metres) + " m ÷ " + show(seconds) + " s " + ratio(metres,seconds) + " m/s**. (Cálculo local)"
        }
        density.matchEntire(clean)?.let { m ->
            val mass = number(m.groupValues[1])
            val volume = number(m.groupValues[3])
            if(mass.signum() < 0 || volume.signum() <= 0) return "La masa debe ser no negativa y el volumen mayor que cero. (Cálculo local)"
            val grams = if(m.groupValues[2] == "kg") mass.movePointRight(3) else mass
            val ml = when(m.groupValues[4]) { "l" -> volume.movePointRight(3); "m3","m³" -> volume.movePointRight(6); else -> volume }
            return "Densidad = masa ÷ volumen. Como 1 mL = 1 cm³: " + show(grams) + " g ÷ " + show(ml) + " mL " + ratio(grams,ml) + " g/cm³**. (Cálculo local)"
        }
        return null
    }
}
