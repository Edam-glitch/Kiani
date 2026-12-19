package com.example.data.repository

import com.example.data.model.DiagnosticOption
import com.example.data.model.DiagnosticQuestion
import com.example.data.model.LearningApproach
import org.junit.Test

class DiagnosticQuestionQualityTest {
    private fun question() = DiagnosticQuestion(
        stepIndex = 0,
        totalSteps = 7,
        categoryLabel = "Tu día",
        questionText = "¿Cómo organizarías una tarde con amigos?",
        scenarioContext = "",
        liveInsightBanner = "¡Vamos!",
        options = LearningApproach.entries.take(4).mapIndexed { i, approach ->
            DiagnosticOption(
                id = "o$i",
                text = listOf("Haría una lista", "Probaría varias ideas", "Miraría ejemplos", "Elegiría un objetivo")[i],
                approachTag = approach.key,
                correctForMiniTask = true
            )
        }
    )

    @Test fun acceptsShortDistinctQuestion() {
        DiagnosticQuestionQuality.requireUsable(question(), emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPreviouslyUnclearQuestionIgnoringPunctuationAndAccents() {
        DiagnosticQuestionQuality.requireUsable(question(), listOf("Como organizarias una tarde con amigos"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsLongOptionWithoutTruncation() {
        val q = question()
        val options = q.options.toMutableList()
        options[0] = options[0].copy(text = (1..20).joinToString(" ") { "palabra" })
        DiagnosticQuestionQuality.requireUsable(q.copy(options = options), emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicatedOptions() {
        val q = question()
        val options = q.options.toMutableList()
        options[1] = options[1].copy(text = options[0].text.uppercase())
        DiagnosticQuestionQuality.requireUsable(q.copy(options = options), emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMissingCorrectAnswerInsteadOfInventingOne() {
        val q = question()
        DiagnosticQuestionQuality.requireUsable(q.copy(options = q.options.map { it.copy(correctForMiniTask = false) }), emptyList())
    }
}
