package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KaleMediaPlannerTest {
    @Test fun selectsOnlyResourcesThatReallyExist() {
        val manga = KaleMediaPlanner.plan(PracticeCourse.WATER, KaleMethod.NARRATIVO_MANGA, hasManga = true)
        assertEquals(KaleMediaMode.MANGA, manga.primary)
        assertTrue(KaleMediaMode.TEXT in manga.available)
        assertTrue(KaleMediaMode.VOICE in manga.available)
        assertTrue(KaleMediaMode.INTERACTIVE in manga.available)

        val unavailable = KaleMediaPlanner.plan(PracticeCourse.READING, KaleMethod.NARRATIVO_MANGA, hasManga = false)
        assertEquals(KaleMediaMode.TEXT, unavailable.primary)
        assertFalse(KaleMediaMode.MANGA in unavailable.available)
    }

    @Test fun methodChangesThePrimaryPresentationWithoutRemovingAccessibility() {
        val audio = KaleMediaPlanner.plan(PracticeCourse.EQUATIONS, KaleMethod.AUDITIVO, hasManga = false)
        val text = KaleMediaPlanner.plan(PracticeCourse.EQUATIONS, KaleMethod.LECTURA_ESCRITURA, hasManga = false)
        val activity = KaleMediaPlanner.plan(PracticeCourse.EQUATIONS, KaleMethod.DOMINIO, hasManga = false)
        assertEquals(KaleMediaMode.VOICE, audio.primary)
        assertEquals(KaleMediaMode.TEXT, text.primary)
        assertEquals(KaleMediaMode.INTERACTIVE, activity.primary)
        listOf(audio, text, activity).forEach {
            assertTrue(KaleMediaMode.TEXT in it.available)
            assertTrue(KaleMediaMode.VOICE in it.available)
        }
    }
}
