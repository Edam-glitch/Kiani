package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KaleMethodTest {
    @Test fun previousMethodUsesExactKeyEvenWhenStrategiesOverlap() {
        for (course in PracticeCourse.entries) for (hasManga in listOf(false, true)) {
            for (method in KaleMethod.entries) {
                val expected = method.takeIf { it.available(course, hasManga) }
                assertEquals(expected, KaleMethod.previous(method.key, course, hasManga))
            }
            assertEquals(null, KaleMethod.previous(null, course, hasManga))
            assertEquals(null, KaleMethod.previous("retired", course, hasManga))
        }
    }

    @Test fun fifteenRectorMethodsRemainDistinctAndResolveLegacyStrategies() {
        assertEquals(15, KaleMethod.entries.size)
        assertEquals(15, KaleMethod.entries.map { it.key }.distinct().size)
        for (course in PracticeCourse.entries) {
            for (strategy in PedagogicalStrategy.entries)
                assertTrue(KaleMethod.fromStrategy(strategy, course, course == PracticeCourse.WATER)
                    .available(course, course == PracticeCourse.WATER))
        }
        assertEquals(KaleMethod.RECUPERACION, KaleMethod.fromStrategy(PedagogicalStrategy.RECUPERACION_ACTIVA,
            PracticeCourse.PERCENTAGE, false))
        assertEquals(KaleMethod.MICROAPRENDIZAJE, KaleMethod.fromStrategy(PedagogicalStrategy.COGNITIVISMO,
            PracticeCourse.READING, false))
    }

    @Test fun noUnavailableMangaVisualOrProjectIsAdvertisedAsPlayable() {
        for (course in PracticeCourse.entries) {
            assertEquals(course == PracticeCourse.WATER, KaleMethod.VISUAL.available(course, true))
            assertEquals(course == PracticeCourse.WATER, KaleMethod.NARRATIVO_MANGA.available(course, true))
            assertFalse(KaleMethod.VISUAL.available(course, false))
            assertEquals(course == PracticeCourse.PERCENTAGE || course == PracticeCourse.BUDGET ||
                course == PracticeCourse.FIRST_AID || course == PracticeCourse.CITIZENSHIP || course == PracticeCourse.DIGITAL_SAFETY ||
                course == PracticeCourse.READING || course == PracticeCourse.EQUATIONS || course == PracticeCourse.SAVINGS || course == PracticeCourse.PROBLEM_SOLVING,
                KaleMethod.PROYECTOS.available(course, false))
        }
    }

    @Test fun methodsHaveConcreteBehaviorsRatherThanOnlyLabels() {
        assertTrue(KaleMethod.RECUPERACION.recallFirst)
        assertTrue(KaleMethod.ESPACIADA.recallFirst)
        assertTrue(KaleMethod.PROBLEMAS.recallFirst)
        assertTrue(KaleMethod.DESCUBRIMIENTO.recallFirst)
        assertTrue(KaleMethod.SOCRATICO.recallFirst && KaleMethod.SOCRATICO.draft)
        assertTrue(KaleMethod.LECTURA_ESCRITURA.draft)
        assertTrue(KaleMethod.PROYECTOS.draft)
        assertTrue(KaleMethod.COLABORATIVO.draft)
        assertTrue(KaleMethod.MICROAPRENDIZAJE.splitExample)
        assertFalse(KaleMethod.AUDITIVO.recallFirst)
        for (course in PracticeCourse.entries) {
            val tasks = KaleMethod.entries.filter { it.available(course, course == PracticeCourse.WATER) }.map { it.task(course) }
            assertTrue(tasks.all { it.isNotBlank() })
            assertEquals(tasks.size, tasks.distinct().size)
        }
    }
}
