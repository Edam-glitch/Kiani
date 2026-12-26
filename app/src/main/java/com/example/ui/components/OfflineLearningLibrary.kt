package com.example.ui.components

/** Original, short, ungraded content. No network, profile, personal data or reward writes. */
internal object OfflineLearningLibrary {
    const val VERSION = 1
    data class Card(val id: String, val area: String, val title: String, val summary: String,
        val recall: com.example.domain.pedagogy.LessonRecall)
    data class Question(val prompt: String, val choices: List<String>, val correctIndex: Int, val explanation: String,
        val passage: String? = null, val reviewHint: String? = null
    ) {
        init {
            require(choices.size in 2..4 && choices.distinct().size == choices.size)
            require(correctIndex in choices.indices && prompt.isNotBlank() && explanation.isNotBlank())
        }
    }
    data class Lesson(val card: Card, val intro: String, val example: String, val questions: List<Question>) {
        fun conceptWithContext(question: Question, retrying: Boolean, concept: String): String =
            listOfNotNull(
                question.reviewHint.takeIf { retrying },
                concept,
                question.passage?.replace(" → ", ", luego ")
            ).joinToString(" ")

        fun reviewAdvice(missed: IntArray): String? =
            retryOrder(missed).asList().mapNotNull { index ->
                questions[index].reviewHint?.let { "Reto ${index + 1}. $it" }
            }.joinToString(" ").ifEmpty { null }

        fun retryOrder(missed: IntArray): IntArray =
            questions.indices.filter { it in missed }.toIntArray()

        fun retrySummary(initial: IntArray, remaining: IntArray): String {
            val original = retryOrder(initial)
            val corrected = original.filterNot { it in remaining }
            val resolved = questions.size - original.size + corrected.size
            val progress = "Retos resueltos desde el inicio: $resolved de ${questions.size}."
            if (corrected.isEmpty()) return progress
            val numbers = corrected.joinToString(", ") { (it + 1).toString() }
            return "$progress Retos corregidos en los repasos: $numbers."
        }

        init { require(questions.size in 2..5 && intro.isNotBlank() && example.isNotBlank()) }
    }
    val cards = listOf(
        OpenMaicVerifiedFractions.card,
        OpenMaicVerifiedMainIdea.card,
        OpenMaicVerifiedWaterCycle.card,
        OpenMaicVerifiedEcosystem.card,
        OpenMaicVerifiedEquations.card,
        OpenMaicVerifiedBudget.card,
        OpenMaicVerifiedSavings.card,
        OpenMaicVerifiedCitizenship.card,
        OpenMaicVerifiedFirstAid.card,
        OpenMaicVerifiedProblemSolving.card,
        OpenMaicVerifiedDigitalSafety.card
    )

    fun orderedCards(recommendedId: String?): List<Card> =
        if (recommendedId == null) cards else cards.sortedByDescending { it.id == recommendedId }

    fun open(id: String): Lesson? {
        if (cards.none { it.id == id }) return null
        return when (id) {
            "equations" -> OpenMaicVerifiedEquations.lesson()
            "savings" -> OpenMaicVerifiedSavings.lesson()
            "digital_safety" -> OpenMaicVerifiedDigitalSafety.lesson()
            "citizenship" -> OpenMaicVerifiedCitizenship.lesson()
            "first_aid" -> OpenMaicVerifiedFirstAid.lesson()
            "problem_solving" -> OpenMaicVerifiedProblemSolving.lesson()
            "budget" -> OpenMaicVerifiedBudget.lesson()
            "fractions" -> OpenMaicVerifiedFractions.lesson()
            "main-idea" -> OpenMaicVerifiedMainIdea.lesson()
            "water_cycle" -> OpenMaicVerifiedWaterCycle.lesson()
            "ecosystem" -> OpenMaicVerifiedEcosystem.lesson()
            else -> null
        }
    }
}
