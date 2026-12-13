package com.example.domain.pedagogy.profile

import com.example.domain.pedagogy.PedagogicalStrategy

/** Explicit, optional requests for this consultation only. Never infer a condition from a choice. */
enum class RequestedSupport { SHORT_STEPS, READ_ALOUD, MORE_EXAMPLES, QUIET_PRESENTATION }

enum class LessonSource { PRELOADED, ON_REQUEST }

data class SkillEvidence(
    val skill: Skill,
    val concept: String,
    val difficulty: Int,
    val resolved: Boolean,
    val activity: Int
)

data class JustifiedPractice(
    val methods: Set<PedagogicalStrategy>,
    val activity: String,
    val reason: String,
    val sources: Set<Int>
)

data class EvidenceChange(val skill: Skill, val earlierResolved: Boolean, val nowResolved: Boolean)
/** ReportChange.step here is the visible activity number, like SkillEvidence.activity. */
data class LearningChanges(
    val comparable: List<EvidenceChange>,
    val preferences: List<ReportChange<Preference>>,
    val habits: List<ReportChange<Habit>>
)

/** Local projection for either lesson source. Not a network payload or authorization to share. */
data class LessonBrief(
    val source: LessonSource,
    val focus: Skill,
    val preferences: Set<Preference>,
    val requests: Set<RequestedSupport>,
    val observations: List<SkillEvidence>,
    val signal: Signal,
    val practice: List<JustifiedPractice>
)

/** A fresh, revisable view. Only one-based activity numbers leave the evidence projection. */
class LearningProfileOutput private constructor(
    val preferences: Set<Preference>,
    val studyHabits: Set<Habit>,
    val selfRegulation: Set<Habit>,
    val requests: Set<RequestedSupport>,
    val evidence: List<SkillEvidence>,
    val signals: Map<Skill, Signal>,
    val practice: List<JustifiedPractice>,
    val changes: LearningChanges?
) {
    val priorKnowledge get() = evidence.filter { it.resolved }.map { it.concept }.toSet()
    val demonstrated get() = evidence.filter { it.resolved }
    val toReview get() = evidence.filterNot { it.resolved }
    val insufficient get() = signals.filterValues { it == Signal.UNSEEN || it == Signal.MIXED }.keys

    fun forLesson(source: LessonSource, focus: Skill): LessonBrief {
        val examples = evidence.filter { it.skill == focus }
        val numbers = examples.map { it.activity }.toSet()
        // Do not expose evidence from unrelated activities or a history of past attempts.
        val relevant = practice.filter { it.sources.isNotEmpty() && numbers.containsAll(it.sources) }
        return LessonBrief(source, focus, preferences.toSet(), requests.toSet(), examples,
            signals.getValue(focus), relevant)
    }

    companion object {
        /** The host must verify same ownership and confirmed status before invoking this projection. */
        internal fun project(
            current: ProfileCheckpoint,
            previous: ProfileCheckpoint? = null,
            requested: Set<RequestedSupport> = emptySet()
        ): LearningProfileOutput {
            fun confirmed(checkpoint: ProfileCheckpoint): EducationalProfile {
                val state = ProfileEngine.resume(checkpoint)
                require(state.next == null && checkpoint.responses.any { it.selections.isNotEmpty() })
                return state.profile
            }
            val profile = confirmed(current)
            val changes = previous?.let {
                confirmed(it)
                val diff = ProfileEngine.compare(it, current)
                LearningChanges(diff.tasks.map { pair ->
                    EvidenceChange(pair.skill, pair.earlier.correct == true, pair.later.correct == true)
                }, diff.preferences.map { change -> change.copy(step = change.step + 1) },
                    diff.habits.map { change -> change.copy(step = change.step + 1) })
            }
            val reflection = setOf(Habit.CHECK, Habit.NOTICE, Habit.HELP, Habit.PERSIST)
            val observations = profile.observations.mapNotNull { observation ->
                observation.correct?.let { resolved ->
                    SkillEvidence(observation.skill, observation.concept, observation.difficulty,
                        resolved, observation.step + 1)
                }
            }
            val ideas = profile.suggestions.map { suggestion ->
                JustifiedPractice(suggestion.methods.toSet(), suggestion.activity, suggestion.reason,
                    suggestion.evidenceSteps.map { it + 1 }.toSet())
            }
            return LearningProfileOutput(profile.preferences.keys.toSet(), profile.habits.keys - reflection,
                profile.habits.keys.intersect(reflection), requested.toSet(), observations,
                profile.signals.toMap(), ideas, changes)
        }
    }
}
