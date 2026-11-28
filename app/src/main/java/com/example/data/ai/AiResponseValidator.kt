package com.example.data.ai

import com.example.data.model.ActivityKind
import com.example.data.model.AdaptiveMinigame
import com.example.data.model.DiagnosticOption
import com.example.data.model.DiagnosticQuestion
import com.example.data.model.GeneratedLesson
import com.example.data.model.LearningApproach
import com.example.data.model.LearningProfileAnalysis
import com.example.data.model.LessonActivity
import com.example.data.model.MinigameRound
import com.example.data.model.OpenAnswerGrade
import com.example.data.model.OrganizedTopicDraft
import com.example.domain.pedagogy.SubjectCurriculumCatalog
import kotlin.math.roundToInt

/**
 * Validates and normalizes structured AI payloads returned by Gemini before they reach UI or Firestore.
 * Guarantees type safety, non-empty options, exact answer alignment, and safe Colombian grading ranges.
 */
object AiResponseValidator {

    fun validateDiagnosticQuestion(question: DiagnosticQuestion): DiagnosticQuestion {
        require(question.questionText.trim().length >= 6) {
            "La pregunta generada por la IA no tiene contenido válido."
        }
        val cleanOptions = question.options
            .mapNotNull { opt ->
                val text = opt.text.trim()
                if (text.isBlank()) null
                else opt.copy(
                    id = opt.id.trim().ifBlank { "opt_${text.hashCode()}" },
                    text = text.take(220),
                    approachTag = LearningApproach.fromKey(opt.approachTag).key
                )
            }
            .distinctBy { it.text.lowercase() }
            .take(4)

        require(cleanOptions.size >= 2) {
            "La pregunta generada no incluyó suficientes opciones válidas."
        }

        require(cleanOptions.any { it.correctForMiniTask }) {
            "La pregunta generada no contiene una respuesta válida."
        }
        require(cleanOptions.map { it.id }.distinct().size == cleanOptions.size) {
            "La pregunta generada contiene opciones duplicadas."
        }

        return question.copy(
            categoryLabel = question.categoryLabel.trim().take(60).ifBlank { "Reto adaptativo" },
            questionText = question.questionText.trim().take(420),
            scenarioContext = question.scenarioContext.trim().take(500),
            liveInsightBanner = question.liveInsightBanner.trim().take(240)
                .ifBlank { "¡Genial! Cada respuesta nos ayuda a conocer mejor cómo aprendes." },
            options = cleanOptions
        )
    }

    fun validateProfileAnalysis(analysis: LearningProfileAnalysis): LearningProfileAnalysis {
        val primary = LearningApproach.fromKey(analysis.primaryApproach).key
        val secondary = analysis.secondaryApproaches
            .map { LearningApproach.fromKey(it).key }
            .distinct()
            .filter { it != primary }
            .take(4)
            .ifEmpty { listOf(LearningApproach.entries.first { it.key != primary }.key) }

        val cleanScores = analysis.approachScores.entries
            .associate { (k, v) -> LearningApproach.fromKey(k).key to v.coerceIn(15L, 99L) }
            .toMutableMap()
        if (primary !in cleanScores) {
            cleanScores[primary] = 84L
        }

        return analysis.copy(
            primaryApproach = primary,
            secondaryApproaches = secondary,
            approachScores = cleanScores,
            strengths = analysis.strengths.map { it.trim().take(160) }.filter { it.isNotBlank() }.distinct().take(5),
            strategies = analysis.strategies.map { it.trim().take(160) }.filter { it.isNotBlank() }.distinct().take(5),
            explanation = analysis.explanation.trim().take(1400)
                .ifBlank { "Tu perfil combina diferentes estrategias educativas y evolucionará continuamente con tu práctica." },
            confidencePercent = analysis.confidencePercent.coerceIn(55L, 96L)
        )
    }

    fun validateTopicDrafts(drafts: List<OrganizedTopicDraft>): List<OrganizedTopicDraft> {
        return drafts
            .mapNotNull { draft ->
                val title = draft.title.trim().take(115)
                if (title.isBlank()) return@mapNotNull null
                val lessons = draft.lessonTitles
                    .map { it.trim().take(100) }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(6)
                    .ifEmpty {
                        listOf(
                            "Bases clave de $title",
                            "Práctica guiada",
                            "Aplicación en situaciones reales",
                            "Reto integrador"
                        )
                    }
                draft.copy(
                    title = title,
                    subject = SubjectCurriculumCatalog.normalizeSubject(draft.subject),
                    summary = draft.summary.trim().take(580),
                    recommendedApproach = LearningApproach.fromKey(draft.recommendedApproach).key,
                    lessonTitles = lessons
                )
            }
            .distinctBy { it.title.lowercase() }
            .take(5)
    }

    fun validateLesson(lesson: GeneratedLesson): GeneratedLesson {
        val validActivities = lesson.activities.map { validateActivity(it) ?: error("Una actividad contiene una clave o estructura inválida.") }
        require(validActivities.isNotEmpty()) {
            "La IA no devolvió actividades válidas para la lección."
        }
        return lesson.copy(
            lessonTitle = lesson.lessonTitle.trim().take(120).ifBlank { lesson.topicTitle },
            estimatedMinutes = lesson.estimatedMinutes.coerceIn(3, 7),
            microIntroTitle = lesson.microIntroTitle.trim().take(100).ifBlank { lesson.lessonTitle },
            microIntroBody = lesson.microIntroBody.trim().take(650),
            colombianExample = lesson.colombianExample.trim().take(500),
            petEncouragement = lesson.petEncouragement.trim().take(240)
                .ifBlank { "¡Vamos paso a paso, tú puedes con esto!" },
            activities = validActivities
        )
    }

    private fun validateActivity(activity: LessonActivity): LessonActivity? {
        val prompt = activity.prompt.trim().take(420)
        if (prompt.isBlank()) return null

        val cleanHint = activity.hint.trim().take(280)
            .ifBlank { "Revisa el concepto clave y relaciónalo con el ejemplo." }
        val cleanExp = activity.explanation.trim().take(480)
            .ifBlank { "Excelente oportunidad para afianzar este principio." }
        val cleanAlt = activity.alternativeExample.trim().take(400)

        return when (activity.kind) {
            ActivityKind.MULTIPLE_CHOICE, ActivityKind.CASE_SCENARIO -> {
                val opts = activity.options.map { it.trim() }
                if (opts.size !in 2..4 || opts.any { it.isBlank() } || opts.distinctBy { it.lowercase() }.size != opts.size) return null
                val exactMatch = opts.firstOrNull { it.equals(activity.correctAnswer.trim(), ignoreCase = true) }
                    ?: return null
                activity.copy(
                    prompt = prompt,
                    contextCard = activity.contextCard.trim().take(500),
                    options = opts,
                    correctAnswer = exactMatch,
                    hint = cleanHint,
                    explanation = cleanExp,
                    alternativeExample = cleanAlt
                )
            }
            ActivityKind.TRUE_FALSE -> {
                val ans = when (activity.correctAnswer.trim().lowercase()) {
                    "falso", "false" -> "Falso"
                    "verdadero", "true" -> "Verdadero"
                    else -> return null
                }
                activity.copy(
                    prompt = prompt,
                    contextCard = activity.contextCard.trim().take(500),
                    options = listOf("Verdadero", "Falso"),
                    correctAnswer = ans,
                    hint = cleanHint,
                    explanation = cleanExp,
                    alternativeExample = cleanAlt
                )
            }
            ActivityKind.ORDER_STEPS -> {
                val opts = activity.options.map { it.trim() }.filter { it.isNotBlank() }.distinct()
                if (opts.size < 2) return null
                val expectedOrder = activity.correctAnswer.split("|").map { it.trim() }.filter { it.isNotBlank() }
                val safeCorrect = if (expectedOrder.size == opts.size && expectedOrder.toSet() == opts.toSet()) {
                    expectedOrder.joinToString("|")
                } else return null
                activity.copy(
                    prompt = prompt,
                    contextCard = activity.contextCard.trim().take(500),
                    options = opts,
                    correctAnswer = safeCorrect,
                    hint = cleanHint,
                    explanation = cleanExp,
                    alternativeExample = cleanAlt
                )
            }
            ActivityKind.MATCH_PAIRS -> {
                val pairs = activity.matchPairs
                    .map { it.copy(left = it.left.trim(), right = it.right.trim()) }
                    .filter { it.left.isNotBlank() && it.right.isNotBlank() }
                    .distinctBy { it.left.lowercase() }
                if (pairs.size < 2 || pairs.size != activity.matchPairs.size ||
                    pairs.map { it.right.lowercase() }.distinct().size != pairs.size) return null
                activity.copy(
                    prompt = prompt,
                    contextCard = activity.contextCard.trim().take(500),
                    options = emptyList(),
                    matchPairs = pairs,
                    correctAnswer = "match",
                    hint = cleanHint,
                    explanation = cleanExp,
                    alternativeExample = cleanAlt
                )
            }
            ActivityKind.FILL_BLANK -> {
                val answer = activity.correctAnswer.trim()
                if (answer.isBlank()) return null
                activity.copy(
                    prompt = prompt,
                    contextCard = activity.contextCard.trim().take(500),
                    options = activity.options.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(4),
                    correctAnswer = answer,
                    hint = cleanHint,
                    explanation = cleanExp,
                    alternativeExample = cleanAlt
                )
            }
            ActivityKind.OPEN_ENDED -> {
                if (activity.correctAnswer.isBlank()) return null
                activity.copy(
                    prompt = prompt,
                    contextCard = activity.contextCard.trim().take(500),
                    options = emptyList(),
                    correctAnswer = activity.correctAnswer.trim(),
                    hint = cleanHint,
                    explanation = cleanExp,
                    alternativeExample = cleanAlt
                )
            }
        }
    }

    fun validateOpenAnswerGrade(grade: OpenAnswerGrade, passingGrade: Double): OpenAnswerGrade {
        require(grade.scoreOutOfFive.isFinite() && grade.scoreOutOfFive in 0.0..5.0) { "Calificación inválida." }
        require(passingGrade.isFinite() && passingGrade in 0.0..5.0) { "Umbral de aprobación inválido." }
        val rounded = (grade.scoreOutOfFive * 10.0).roundToInt() / 10.0
        return grade.copy(
            scoreOutOfFive = rounded,
            understood = rounded >= passingGrade,
            feedback = grade.feedback.trim().take(600)
                .ifBlank { "Buen ejercicio de reflexión sobre el tema." },
            improvementTip = grade.improvementTip.trim().take(300),
            alternativeExample = grade.alternativeExample.trim().take(360)
        )
    }

    fun validateMinigame(game: AdaptiveMinigame): AdaptiveMinigame {
        val validRounds = game.rounds.map { r ->
            val prompt = r.prompt.trim().take(360)
            val opts = r.options.map { it.trim() }
            require(prompt.isNotBlank() && opts.size in 2..4 && opts.none { it.isBlank() } && opts.distinctBy { it.lowercase() }.size == opts.size) { "Ronda inválida." }
            val correct = opts.firstOrNull { it.equals(r.correctOption.trim(), ignoreCase = true) } ?: error("La ronda no contiene una clave válida.")
            MinigameRound(
                prompt = prompt,
                petActionCue = r.petActionCue.trim().take(180).ifBlank { "¡Tú puedes con esta ronda!" },
                options = opts,
                correctOption = correct,
                feedbackWin = r.feedbackWin.trim().take(260).ifBlank { "¡Excelente jugada!" },
                feedbackTryAgain = r.feedbackTryAgain.trim().take(260).ifBlank { "¡Casi! Revisa la idea clave y sigue." }
            )
        }
        require(validRounds.isNotEmpty()) { "El minijuego generado no contiene rondas válidas." }
        return game.copy(
            title = game.title.trim().take(90).ifBlank { "Reto de ${game.topicTitle}" },
            gameModeLabel = game.gameModeLabel.trim().take(70),
            storyIntro = game.storyIntro.trim().take(360),
            rounds = validRounds
        )
    }
}
