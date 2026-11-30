package com.example.domain.education

import kotlin.math.*

internal data class LabVariable(
    val title: String, val unit: String, val values: List<Double>, val start: Int
)

internal data class LabMeasurement(val title: String, val value: Double, val unit: String = "")
internal data class LabPoint(val x: Double, val y: Double)

internal enum class ScienceLab(
    val title: String, val question: String, val variables: List<LabVariable>
) {
    MOTION("Banco de lanzamiento", "Si duplicas la velocidad inicial, ¿la altura máxima se duplica o se cuadruplica?", listOf(
        LabVariable("Velocidad vertical", "m/s", (4..20 step 2).map(Int::toDouble), 4),
        LabVariable("Gravedad", "m/s²", listOf(1.62, 3.71, 9.81, 24.79), 2),
        LabVariable("Masa", "kg", listOf(.5, 1.0, 2.0, 3.0), 1)
    )),
    CIRCUIT("Mesa de circuitos", "¿Qué pasa con la corriente cuando duplicas la resistencia total?", listOf(
        LabVariable("Tensión", "V", (1..12).map(Int::toDouble), 5),
        LabVariable("Resistencia A", "Ω", (2..20 step 2).map(Int::toDouble), 2),
        LabVariable("Resistencia B", "Ω", (2..20 step 2).map(Int::toDouble), 2),
        LabVariable("Paralelo (1), serie (0)", "", listOf(0.0, 1.0), 0)
    )),
    WAVE("Canal de ondas", "A velocidad fija, ¿la longitud de onda crece o disminuye al aumentar la frecuencia?", listOf(
        LabVariable("Frecuencia", "Hz", (1..8).map(Int::toDouble), 1),
        LabVariable("Velocidad de fase", "m/s", (2..12).map(Int::toDouble), 4),
        LabVariable("Amplitud", "cm", (1..5).map(Int::toDouble), 1)
    )),
    OPTICS("Banco de refracción", "Al entrar en un medio de mayor índice, ¿el rayo se acerca a la normal?", listOf(
        LabVariable("Incidencia", "°", (0..80 step 5).map(Int::toDouble), 9),
        LabVariable("Índice de entrada", "", listOf(1.0, 1.33, 1.5, 2.42), 0),
        LabVariable("Índice de salida", "", listOf(1.0, 1.33, 1.5, 2.42), 2)
    )),
    REACTION("Reacción en proporciones", "Con tres moléculas de hidrógeno y una de oxígeno, ¿cuántas moléculas de agua se pueden formar?", listOf(
        LabVariable("H₂ disponible", "moléculas", (0..12).map(Int::toDouble), 5),
        LabVariable("O₂ disponible", "moléculas", (0..8).map(Int::toDouble), 4)
    )),
    FUNCTION("Mesa de funciones", "Manteniendo b, ¿cambia el corte con el eje vertical al variar m?", listOf(
        LabVariable("Pendiente m", "", (-4..4).map(Int::toDouble), 5),
        LabVariable("Ordenada b", "", (-5..5).map(Int::toDouble), 6),
        LabVariable("Punto x", "", (-6..6).map(Int::toDouble), 8)
    )),
    GEOMETRY("Plano de geometría", "Si duplicas la base y conservas la altura, ¿qué pasa con el área?", listOf(
        LabVariable("Base", "u", (1..12).map(Int::toDouble), 5),
        LabVariable("Altura", "u", (1..8).map(Int::toDouble), 3),
        LabVariable("Posición horizontal del vértice", "u", (0..9).map(Int::toDouble), 3)
    )),
    FRACTION("Detector de equivalencias", "¿Puedes hacer coincidir ambas bandas sin usar el mismo denominador?", listOf(
        LabVariable("Partes teñidas A", "", (0..12).map(Int::toDouble), 2),
        LabVariable("Divisiones A", "", (1..12).map(Int::toDouble), 3),
        LabVariable("Partes teñidas B", "", (0..12).map(Int::toDouble), 3),
        LabVariable("Divisiones B", "", (1..12).map(Int::toDouble), 7)
    ));

    fun sample(input: List<Double>, time: Double = 0.0): List<LabMeasurement> {
        require(input.size == variables.size)
        require(input.indices.all { input[it] in variables[it].values })
        val (a, b) = input
        val c = input.getOrElse(2) { 0.0 }
        return when (this) {
            MOTION -> {
                val flight = 2 * a / b
                val t = time.coerceIn(0.0, flight)
                val position = (a * t - b * t * t / 2).coerceAtLeast(0.0)
                listOf(
                    LabMeasurement("Tiempo", t, "s"), LabMeasurement("Altura", position, "m"),
                    LabMeasurement("Velocidad", a - b * t, "m/s"), LabMeasurement("Energía potencial", c * b * position, "J"),
                    LabMeasurement("Energía cinética", c * (a - b * t).pow(2) / 2, "J"),
                    LabMeasurement("Altura máxima", a * a / (2 * b), "m"),
                    LabMeasurement("Tiempo de vuelo", flight, "s")
                )
            }
            CIRCUIT -> {
                val parallel = input[3] == 1.0
                val resistance = if (parallel) b * c / (b + c) else b + c
                val current = a / resistance
                listOf(LabMeasurement("Resistencia equivalente", resistance, "Ω"), LabMeasurement("Corriente total", current, "A"),
                    LabMeasurement("Corriente A", if (parallel) a / b else current, "A"),
                    LabMeasurement("Corriente B", if (parallel) a / c else current, "A"),
                    LabMeasurement("Potencia total", a * current, "W"))
            }
            WAVE -> listOf(LabMeasurement("Longitud de onda", b / a, "m"), LabMeasurement("Período", 1 / a, "s"),
                LabMeasurement("Amplitud", c, "cm"))
            OPTICS -> {
                val sine = b * sin(a * PI / 180) / c
                listOf(LabMeasurement("Ángulo de reflexión", a, "°")) +
                    if (sine > 1) emptyList() else listOf(LabMeasurement("Ángulo de refracción", asin(sine) * 180 / PI, "°"))
            }
            REACTION -> {
                val batches = min(floor(a / 2), b)
                listOf(LabMeasurement("H₂O producido", batches * 2), LabMeasurement("H₂ sobrante", a - 2 * batches),
                    LabMeasurement("O₂ sobrante", b - batches))
            }
            FUNCTION -> listOf(LabMeasurement("y en x", a * c + b), LabMeasurement("Corte vertical", b)) +
                if (a == 0.0) emptyList() else listOf(LabMeasurement("Corte horizontal", -b / a))
            GEOMETRY -> listOf(LabMeasurement("Área", a * b / 2, "u²"),
                LabMeasurement("Perímetro", a + hypot(c, b) + hypot(a - c, b), "u"))
            FRACTION -> {
                val first = min(a, b)
                val second = min(c, input[3])
                listOf(LabMeasurement("Fracción A", first / b), LabMeasurement("Fracción B", second / input[3]),
                    LabMeasurement("Diferencia", abs(first / b - second / input[3])))
            }
        }
    }

    fun waveAt(input: List<Double>, x: Double, time: Double): Double =
        input[2] * sin(2 * PI * (x * input[0] / input[1] - input[0] * time))

    fun check(input: List<Double>): String = when (this) {
        MOTION -> "La altura máxima es v²/(2g). Duplicar la velocidad, con la misma gravedad, cuadruplica la altura."
        CIRCUIT -> "La corriente obedece I = V/R. Duplicar R, con la misma tensión, divide la corriente por dos."
        WAVE -> "La longitud de onda es v/f. A la misma velocidad, una frecuencia mayor produce ondas más cortas."
        OPTICS -> "La ley de Snell predice que el rayo se acerca a la normal al aumentar el índice de salida."
        REACTION -> "Se forman dos moléculas de agua. Una molécula de H₂ queda disponible. El modelo conserva los átomos."
        FUNCTION -> "El corte vertical siempre es b. Cambiar m gira la recta alrededor del punto (0, b)."
        GEOMETRY -> "El área es base × altura / 2. El área se duplica cuando solo se duplica la base."
        FRACTION -> if (sample(input).last().value == 0.0 && input[1] != input[3]) "Las bandas coinciden con denominadores distintos."
            else "Busca dos fracciones del mismo valor con denominadores distintos. Por ejemplo, 1/2 y 3/6."
    }
}
