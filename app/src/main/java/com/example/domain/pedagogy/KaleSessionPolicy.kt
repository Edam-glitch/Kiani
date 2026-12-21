package com.example.domain.pedagogy

/**
 * Session pace is expressed as an amount of reviewed work, never as a timer.
 * AUTO may recommend a brief microlearning session; the learner can always
 * choose a complete session and no choice changes accessibility settings.
 */
internal enum class KalePaceChoice(val key: String, val label: String) {
    AUTO("auto", "Automático"),
    BRIEF("brief", "Breve"),
    COMPLETE("complete", "Completo");

    companion object {
        fun fromKey(raw: String?): KalePaceChoice =
            entries.firstOrNull { it.key == raw } ?: AUTO
    }
}

/**
 * Challenge choices select only reviewed exercises. They are temporary routes,
 * not ability labels, and AUTO reacts to correctness without measuring time.
 */
internal enum class KaleChallengeChoice(val key: String, val label: String) {
    AUTO("auto", "Automático"),
    SUPPORT("support", "Con apoyo"),
    STANDARD("standard", "Estándar"),
    CHALLENGE("challenge", "Desafío");

    companion object {
        fun fromKey(raw: String?): KaleChallengeChoice =
            entries.firstOrNull { it.key == raw } ?: AUTO
    }
}

internal data class KaleSessionPlan(
    val pace: KalePaceChoice,
    val challenge: KaleChallengeChoice,
    val maxStage: Int,
    val description: String
) {
    init {
        require(maxStage in 2..3)
    }

    fun bestKey(scope: String) = "$scope:best:$maxStage"

    fun previousBest(stored: Int, legacy: Int): Int? {
        // Only three correct answers establish the length of an old attempt.
        if (maxStage == 3 && legacy == 3) return 3
        return stored.takeIf { it in 0..maxStage }
    }

    fun first(course: PracticeCourse, reviewLevel: Int?): CheckedPracticeExercise = when (challenge) {
        KaleChallengeChoice.AUTO -> course.first(reviewLevel)
        // Reserve the level-specific follow-up for the second challenge.
        KaleChallengeChoice.SUPPORT, KaleChallengeChoice.STANDARD -> course.first(null)
        KaleChallengeChoice.CHALLENGE -> course.first(2)
    }

    fun followUp(course: PracticeCourse, firstCorrect: Boolean): CheckedPracticeExercise = when (challenge) {
        KaleChallengeChoice.SUPPORT -> course.next(false)
        KaleChallengeChoice.CHALLENGE -> course.next(true)
        KaleChallengeChoice.AUTO, KaleChallengeChoice.STANDARD -> course.next(firstCorrect)
    }
}

internal object KaleSessionPolicy {
    fun plan(
        method: KaleMethod,
        paceChoice: KalePaceChoice = KalePaceChoice.AUTO,
        challengeChoice: KaleChallengeChoice = KaleChallengeChoice.AUTO
    ): KaleSessionPlan {
        val effectivePace = when (paceChoice) {
            KalePaceChoice.AUTO ->
                if (method == KaleMethod.MICROAPRENDIZAJE) KalePaceChoice.BRIEF
                else KalePaceChoice.COMPLETE
            else -> paceChoice
        }
        val stages = if (effectivePace == KalePaceChoice.BRIEF) 2 else 3
        val paceText = if (stages == 2)
            "Dos retos revisados, sin límite de tiempo."
        else "Tres retos revisados, sin límite de tiempo."
        val challengeText = when (challengeChoice) {
            KaleChallengeChoice.AUTO -> "La práctica ajusta el segundo reto solo según tus respuestas."
            KaleChallengeChoice.SUPPORT -> "Usa ejercicios de refuerzo elegidos por ti."
            KaleChallengeChoice.STANDARD -> "Mantiene el recorrido estándar elegido por ti."
            KaleChallengeChoice.CHALLENGE -> "Usa ejercicios de desafío elegidos por ti."
        }
        return KaleSessionPlan(effectivePace, challengeChoice, stages, "$paceText $challengeText")
    }
}
