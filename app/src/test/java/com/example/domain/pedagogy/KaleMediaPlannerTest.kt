package com.example.domain.pedagogy

import com.example.domain.pedagogy.profile.*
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

    private fun completedPreferences(vararg choices: Preference): Set<Preference> {
        var checkpoint = ProfileCheckpoint("secundaria")
        val first = requireNotNull(ProfileEngine.resume(checkpoint).next)
        val selected = choices.map { first.options.indexOf(it.description) }.sorted()
        checkpoint = ProfileEngine.submit(checkpoint, Response(0, first.id, selected))
        assertTrue(runCatching { LearningProfileOutput.project(checkpoint) }.isFailure)
        while (true) {
            val prompt = ProfileEngine.resume(checkpoint).next ?: break
            checkpoint = ProfileEngine.submit(checkpoint, Response(checkpoint.responses.size, prompt.id, listOf(0)))
        }
        return LearningProfileOutput.project(checkpoint).forLesson(LessonSource.PRELOADED, Skill.APPLICATION).preferences
    }

    @Test fun completedDiagnosticProjectsRealExamplePreferenceForEveryCourse() {
        val preferences = completedPreferences(Preference.EXAMPLE)
        for (course in PracticeCourse.entries) {
            val preferred = KaleMediaPlanner.preferred(course, preferences)
            val plan = KaleMediaPlanner.plan(course, KaleMethod.DOMINIO, false, preferred)
            assertEquals(KaleMediaMode.EXAMPLE, plan.primary)
            assertTrue(course.exampleExplanation.isNotBlank())
        }
    }

    @Test fun audioAndExampleFromOneProfileUseOneScriptEvenWhenExamplesAreNormallySplit() {
        val preferences = completedPreferences(Preference.EXAMPLE, Preference.AUDIO)
        for (course in PracticeCourse.entries) {
            val preferred = KaleMediaPlanner.preferred(course, preferences)
            assertEquals(KaleMediaMode.NARRATED_EXAMPLE, preferred)
            val plan = KaleMediaPlanner.plan(course, KaleMethod.MICROAPRENDIZAJE, false, preferred)
            assertTrue(plan.voiceFirst && plan.exampleFirst)
            assertEquals("${course.exampleExplanation} ${course.rule}", plan.explanation(course, false))
            val manual = KaleMediaPlanner.plan(course, KaleMethod.MICROAPRENDIZAJE, false)
            assertEquals(course.rule, manual.explanation(course, false))
            assertFalse(manual.voiceFirst || manual.exampleFirst)
        }
    }
}
