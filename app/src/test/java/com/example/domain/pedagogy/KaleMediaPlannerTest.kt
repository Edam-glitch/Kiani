package com.example.domain.pedagogy

import com.example.domain.pedagogy.profile.Preference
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

    @Test fun confirmedPreferencesDoNotInventMediaOrResolveConflictsArbitrarily() {
        val course = PracticeCourse.WATER
        val story = KaleMediaPlanner.preferred(course, setOf(Preference.STORY, Preference.VISUAL))
        assertEquals(KaleMediaMode.MANGA, story)
        assertEquals(null, KaleMediaPlanner.preferred(PracticeCourse.READING, setOf(Preference.STORY)))
        assertEquals(null, KaleMediaPlanner.preferred(course, setOf(Preference.AUDIO, Preference.READING)))
        assertEquals(KaleMediaMode.INTERACTIVE, KaleMediaPlanner.plan(course, KaleMethod.DOMINIO, false, story).primary)
        assertEquals(KaleMediaMode.MANGA, KaleMediaPlanner.plan(course, KaleMethod.DOMINIO, true, story).primary)
    }

    @Test fun audioAndReadingCanAccompanyAnyPracticeWithoutChangingTheMethod() {
        for (course in PracticeCourse.entries) {
            for ((preference, expected) in mapOf(Preference.AUDIO to KaleMediaMode.VOICE,
                Preference.READING to KaleMediaMode.TEXT)) {
                val preferred = KaleMediaPlanner.preferred(course, setOf(preference))
                val plan = KaleMediaPlanner.plan(course, KaleMethod.DOMINIO, false, preferred)
                assertEquals(expected, plan.primary)
                assertTrue(KaleMediaMode.INTERACTIVE in plan.available)
            }
        }
    }
}
