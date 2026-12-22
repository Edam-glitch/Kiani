package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KalePracticeEvaluatorTest {
    @Test fun hidingTheLessonRemovesItsContentFromSpeechForEveryCourse() {
        for (course in PracticeCourse.entries) {
            val lesson = "${course.rule} ${course.exampleExplanation}"
            val shown = requireNotNull(KalePracticeEvaluator.openingSpeech(KaleMethod.DOMINIO, lesson, "Clase"))
            assertTrue(shown.text.endsWith(lesson.forPracticeSpeech()))
            val hidden = requireNotNull(KalePracticeEvaluator.openingSpeech(KaleMethod.DOMINIO, null, "Clase"))
            assertFalse(hidden.text.contains(lesson.forPracticeSpeech()))
            assertEquals("Escuchar recomendación", hidden.label)
        }
    }

    @Test fun openingReadsOnlyAvailableAdviceUntilTheLessonIsRevealed() {
        for (method in listOf(KaleMethod.DOMINIO, KaleMethod.ESPACIADA, KaleMethod.RECUPERACION)) {
            val hidden = requireNotNull(KalePracticeEvaluator.openingSpeech(method, null, "Clase"))
            assertEquals("Escuchar recomendación", hidden.label)
            assertEquals("Mochi recomienda ${method.label}. ${KalePracticeEvaluator.reason(method)}", hidden.text)
            val shown = requireNotNull(KalePracticeEvaluator.openingSpeech(method, "15 %", "Clase"))
            assertEquals("${hidden.text} 15 por ciento", shown.text)
        }
        org.junit.Assert.assertNull(KalePracticeEvaluator.openingSpeech(null, null, "Clase"))
        assertEquals(PracticeNarration("Clase", "15 por ciento"),
            KalePracticeEvaluator.openingSpeech(null, "15 %", "Clase"))
    }

    @Test fun reinforcementReplacesOnlyTheCompletedCourseRecommendation() {
        val saved = PracticeCourse.entries.associate {
            KalePracticeEvaluator.suggestionKey(it, "student") to KaleMethod.ESPACIADA.key
        }.toMutableMap()
        assertEquals(PracticeCourse.entries.size, saved.size)
        val course = PracticeCourse.PERCENTAGE
        val key = KalePracticeEvaluator.suggestionKey(course, "student")
        assertEquals("student:next_method", key)
        saved[key] = KalePracticeEvaluator.decide(0, 2, KaleMethod.ESPACIADA).recommendedMethod.key
        for (item in PracticeCourse.entries) {
            val stored = saved[KalePracticeEvaluator.suggestionKey(item, "student")]
            val next = KalePracticeEvaluator.savedSuggestion(stored, item, false, KaleMethod.EXPERIENCIAL)
            assertEquals(if (item == course) KaleMethod.DOMINIO else KaleMethod.ESPACIADA, next)
            assertFalse(saved.containsKey(KalePracticeEvaluator.suggestionKey(item, "other")))
        }
    }

    @Test fun savedSuggestionsMatchCompletedSessionsAndSkipTheSelectedMethod() {
        for (course in PracticeCourse.entries) {
            val selected = KaleMethod.EXPERIENCIAL
            for (key in listOf(null, "unknown", KaleMethod.DESCUBRIMIENTO.key)) {
                org.junit.Assert.assertNull(KalePracticeEvaluator.savedSuggestion(key, course, false, selected))
            }
            for (total in 2..3) for (score in 0..total) {
                val next = KalePracticeEvaluator.decide(score, total, selected).recommendedMethod
                assertTrue(!KalePracticeEvaluator.reason(next).isNullOrBlank())
                org.junit.Assert.assertEquals(next, KalePracticeEvaluator.savedSuggestion(next.key, course, false, selected))
                org.junit.Assert.assertNull(KalePracticeEvaluator.savedSuggestion(next.key, course, false, next))
            }
        }
    }

    @Test fun perfectEvidenceAdvancesWithAReviewRoute() {
        val result = KalePracticeEvaluator.decide(2, 2, KaleMethod.EXPERIENCIAL)
        assertEquals(KaleNextAction.ADVANCE, result.action)
        assertEquals(KaleMethod.ESPACIADA, result.recommendedMethod)
        assertFalse(result.message.isBlank())
        assertTrue(result.message.contains("avanzar"))
    }

    @Test fun partialEvidenceRecommendsRetrievalWithoutUsingSpeed() {
        val result = KalePracticeEvaluator.decide(1, 2, KaleMethod.AUDITIVO)
        assertEquals(KaleNextAction.PRACTICE, result.action)
        assertEquals(KaleMethod.RECUPERACION, result.recommendedMethod)
    }

    @Test fun noCorrectEvidenceReinforcesAndKeepsMasteryChoice() {
        val result = KalePracticeEvaluator.decide(0, 2, KaleMethod.DOMINIO)
        assertEquals(KaleNextAction.REINFORCE, result.action)
        assertEquals(KaleMethod.DOMINIO, result.recommendedMethod)
    }

    @Test fun impossibleCountsAreRejected() {
        listOf(-1 to 2, 3 to 2, 0 to 0).forEach { (correct, total) ->
            assert(runCatching { KalePracticeEvaluator.decide(correct, total, KaleMethod.DOMINIO) }.isFailure)
        }
    }
}
