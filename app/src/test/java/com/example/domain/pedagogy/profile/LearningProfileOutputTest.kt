package com.example.domain.pedagogy.profile

import com.example.data.model.EducationLevels
import org.junit.Assert.*
import org.junit.Test

class LearningProfileOutputTest {
    private fun play(grade: String, attempt: Int = 0, preference: Int? = 0,
                     miss: Skill? = null, skip: Boolean = false): ProfileCheckpoint {
        var checkpoint = ProfileCheckpoint(grade, attempt)
        while (true) {
            val prompt = ProfileEngine.resume(checkpoint).next ?: return checkpoint
            val step = checkpoint.responses.size
            val choices = when (prompt.dimension) {
                Dimension.PREFERENCE -> if (step == 0) listOfNotNull(preference) else emptyList()
                Dimension.HABIT -> if (skip) emptyList() else if (step == 3) listOf(0, 2) else listOf(0, 1)
                Dimension.CHALLENGE -> if (skip) emptyList() else {
                    val (skill, level, form) = prompt.id.split("-").takeLast(3)
                    val item = ChallengeBank.get(Skill.valueOf(skill), level.toInt(), form.toInt())
                    listOf(if (step != 11 && item.skill == miss) (item.key + 1) % 4 else item.key)
                }
            }
            checkpoint = ProfileEngine.submit(checkpoint, Response(step, prompt.id, choices))
        }
    }

    @Test fun nineExamplesAndBothLessonSourcesRespectEvidenceScope() {
        val grades = listOf("primaria", "secundaria", "decimo", "undecimo", "tecnico",
            "universitario", "posgrado", "autodidacta", "otro")
        assertEquals(EducationLevels.labels.keys, grades.toSet())
        grades.forEachIndexed { index, grade ->
            val focus = Skill.entries[index % 7]
            val result = LearningProfileOutput.project(play(grade, preference = index % 5, miss = focus))
            assertEquals(setOf(Preference.entries[index % 5]), result.preferences)
            assertEquals(setOf(Habit.PLAN), result.studyHabits)
            assertEquals(setOf(Habit.CHECK, Habit.NOTICE, Habit.HELP), result.selfRegulation)
            assertEquals(setOf(focus), result.insufficient)
            assertEquals(7, result.demonstrated.size)
            assertEquals(7, result.priorKnowledge.size)
            assertEquals(focus, result.toReview.single().skill)
            assertTrue(result.requests.isEmpty())
            assertTrue(result.practice.all { it.methods.isNotEmpty() && it.reason.isNotBlank() &&
                it.sources.isNotEmpty() && it.sources.all { n -> n in 1..12 } })
            val local = result.forLesson(LessonSource.PRELOADED, focus)
            assertEquals(local.copy(source = LessonSource.ON_REQUEST), result.forLesson(LessonSource.ON_REQUEST, focus))
            assertEquals(Signal.MIXED, local.signal)
            assertEquals(listOf(false, true), local.observations.map { it.resolved })
            assertTrue(local.practice.isNotEmpty())
            assertTrue(local.practice.all { idea -> idea.sources.all { n -> local.observations.any { it.activity == n } } })
            assertFalse(local.toString().contains("P1|"))
        }
    }

    @Test fun requestsAreVoluntaryAndNeverDerivedFromHabitsOrPreference() {
        val a = LearningProfileOutput.project(play("primaria", preference = 2))
        val requested = mutableSetOf(RequestedSupport.MORE_EXAMPLES)
        val b = LearningProfileOutput.project(play("primaria", preference = 0), requested = requested)
        requested.clear()
        assertEquals(a.evidence, b.evidence)
        assertEquals(a.signals, b.signals)
        assertTrue(a.requests.isEmpty())
        assertTrue(a.selfRegulation.contains(Habit.HELP))
        assertEquals(setOf(RequestedSupport.MORE_EXAMPLES), b.forLesson(LessonSource.ON_REQUEST, Skill.MATH).requests)
    }

    @Test fun unobservedIsDistinctFromStruggling() {
        val profile = LearningProfileOutput.project(play("otro", skip = true))
        assertTrue(profile.toReview.isEmpty() && profile.demonstrated.isEmpty())
        assertEquals(Skill.entries.toSet(), profile.insufficient)
        val brief = profile.forLesson(LessonSource.PRELOADED, Skill.READING)
        assertEquals(Signal.UNSEEN, brief.signal)
        assertTrue(brief.observations.isEmpty() && brief.practice.isEmpty())
    }

    @Test fun changedDeclarationsReferToTheSameVisibleActivitiesAsTheirRecommendations() {
        val old = play("primaria")
        val current = play("primaria", 1, 1)
        val cp = current.copy(responses = current.responses.map {
            if (it.step in listOf(3, 6, 9)) it.copy(selections = listOf(2)) else it
        })
        val before = old.copy(responses = old.responses.map {
            if (it.step == 6) it.copy(selections = listOf(0)) else it
        })
        val profile = LearningProfileOutput.project(cp, before)
        val changes = requireNotNull(profile.changes)
        assertEquals(listOf(1, 7), changes.preferences.map { it.step })
        assertEquals(listOf(4, 10), changes.habits.map { it.step })
        for (change in changes.preferences + changes.habits) {
            assertTrue(profile.practice.any { it.sources == setOf(change.step) })
            assertFalse(profile.evidence.any { it.activity == change.step })
        }
    }

    @Test fun changesRequireOrderedCompleteSameGradeAndNoRawResponses() {
        val old = play("tecnico")
        val new = play("tecnico", 1, 3)
        val view = LearningProfileOutput.project(new, old)
        assertEquals(7, view.changes!!.comparable.size)
        assertEquals(setOf(Preference.EXAMPLE), requireNotNull(view.changes).preferences.single().later)
        for (bad in listOf(ProfileCheckpoint("tecnico"), play("otro"), new, play("tecnico", preference = null, skip = true))) {
            assertThrows(IllegalArgumentException::class.java) { LearningProfileOutput.project(new, bad) }
        }
        assertThrows(IllegalArgumentException::class.java) { LearningProfileOutput.project(ProfileCheckpoint("otro")) }
        for (type in listOf(LearningProfileOutput::class.java, LessonBrief::class.java, SkillEvidence::class.java)) {
            assertFalse(type.declaredFields.any { it.name in setOf("account", "profileId", "grade", "age",
                "name", "responses", "checkpoint", "promptId", "time", "attempt", "selections") })
        }
    }
}
