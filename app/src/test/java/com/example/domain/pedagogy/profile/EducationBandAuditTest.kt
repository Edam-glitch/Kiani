package com.example.domain.pedagogy.profile

import com.example.data.model.EducationLevels
import com.example.domain.pedagogy.profile.Skill.*
import org.junit.Assert.*
import org.junit.Test

class EducationBandAuditTest {
    // Independent expectation table. A level is a starting context, never a score.
    private val bands = mapOf(
        "primaria" to (0 to 0..1),
        "secundaria" to (1 to 0..2),
        "decimo" to (2 to 1..3),
        "undecimo" to (3 to 1..4),
        "tecnico" to (3 to 1..4),
        "universitario" to (3 to 2..4),
        "posgrado" to (4 to 2..4),
        "autodidacta" to (1 to 0..4),
        "otro" to (1 to 0..4)
    )
    private val order = mapOf(1 to READING, 2 to MATH, 4 to LOGIC, 5 to DATA,
        7 to PATTERN, 8 to APPLICATION, 10 to SITUATION)

    @Test fun everyLevelAndFormWithSuccessMissOrOmissionAtEachObjectiveTurn() {
        assertEquals(EducationLevels.labels.keys, bands.keys)
        val reached = mutableSetOf<String>()
        for ((grade, band) in bands) for (form in 0..2) {
            val (start, range) = band
            var paths = 0
            fun walk(cp: ProfileCheckpoint, verbal: Int, numeric: Int, firstMiss: Challenge?) {
                val step = cp.responses.size
                val prompt = ProfileEngine.resume(cp).next
                if (step == 11) {
                    if (firstMiss == null) assertNull(prompt)
                    else {
                        val alternate = ChallengeBank.get(firstMiss.skill, firstMiss.difficulty, (form + 2) % 3)
                        assertEquals("v1-$grade-$form-${alternate.prompt.id}", prompt?.id)
                        assertEquals(alternate.concept, firstMiss.concept)
                    }
                    paths++
                    return
                }
                requireNotNull(prompt)
                fun answer(choice: Int?) = ProfileEngine.submit(cp, Response(step, prompt.id, listOfNotNull(choice)))
                val skill = order[step]
                if (skill == null) {
                    assertEquals(if (step == 0 || step == 6) Dimension.PREFERENCE else Dimension.HABIT, prompt.dimension)
                    walk(answer(0), verbal, numeric, firstMiss)
                    return
                }
                val expected = when (step) {
                    1, 4, 10 -> verbal
                    2, 7, 8 -> numeric
                    else -> start
                }
                val item = ChallengeBank.get(skill, expected, form)
                assertEquals("v1-$grade-$form-${item.prompt.id}", prompt.id)
                reached += item.prompt.id
                for (delta in -1..1) {
                    val choice = when (delta) {
                        -1 -> (item.key + 1) % 4
                        0 -> null
                        else -> item.key
                    }
                    val adjusted = (expected + delta).coerceIn(range)
                    walk(answer(choice), if (step == 1 || step == 4) adjusted else verbal,
                        if (step == 2 || step == 7) adjusted else numeric,
                        firstMiss ?: item.takeIf { delta == -1 })
                }
            }
            walk(ProfileCheckpoint(grade, form), start, start, null)
            assertEquals("$grade / $form", 2187, paths)
        }
        assertEquals(105, reached.size)
    }
}
