package com.example.domain.pedagogy.profile

import com.example.data.model.EducationLevels
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.KaleVerifiedPractice
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.PedagogicalStrategy.*
import org.junit.Assert.*
import org.junit.Test

class ProfileEngineTest {
    private val engine = ProfileEngine
    private val initial = ProfileCheckpoint("decimo")

    private fun challenge(prompt: Prompt): Challenge {
        val (name, level, form) = prompt.id.split("-").takeLast(3)
        return ChallengeBank.get(Skill.valueOf(name), level.toInt(), form.toInt())
    }

    private fun play(
        start: ProfileCheckpoint = initial,
        report: (Prompt) -> List<Int> = { emptyList() },
        answer: (Int, Challenge) -> Boolean? = { _, _ -> true }
    ): ProfileCheckpoint {
        var checkpoint = start
        var count = 0
        val seen = mutableSetOf<String>()
        while (true) {
            val p = engine.resume(checkpoint).next ?: return checkpoint
            check(seen.add(p.text) && checkpoint.responses.size < 12)
            val choices = if (p.dimension == Dimension.CHALLENGE) {
                val task = challenge(p)
                when (answer(count++, task)) {
                    true -> listOf(task.key)
                    false -> listOf((task.key + 1) % 4)
                    null -> emptyList()
                }
            } else report(p)
            checkpoint = engine.submit(checkpoint, Response(checkpoint.responses.size, p.id, choices))
        }
    }

    private fun profile(checkpoint: ProfileCheckpoint) = engine.resume(checkpoint).profile

    @Test fun independentStudyUsesSupportedProjectsOnlyWhenThePreferenceIsClear() {
        fun projected(choice: Preference) = LearningProfileOutput.project(
            play(ProfileCheckpoint("autodidacta"), report = { prompt ->
                prompt.options.indices.filter { prompt.options[it] == choice.description }
            })
        )
        val independent = projected(Preference.AUTONOMY)
        val problems = projected(Preference.PROBLEM)
        for (course in listOf(PracticeCourse.BUDGET, PracticeCourse.SAVINGS, PracticeCourse.PROBLEM_SOLVING)) {
            val brief = independent.forLesson(LessonSource.PRELOADED, Skill.SITUATION)
            fun choose(input: LessonBrief) = KaleVerifiedPractice.recommendation(course, input)
            val strategy = requireNotNull(choose(brief))
            assertEquals(APRENDIZAJE_PROYECTOS, strategy)
            assertEquals(KaleMethod.PROYECTOS, KaleMethod.fromStrategy(strategy, course, false))
            assertEquals(APRENDIZAJE_PROBLEMAS, choose(problems.forLesson(LessonSource.PRELOADED, Skill.SITUATION)))
            assertEquals(choose(brief.copy(preferences = emptySet())),
                choose(brief.copy(preferences = setOf(Preference.PROBLEM, Preference.AUTONOMY))))
            assertNull(choose(brief.copy(observations = emptyList())))
        }
        val math = independent.forLesson(LessonSource.PRELOADED, Skill.MATH)
        assertNotEquals(APRENDIZAJE_PROYECTOS, KaleVerifiedPractice.recommendation(PracticeCourse.EQUATIONS, math))
    }

    @Test fun everyGradeAndFormFinishesInBoundsForAllBinaryPaths() {
        val starts = mapOf("primaria" to 0, "secundaria" to 1, "decimo" to 2, "undecimo" to 3,
            "tecnico" to 3, "universitario" to 3, "posgrado" to 4, "autodidacta" to 1, "otro" to 1)
        assertEquals(EducationLevels.labels.keys, starts.keys)
        val reached = mutableSetOf<String>()
        for ((grade, start) in starts) for (form in 0..2) for (mask in 0..127) {
            val done = play(ProfileCheckpoint(grade, form)) { index, _ -> mask and (1 shl index) != 0 }
            val result = profile(done)
            val tasks = result.observations
            assertEquals(start, tasks.first().difficulty)
            assertTrue(result.unassessed.isEmpty())
            assertEquals(if (mask == 127) 11 else 12, done.responses.size)
            assertEquals(if (mask == 127) Stage.COVERED else Stage.LIMIT, result.stage)
            assertEquals(Integer.bitCount(mask), result.demonstrated.size)
            assertEquals(7, tasks.take(7).map { it.skill }.distinct().size)
            assertTrue(tasks.all { it.difficulty in 0..4 })
            if (grade == "primaria") assertTrue(tasks.all { it.difficulty <= 1 })
            if (grade == "posgrado") assertTrue(tasks.all { it.difficulty >= 2 })
            if (mask != 127) {
                val firstMiss = tasks.first { it.correct == false }
                assertEquals(firstMiss.skill, tasks.last().skill)
                assertEquals(firstMiss.difficulty, tasks.last().difficulty)
                assertNotEquals(firstMiss.itemId, tasks.last().itemId)
            }
            reached += tasks.map { it.itemId }
        }
        assertEquals(105, reached.size)
    }

    @Test fun changesOneRungWithinFamilyAndDoesNotTransferAReadingMissToMath() {
        val tasks = profile(play { _, task -> task.skill != Skill.READING }).observations
        assertEquals(listOf(2, 2, 1, 2, 3, 3, 2, 2), tasks.map { it.difficulty })
        val skipped = profile(play { index, _ -> if (index == 0) null else true })
        assertEquals(2, skipped.observations[2].difficulty)
        assertEquals(setOf(Skill.READING), skipped.unassessed)
        assertNull(skipped.observations.first().explanation)
        assertEquals(Stage.LIMIT, skipped.stage)
    }

    @Test fun preferencesAndHabitsCannotChangePerformanceOrRemovePractice() {
        val none = profile(play())
        val all = profile(play(report = { it.options.indices.reversed().toList() }))
        assertEquals(none.observations, all.observations)
        assertEquals(none.signals, all.signals)
        assertTrue(all.suggestions.containsAll(none.suggestions))
        assertEquals(Preference.entries.toSet(), all.preferences.keys)
        assertEquals(Habit.entries.toSet(), all.habits.keys)
        assertTrue(none.suggestions.first().methods.containsAll(setOf(RECUPERACION_ACTIVA, REPETICION_ESPACIADA)))
        assertTrue(none.preferences.isEmpty() && none.habits.isEmpty())
    }

    @Test fun methodsAreTraceableAndMixedEvidenceDoesNotBecomeMastery() {
        val mixed = profile(play(report = { it.options.indices.toList() }) { i, _ -> i != 0 })
        assertEquals(Signal.MIXED, mixed.signals[Skill.READING])
        assertTrue(mixed.suggestions.any { it.evidenceSteps == setOf(1, 11) && METACOGNICION in it.methods })
        val misses = profile(play { _, _ -> false })
        assertEquals(Signal.REPEATED_DIFFICULTY, misses.signals[Skill.READING])
        assertEquals(Signal.TRY_WITH_HELP, misses.signals[Skill.DATA])
        assertTrue(misses.demonstrated.isEmpty())
        assertTrue(misses.suggestions.any { APRENDIZAJE_DOMINIO in it.methods && it.evidenceSteps == setOf(1, 11) })
        val recommendations = mixed.suggestions + misses.suggestions + profile(play()).suggestions
        assertEquals(PedagogicalStrategy.entries.toSet(), recommendations.flatMap { it.methods }.toSet())
        assertTrue(recommendations.all { it.evidenceSteps.isNotEmpty() && it.evidenceSteps.all { step -> step in 0..11 }
            && it.reason.isNotBlank() && it.activity.isNotBlank() && '%' !in it.reason })
    }

    @Test fun optionalSelfReportsAreNotTestsAndUnansweredIsNotWrong() {
        val empty = profile(initial)
        assertEquals(Stage.IN_PROGRESS, empty.stage)
        assertEquals(7, empty.unassessed.size)
        assertTrue(empty.suggestions.isEmpty())
        val skipped = profile(play { _, _ -> null })
        assertTrue(skipped.demonstrated.isEmpty() && skipped.toPractice.isEmpty() && skipped.suggestions.isEmpty())
        assertEquals(7, skipped.unassessed.size)
        val onlyReports = profile(play(report = { listOf(0) }) { _, _ -> null })
        assertEquals(skipped.signals, onlyReports.signals)
        assertEquals(setOf(0, 3, 6, 9), onlyReports.suggestions.flatMap { it.evidenceSteps }.toSet())
    }

    @Test fun everyInterruptionIncludingVerificationReplaysWithIdenticalOutcome() {
        val full = play(report = { listOf(1, 0) }) { i, _ -> i % 2 == 0 }
        for (length in 0..full.responses.size) {
            val cut = full.copy(responses = full.responses.take(length))
            var restored = CheckpointCodec.decode(CheckpointCodec.encode(cut))
            assertEquals(engine.resume(cut), engine.resume(restored))
            for (response in full.responses.drop(length)) restored = engine.submit(restored, response)
            assertEquals(full, restored)
            assertEquals(profile(full), profile(restored))
        }
    }

    @Test fun malformedOrStaleAnswersNeverAdvanceTheSource() {
        val full = play()
        val a = full.responses.first()
        val b = full.responses[1]
        val first = initial.copy(responses = listOf(a))
        for (bad in listOf(a, b.copy(step = -1), b.copy(promptId = "otro"), b.copy(selections = listOf(0, 1)),
            b.copy(selections = listOf(-1)), b.copy(selections = listOf(4)))) {
            assertThrows(IllegalArgumentException::class.java) { engine.submit(first, bad) }
        }
        for (bad in listOf(first.copy(version = 0), first.copy(grade = "incorrecto"), first.copy(attempt = -1),
            first.copy(responses = listOf(a.copy(selections = listOf(1, 1)))),
            first.copy(responses = listOf(b, a)), full.copy(responses = full.responses + a + b),
            full.copy(attempt = 1), full.copy(grade = "primaria"))) {
            assertThrows(IllegalArgumentException::class.java) { engine.resume(bad) }
        }
        assertThrows(IllegalArgumentException::class.java) { engine.submit(full, b) }
        assertThrows(IllegalArgumentException::class.java) { engine.repeat(first) }
        assertThrows(IllegalArgumentException::class.java) { engine.submit(engine.repeat(full), a) }
        assertEquals(listOf(a), first.responses)
    }

    @Test fun repeatedTestsKeepPreviousResultsAndExcludeUnmatchedEvidence() {
        val first = play()
        val snapshot = profile(first)
        val second = play(engine.repeat(first))
        assertEquals(snapshot, profile(first))
        assertEquals(7, engine.compare(first, second).tasks.size)
        val third = play(engine.repeat(second)) { i, _ -> i != 0 }
        assertFalse(engine.compare(second, third).tasks.any { it.skill in setOf(Skill.READING, Skill.LOGIC) })
        val fourth = play(engine.repeat(third))
        assertTrue(engine.compare(first, fourth).tasks.isEmpty())
        val seen = profile(third).observations.map { it.itemId }
        assertTrue(profile(fourth).observations.none { it.itemId in seen })
        assertThrows(IllegalArgumentException::class.java) { engine.compare(second, first) }
        assertThrows(IllegalArgumentException::class.java) { engine.compare(first, play(ProfileCheckpoint("otro", 1))) }
    }

    @Test fun transportUsesOnlyVersionLevelAttemptAndClosedSelectionsWithNoClockOrIdentity() {
        fun fields(type: Class<*>) = type.declaredFields.filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) }.map { it.name }.toSet()
        assertEquals(setOf("version", "grade", "attempt", "responses"), fields(ProfileCheckpoint::class.java))
        assertEquals(setOf("step", "promptId", "selections"), fields(Response::class.java))
        val first = play()
        val delayed = play { _, _ -> Thread.sleep(2); true }
        assertEquals(profile(first), profile(delayed))
        assertTrue(first.responses.all { it.promptId.matches(Regex("v1-decimo-0-[a-zA-Z0-9-]+")) })
    }

    @Test fun transportRejectsTruncationUnknownVersionForeignGradeAndExtraData() {
        val first = play(report = { listOf(1, 0) }).responses.first()
        val value = CheckpointCodec.encode(initial.copy(responses = listOf(first)))
        assertEquals("P1|decimo|0|1|v1-decimo-0-format:0,1", value)
        for (bad in listOf(value.substringBeforeLast('|'), value.replace("P1", "P2"),
            value.replaceFirst("decimo", "otro"), value.replace(":0,1", ":1,0"),
            "${value}|texto", value.replace(":0,1", ":9"), "x".repeat(1025))) {
            assertThrows(IllegalArgumentException::class.java) { CheckpointCodec.decode(bad) }
        }
        val max = play(ProfileCheckpoint("universitario", Int.MAX_VALUE), { it.options.indices.toList() }) { _, _ -> false }
        assertEquals(max, CheckpointCodec.decode(CheckpointCodec.encode(max)))
        assertThrows(IllegalArgumentException::class.java) { engine.repeat(max) }
    }

    @Test fun shortResultsIncludeActionAndEvidenceWithoutOverloadingTheStudent() {
        val p = profile(play(report = { it.options.indices.toList() }) { i, _ -> i != 0 })
        assertEquals(3, p.highlights.size)
        assertTrue(p.highlights.all { it in p.suggestions })
        assertTrue(p.highlights.any { it.evidenceSteps == setOf(1, 11) })
        assertTrue(p.highlights.any { it.evidenceSteps == setOf(0) })
        assertTrue(p.highlights.any { REPETICION_ESPACIADA in it.methods })
        assertTrue(profile(initial).highlights.isEmpty())
    }

    @Test fun changesDistinguishNewSelectionsFromSilenceAndDescribeConcreteKnowledge() {
        val first = play(report = { listOf(0) })
        val second = play(engine.repeat(first), report = { listOf(1) })
        val changes = engine.compare(first, second)
        assertEquals(2, changes.preferences.size)
        assertEquals(setOf(Preference.READING), changes.preferences.first().later)
        assertEquals(setOf(Habit.PLAN), changes.habits.first().earlier)
        val silent = engine.compare(second, play(engine.repeat(second)))
        assertTrue(silent.preferences.isEmpty() && silent.habits.isEmpty())
        assertEquals(2, profile(first).priorKnowledge["fracciones de una cantidad"])
        assertTrue(profile(play { _, _ -> false }).priorKnowledge.isEmpty())
    }
}
