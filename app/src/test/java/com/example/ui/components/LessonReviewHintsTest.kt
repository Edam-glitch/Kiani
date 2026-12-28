package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class LessonReviewHintsTest {
    @Test fun everyGuidedErrorHasDistinctSupportWithoutChangingScoring() {
        val ids = listOf("fractions", "equations", "budget", "savings", "water_cycle", "ecosystem",
            "main-idea", "problem_solving", "first_aid", "digital_safety", "citizenship")
        for (id in ids) {
            val source = requireNotNull(OfflineLearningLibrary.open(id))
            source.questions.forEachIndexed { index, question ->
                val cues = mutableSetOf<Pair<String, String?>>()
                for (choice in question.choices.indices) {
                    val errors = IntArray(source.questions.size) { -1 }
                    errors[index] = choice
                    val updated = source.withReviewHints(errors).questions[index]
                    assertEquals(question, updated.copy(reviewHint = question.reviewHint))
                    if (choice == question.correctIndex) assertEquals(question, updated)
                    else assertTrue("$id/$index/$choice", cues.add(reviewActivity(id, index, choice) to updated.reviewHint))
                }
            }
        }
    }

    @Test fun retryAnnouncesBothPositionsWithoutReplayingTheSolution() {
        val question = OpenMaicVerifiedFractions.lesson().questions.last()
        val prompt = retrySpeech(2, 2, 3, question.speech(false))
        assertTrue(prompt.startsWith("Repaso. Reto 2 de 2. Reto original 3. "))
        assertTrue(prompt.contains("Opción 1"))
        assertFalse(prompt.contains("La respuesta correcta"))
        assertFalse(prompt.contains(question.explanation))
        assertTrue(retrySpeech(1, 1, 3, question.speech(true))
            .startsWith("Repaso. Reto 1 de 1. Reto original 3. La respuesta correcta"))
    }

    @Test fun reviewReadsContextAndSolutionWithoutListingDistractors() {
        val reading = OpenMaicVerifiedMainIdea.lesson().questions.first()
        val script = reading.reviewSpeech()
        assertTrue(script.startsWith("${reading.passage} ${reading.prompt}"))
        assertTrue(script.contains(reading.choices[reading.correctIndex]))
        assertTrue(script.endsWith(reading.explanation))
        assertFalse(script.contains("Opción 1"))
        assertTrue(reading.speech(false).contains("Opción 1"))
        assertTrue(OpenMaicVerifiedFractions.lesson().questions.first().reviewSpeech()
            .contains("La respuesta correcta es dos cuartos."))
        assertTrue(OpenMaicVerifiedEquations.lesson().questions[1].reviewSpeech()
            .contains("4 por 5 menos 3 igual a 17"))
    }

    @Test fun spokenHelpKeepsThePassageAndOnlyAddsHintsOnRetry() {
        for (id in listOf("main-idea", "ecosystem", "water_cycle")) {
            val lesson = requireNotNull(OfflineLearningLibrary.open(id))
            val question = lesson.questions.first()
            val passage = requireNotNull(question.passage).replace(" → ", ", luego ")
            assertEquals("Concepto. $passage", lesson.conceptWithContext(question, false, "Concepto."))
            assertEquals("${question.reviewHint} Concepto. $passage",
                lesson.conceptWithContext(question, true, "Concepto."))
            assertEquals("Concepto.", lesson.conceptWithContext(lesson.questions.last(), false, "Concepto."))
        }
    }

    @Test fun onlyPendingQuestionsReceiveAdvice() {
        for (card in OfflineLearningLibrary.cards) {
            val lesson = requireNotNull(OfflineLearningLibrary.open(card.id))
            assertNull(lesson.reviewAdvice(intArrayOf()))
            val all = lesson.reviewAdvice(intArrayOf(2, 0, 1, 2))
            val hints = lesson.questions.map { requireNotNull(it.reviewHint) }
            assertEquals(3, hints.distinct().size)
            assertEquals(hints.mapIndexed { i, hint -> "Reto ${i + 1}. $hint" }.joinToString(" "), all)
            assertEquals("Reto 2. ${hints[1]}", lesson.reviewAdvice(intArrayOf(-1, 1, 99)))
        }
    }
}
