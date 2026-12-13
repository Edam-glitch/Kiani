package com.example.domain.pedagogy.profile

import com.example.domain.pedagogy.profile.Skill.*
import org.junit.Assert.*
import org.junit.Test
import java.text.Normalizer

class ChallengeBankTest {
    // Reference answers in reading order (three forms per rung), independent of option order.
    private val expected = mapOf(
        READING to listOf(
            "Empezó a llover", "El balón estaba en el techo", "El timbre",
            "El lunes", "El cierre del sábado es temporal", "Hay obras",
            "Quizás faltaba agua", "La influencia de los colores", "El horario atrajo más público",
            "Apoyo con una condición", "Repetirlo si cuesta menos", "Cuando crece el río",
            "Esos informes no registran daños", "Estos resultados no distinguen A de B", "Aquí no se observaron diferencias"
        ),
        MATH to listOf(
            "5", "7", "7", "24", "7", "21", "6.000 pesos", "60", "60",
            "480.000 pesos", "162", "270", "7", "25", "10"
        ),
        LOGIC to listOf(
            "En la bolsa", "Bosque", "En el cajón", "Luis", "La banca", "La caja",
            "No es del equipo", "Falta información", "No es del museo",
            "Algún taller de arte no exige pago inicial", "Un borrador aprobado", "Algún libro nuevo está registrado",
            "Estable y seca que falla", "Un día sin estaciones operando", "Un ensayo sin lecturas válidas"
        ),
        DATA to listOf(
            "Martes", "Mora", "Valle", "7", "5", "8", "A", "B", "A", "3", "6", "6",
            "La posible selección de participantes", "Se excluyó a quienes no la usan", "Faltan días laborales habituales"
        ),
        PATTERN to listOf(
            "Sol", "Flor", "Círculo", "19", "12", "18", "26", "42", "9",
            "31", "31", "29", "24", "20", "27"
        ),
        APPLICATION to listOf(
            "Árbol", "La nota", "La uno", "3", "8", "4", "3,5 centímetros", "2,5", "2,5",
            "4", "5", "4", "120", "270", "240"
        ),
        SITUATION to listOf(
            "Una", "Dos", "Tres", "3 y 40 de la tarde", "8 y 40 de la mañana", "7 y 35 de la mañana",
            "4", "7", "8", "23.000 pesos", "54.000 pesos", "9.000 pesos", "13 horas", "11 días", "11 horas"
        )
    )

    private fun normalized(value: String) =
        Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD).replace(Regex("[^a-z0-9]"), "")

    @Test fun allKeysAndAccessibleTextAreAudited() {
        val seen = mutableSetOf<String>()
        val ids = mutableSetOf<String>()
        // Frozen v1 answer positions. Changing the order needs checkpoint versioning.
        val positions = "301123320320102312201321012210302312203230132123203132120021031021210103312210310031130230213032123031103"
        val keys = IntArray(4)
        for (skill in Skill.entries) for (level in 0..4) for (form in 0..2) {
            val task = ChallengeBank.get(skill, level, form)
            val p = task.prompt
            assertTrue(ids.add(p.id))
            assertTrue(seen.add(normalized(p.text)))
            assertEquals(4, p.options.size)
            assertEquals(4, p.options.map(::normalized).distinct().size)
            assertTrue(p.options.all { normalized(it).isNotEmpty() && it.length <= 120 && it.split(" ").size <= 16 })
            assertTrue(p.text, p.text.length <= 260 && p.text.split(" ").size <= 35)
            assertTrue(task.explanation.isNotBlank())
            assertEquals(p.id, expected.getValue(skill)[level * 3 + form], p.options[task.key])
            assertEquals(positions[skill.ordinal * 15 + level * 3 + form].digitToInt(), task.key)
            keys[task.key]++
            assertEquals(1, p.maxSelections)
            assertTrue(task.concept.isNotBlank())
            if (skill in setOf(PATTERN, DATA) && level < 4) {
                assertTrue(p.visualSequence.size >= 2)
                for (tile in p.visualSequence) for (part in tile.split("=", "/"))
                    assertTrue(p.text, normalized(part) in normalized(p.text))
            }
            assertNull(p.resource)
        }
        assertEquals(105, seen.size)
        assertArrayEquals(intArrayOf(25, 27, 27, 26), keys)
    }

    @Test fun malformedResourcesAndUnknownFormsFailClosed() {
        assertThrows(IllegalArgumentException::class.java) { LocalResource("archivo", 1, " ") }
        assertThrows(IllegalArgumentException::class.java) { LocalResource("https://ejemplo", 1, "Texto") }
        assertThrows(IllegalArgumentException::class.java) { ChallengeBank.get(MATH, -1, 0) }
        assertThrows(IllegalArgumentException::class.java) { ChallengeBank.get(MATH, 2, 3) }
    }
}
