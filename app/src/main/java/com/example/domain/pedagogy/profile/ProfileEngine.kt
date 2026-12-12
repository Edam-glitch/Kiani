package com.example.domain.pedagogy.profile

import com.example.data.model.EducationLevels
import com.example.domain.pedagogy.profile.Skill.*

/** Replay is the only way to derive the next prompt, keys, or observations.
 * Persist the returned checkpoint atomically before rendering the next prompt.
 */
object ProfileEngine {
    const val MAX_STEPS = 12

    private data class Band(val initial: Int, val range: IntRange)

    private fun band(grade: String) = when (EducationLevels.requireValid(grade)) {
        "primaria" -> Band(0, 0..1)
        "secundaria" -> Band(1, 0..2)
        "decimo" -> Band(2, 1..3)
        "undecimo", "tecnico" -> Band(3, 1..4)
        "universitario" -> Band(3, 2..4)
        "posgrado" -> Band(4, 2..4)
        "autodidacta", "otro" -> Band(1, 0..4)
        else -> error("Falta revisar el nuevo nivel educativo.")
    }

    private val formats = listOf(Preference.VISUAL, Preference.READING, Preference.AUDIO,
        Preference.EXAMPLE, Preference.STORY)
    private val participation = listOf(Preference.EXPLORE, Preference.EXPERIMENT, Preference.PROBLEM,
        Preference.TOGETHER, Preference.AUTONOMY)
    private val studying = listOf(Habit.PLAN, Habit.REVIEW, Habit.CHECK, Habit.STRATEGY)
    private val difficulty = listOf(Habit.NOTICE, Habit.HELP, Habit.PERSIST)

    private data class Turn(
        val prompt: Prompt,
        val preferences: List<Preference> = emptyList(),
        val habits: List<Habit> = emptyList(),
        val challenge: Challenge? = null
    )

    private fun interests(id: String, text: String, options: List<Preference>) = Turn(
        Prompt(id, Dimension.PREFERENCE, Format.STORY, text, options.map { it.description }, options.size),
        preferences = options
    )

    private fun routines(id: String, text: String, options: List<Habit>) = Turn(
        Prompt(id, Dimension.HABIT, Format.CHOICE, text, options.map { it.description }, options.size),
        habits = options
    )

    private fun family(skill: Skill) = when (skill) {
        READING, LOGIC, SITUATION -> 0
        MATH, PATTERN, APPLICATION -> 1
        DATA -> 2
    }

    private class Replay(val grade: String, val attempt: Int) {
        val band = band(grade)
        val observations = mutableListOf<Observation>()
        val preferences = mutableMapOf<Preference, Int>()
        val habits = mutableMapOf<Habit, Int>()

        private fun challenge(skill: Skill): Turn {
            // Change one rung at a time, only within related activities. A skip is neutral.
            val level = observations.filter { family(it.skill) == family(skill) }
                .fold(band.initial) { current, evidence ->
                    val delta = when (evidence.correct) { true -> 1; false -> -1; null -> 0 }
                    (current + delta).coerceIn(band.range)
                }
            val task = ChallengeBank.get(skill, level, attempt % 3)
            return Turn(task.prompt, challenge = task)
        }

        private fun verification(): Turn? {
            // A second context at the same difficulty distinguishes an isolated miss
            // from repeated difficulty. Never force a skipped activity back on the learner.
            val miss = observations.firstOrNull { it.correct == false } ?: return null
            val task = ChallengeBank.get(miss.skill, miss.difficulty, (attempt % 3 + 2) % 3)
            return Turn(task.prompt, challenge = task)
        }

        fun turn(step: Int): Turn? {
            val turn = when (step) {
                0 -> interests("format", "Vas a descubrir cómo funciona una huerta. ¿Cómo te gustaría empezar?", formats)
                1 -> challenge(READING)
                2 -> challenge(MATH)
                3 -> routines("study", "Piensa en la última vez que estudiaste. ¿Qué sueles hacer?", studying)
                4 -> challenge(LOGIC)
                5 -> challenge(DATA)
                6 -> interests("participation", "Hay una misión en la feria de ciencias. ¿Cómo te gustaría participar?", participation)
                7 -> challenge(PATTERN)
                8 -> challenge(APPLICATION)
                9 -> routines("support", "Cuando algo se complica, ¿qué haces a veces?", difficulty)
                10 -> challenge(SITUATION)
                11 -> verification() ?: return null
                else -> return null
            }
            return turn.copy(prompt = turn.prompt.copy(id = "v1-$grade-$attempt-${turn.prompt.id}"))
        }

        fun accept(step: Int, response: Response) {
            val turn = requireNotNull(turn(step)) { "Este recorrido ya terminó." }
            val p = turn.prompt
            val picks = response.selections
            require(response.step == step && response.promptId == p.id) { "Respuesta fuera de turno." }
            require(picks.size <= p.maxSelections && picks.distinct().size == picks.size &&
                picks.all { it in p.options.indices }) { "Selección no válida." }
            val challenge = turn.challenge
            if (challenge != null) {
                observations += Observation(
                    step, challenge.prompt.id, challenge.skill, challenge.difficulty, challenge.concept,
                    picks.singleOrNull()?.let { it == challenge.key },
                    challenge.explanation.takeIf { picks.isNotEmpty() }
                )
            } else {
                for (index in picks.sorted()) {
                    turn.preferences.getOrNull(index)?.let { preferences[it] = step }
                    turn.habits.getOrNull(index)?.let { habits[it] = step }
                }
            }
        }
    }

    private fun replay(checkpoint: ProfileCheckpoint): Replay {
        require(checkpoint.version == 1 && checkpoint.attempt >= 0 && checkpoint.responses.size <= MAX_STEPS)
        return Replay(checkpoint.grade, checkpoint.attempt).apply {
            checkpoint.responses.forEachIndexed(::accept)
        }
    }

    fun resume(checkpoint: ProfileCheckpoint): ProfileState {
        val replay = replay(checkpoint)
        val prompt = replay.turn(checkpoint.responses.size)?.prompt
        val stage = when {
            prompt != null -> Stage.IN_PROGRESS
            replay.observations.all { it.correct == true } -> Stage.COVERED
            else -> Stage.LIMIT
        }
        val profile = EducationalProfile(
            checkpoint.grade, checkpoint.attempt, stage,
            replay.preferences.toMap(), replay.habits.toMap(), replay.observations.toList(),
            Recommendations.make(replay.observations, replay.preferences, replay.habits)
        )
        return ProfileState(prompt, profile)
    }

    fun submit(checkpoint: ProfileCheckpoint, response: Response): ProfileCheckpoint {
        val replay = replay(checkpoint)
        replay.accept(checkpoint.responses.size, response)
        return checkpoint.copy(responses = (checkpoint.responses + response).map { it.copy(selections = it.selections.sorted()) })
    }

    fun repeat(completed: ProfileCheckpoint): ProfileCheckpoint {
        require(resume(completed).next == null && completed.attempt < Int.MAX_VALUE)
        return ProfileCheckpoint(completed.grade, completed.attempt + 1)
    }

    /** Descriptive pairs only. No growth score across different tasks, levels or repeated items. */
    fun compare(earlier: ProfileCheckpoint, later: ProfileCheckpoint): ProfileChanges {
        val before = resume(earlier).profile
        val after = resume(later).profile
        require(before.grade == after.grade && before.attempt < after.attempt)
        val tasks = Skill.entries.mapNotNull { skill ->
            val a = before.observations.singleOrNull { it.skill == skill } ?: return@mapNotNull null
            val b = after.observations.singleOrNull { it.skill == skill } ?: return@mapNotNull null
            if (a.correct == null || b.correct == null || a.difficulty != b.difficulty || a.itemId == b.itemId)
                return@mapNotNull null
            SkillComparison(skill, a, b)
        }
        return ProfileChanges(tasks, changes(before.preferences, after.preferences), changes(before.habits, after.habits))
    }

    private fun <T> changes(before: Map<T, Int>, after: Map<T, Int>): List<ReportChange<T>> =
        before.values.intersect(after.values.toSet()).mapNotNull { step ->
            val a = before.filterValues { it == step }.keys
            val b = after.filterValues { it == step }.keys
            if (a == b) null else ReportChange(step, a, b)
        }
}
