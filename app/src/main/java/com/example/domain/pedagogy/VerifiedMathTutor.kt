package com.example.domain.pedagogy

import java.math.BigDecimal

internal enum class MathAnswer { INVALID, INCORRECT, CORRECT }

/** All amounts are in hundredths. The learner's answer is never interpreted by a language model. */
internal data class PercentageExercise(val base: Int, val percent: Int, val remaining: Boolean = false) {
    init {
        require(base in 1..1_000_000 && percent in 0..100)
    }

    private val part = BigDecimal.valueOf(base.toLong() * percent, 2)
    private val expected = if (remaining) BigDecimal.valueOf(base.toLong()).subtract(part) else part
    val expectedText = format(expected)
    val prompt = if (remaining) {
        "Un producto cuesta $base pesos y tiene un descuento del $percent %. ¿Cuántos pesos pagas?"
    } else {
        "¿Cuánto es el $percent % de $base?"
    }
    val explanation = buildString {
        append("$base × $percent ÷ 100 = ${format(part)}.")
        if (remaining) append(" Para hallar el precio final, resta el descuento: $base − ${format(part)} = $expectedText.")
    }

    fun evaluate(answer: String): MathAnswer {
        val text = answer.trim()
        if (!number.matches(text)) return MathAnswer.INVALID
        val parsed = text.replace(',', '.').toBigDecimalOrNull() ?: return MathAnswer.INVALID
        return if (parsed.compareTo(expected) == 0) MathAnswer.CORRECT else MathAnswer.INCORRECT
    }

    private fun format(value: BigDecimal) = value.stripTrailingZeros().toPlainString().replace('.', ',')

    private companion object {
        val number = Regex("[0-9]{1,7}(?:[.,][0-9]{1,2})?")
    }
}

internal data class MathReview(val dueDay: Long, val level: Int)
internal data class MathOpening(val instruction: String, val recallFirst: Boolean = false)

internal object VerifiedMathTutor {
    const val OBJECTIVE = "Calcula un porcentaje y distingue el descuento del precio final."
    const val RULE = "Multiplica la cantidad por el porcentaje y divide por 100. Para hallar el precio final, resta el descuento."
    val example = PercentageExercise(base = 80, percent = 25)
    fun firstExercise(reviewLevel: Int?): PercentageExercise = when (reviewLevel) {
        0 -> PercentageExercise(base = 70, percent = 20)
        1 -> PercentageExercise(base = 80, percent = 15)
        2 -> PercentageExercise(base = 60, percent = 35)
        else -> PercentageExercise(base = 60, percent = 25)
    }

    fun nextExercise(firstCorrect: Boolean): PercentageExercise =
        if (firstCorrect) PercentageExercise(base = 120, percent = 15, remaining = true)
        else PercentageExercise(base = 40, percent = 25)

    fun nextReview(previous: MathReview?, today: Long, mastered: Boolean): MathReview? {
        if (!mastered) return previous?.let { MathReview(today + 1, 0) }
        if (previous == null) return MathReview(today + 1, 0)
        if (previous.dueDay > today) return previous
        val level = (previous.level + 1).coerceIn(0, 2)
        return MathReview(today + listOf(1, 3, 7)[level], level)
    }

    fun opening(strategy: PedagogicalStrategy): MathOpening = MathOpening(
        instruction = when (strategy) {
            PedagogicalStrategy.CONSTRUCTIVISMO -> "Reparte 80 en cuatro grupos iguales. Relaciona el tamaño de un grupo con el 25 %."
            PedagogicalStrategy.CONDUCTISMO -> "Resuelve primero un cálculo corto y usa la retroalimentación para corregir tu procedimiento."
            PedagogicalStrategy.COGNITIVISMO -> "Organiza los datos en este orden: total, porcentaje y parte. Identifica cuál pide cada reto."
            PedagogicalStrategy.AUSUBEL_SIGNIFICATIVO -> "Conecta el 25 % con un cuarto de algo que ya conoces, como una porción de pizza."
            PedagogicalStrategy.VYGOTSKY_SOCIOCULTURAL -> "Revisa el ejemplo con Mochi; en el siguiente cálculo haz por tu cuenta el paso de dividir entre 100."
            PedagogicalStrategy.KOLB_EXPERIENCIAL -> "Imagina una compra con descuento. Antes de calcular, predice si pagarás más o menos que el precio inicial."
            PedagogicalStrategy.METODO_SOCRATICO -> "Pregúntate: ¿por qué restar 25 pesos no equivale siempre a aplicar un descuento del 25 %?"
            PedagogicalStrategy.APRENDIZAJE_PROBLEMAS -> "Tu presupuesto es limitado. Averigua cuánto pagarías con el descuento para poder comparar precios."
            PedagogicalStrategy.APRENDIZAJE_PROYECTOS -> "Prepara una ficha de oferta: identifica el precio original, calcula el descuento y anota el precio final."
            PedagogicalStrategy.GAMIFICACION -> "Completa un reto de cálculo y un reto de compra. Puedes avanzar a tu ritmo."
            PedagogicalStrategy.REPETICION_ESPACIADA -> "Intenta recordar la regla hoy. Usa la fecha sugerida al finalizar para volver a practicar."
            PedagogicalStrategy.RECUPERACION_ACTIVA -> "Recuerda cómo pasar de porcentaje a fracción antes de pedir el ejemplo."
            PedagogicalStrategy.METACOGNICION -> "Estima el resultado antes de calcular. Si obtienes más que el total para un porcentaje menor que 100, revisa tu método."
            PedagogicalStrategy.APRENDIZAJE_DOMINIO -> "Si el primer cálculo cuesta, verás otro del mismo tipo antes de pasar a descuentos."
            PedagogicalStrategy.CARGA_COGNITIVA -> "Trabaja un dato a la vez. Primero halla la parte del total."
        },
        recallFirst = strategy in setOf(PedagogicalStrategy.RECUPERACION_ACTIVA, PedagogicalStrategy.REPETICION_ESPACIADA)
    )
}
