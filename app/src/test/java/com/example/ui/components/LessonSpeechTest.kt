package com.example.ui.components

import org.junit.Assert.*
import com.example.domain.pedagogy.KaleMediaMode
import org.junit.Test

class LessonSpeechTest {
    @Test fun resultSpeechSeparatesRoundAndCumulativeProgressWithoutSolutions() {
        val initial = intArrayOf(0, 2)
        for (card in OfflineLearningLibrary.cards) {
            val lesson = requireNotNull(OfflineLearningLibrary.open(card.id))
            assertEquals("Práctica completada. En esta ronda acertaste 1 de 3. Puedes repetir los 2 retos pendientes.",
                lesson.resultSpeech(3, intArrayOf(), initial))
            assertEquals("Repaso completado. En esta ronda acertaste 1 de 2. " +
                "En la primera ronda acertaste 1 de 3. El repaso no cambia tu nota ni tus Koins. " +
                "Retos resueltos desde el inicio: 2 de 3. Retos corregidos en los repasos: 1. " +
                "Puedes repetir el reto pendiente.", lesson.resultSpeech(2, initial, intArrayOf(2)))
            assertEquals("Repaso completado. En esta ronda acertaste 1 de 1. " +
                "En la primera ronda acertaste 1 de 3. El repaso no cambia tu nota ni tus Koins. " +
                "Retos resueltos desde el inicio: 3 de 3. Retos corregidos en los repasos: 1, 3. " +
                "Has resuelto todos los retos.", lesson.resultSpeech(1, initial, intArrayOf()))
        }
    }

    @Test fun conceptSpeechDoesNotDependOnTheExampleOrAnswerKey() {
        for (card in OfflineLearningLibrary.cards) {
            val lesson = requireNotNull(OfflineLearningLibrary.open(card.id))
            val altered = lesson.copy(example = "Ejemplo oculto", questions = lesson.questions.map {
                it.copy(correctIndex = (it.correctIndex + 1) % it.choices.size, explanation = "Solución oculta")
            })
            assertTrue(lesson.conceptSpeech().isNotBlank())
            assertEquals(lesson.conceptSpeech(), altered.conceptSpeech())
        }
    }

    @Test fun manualOrderKeepsTheAudioPlacementAndOverridesLateAdvice() {
        for (mode in KaleMediaMode.entries + listOf(null)) {
            assertEquals(mode, lessonOrder(mode, null))
            val reading = mode == KaleMediaMode.EXAMPLE || mode == KaleMediaMode.TEXT
            assertEquals(if (reading) KaleMediaMode.EXAMPLE else KaleMediaMode.NARRATED_EXAMPLE,
                lessonOrder(mode, true))
            assertEquals(if (reading) KaleMediaMode.TEXT else KaleMediaMode.VOICE,
                lessonOrder(mode, false))
        }
    }

    @Test fun preferredOrderMatchesSpeechForAllLessons() {
        for (card in OfflineLearningLibrary.cards) {
            val lesson = requireNotNull(OfflineLearningLibrary.open(card.id))
            assertEquals(lesson.speech(), lesson.speech(KaleMediaMode.TEXT))
            assertEquals(lesson.speech(), lesson.speech(KaleMediaMode.VOICE))
            for (mode in listOf(KaleMediaMode.EXAMPLE, KaleMediaMode.NARRATED_EXAMPLE)) {
                assertEquals(listOf(lesson.example, lesson.intro), lesson.sections(mode).map { it.second })
                assertEquals(lesson.speech().lines().reversed(), lesson.speech(mode).lines())
            }
        }
    }

    @Test fun ecosystemChallengesShareTheGardenAndReadTheFoodChainInOrder() {
        val lesson = requireNotNull(OfflineLearningLibrary.open("ecosystem"))
        val passage = requireNotNull(lesson.questions.first().passage)
        assertTrue(lesson.example.startsWith(passage))
        assertTrue(lesson.questions.first().speech(false).contains("planta, luego oruga, luego ave"))
        for (q in lesson.questions.take(2)) {
            assertTrue(q.speech(false).startsWith(passage))
            assertFalse(q.speech(false).contains(q.explanation))
            assertTrue(q.speech(true).contains(q.explanation))
        }
        assertNull(lesson.questions.last().passage)
    }

    @Test fun readingPromptsIncludeOnlyTheSourcePassageBeforeChecking() {
        val lesson = requireNotNull(OfflineLearningLibrary.open("main-idea"))
        for (q in lesson.questions.take(2)) {
            val passage = requireNotNull(q.passage)
            assertTrue(lesson.example.startsWith(passage))
            assertTrue(passage.contains("clasificaron materiales"))
            assertTrue(q.speech(false).startsWith("$passage ${q.prompt}"))
            assertFalse(q.speech(false).contains("El mensaje principal es"))
            assertFalse(q.speech(false).contains(q.explanation))
            assertTrue(q.speech(true).contains(q.explanation))
        }
        assertNull(lesson.questions.last().passage)
    }

    @Test fun fractionsKeepTheirOriginalTermsAndOptionOrder() {
        val questions = OpenMaicVerifiedFractions.lesson().questions
        assertEquals("¿Cuál representa la misma cantidad que un medio? Opción 1. un cuarto. " +
            "Opción 2. dos cuartos. Opción 3. tres cuartos. Opción 4. dos tercios.",
            questions.first().speech(false))
        assertTrue(questions[1].speech(true).contains("seis novenos. 2 por 3 igual a 6"))
        assertTrue(questions.last().speech(false).contains("tres sextos y un medio"))
        for (q in questions) for (checked in listOf(false, true))
            assertFalse(q.speech(checked).contains('/'))
    }

    @Test fun equationsReadCoefficientsGroupingAndSubtractionWithoutGivingAwayTheSolution() {
        val lesson = requireNotNull(OfflineLearningLibrary.open("equations"))
        assertTrue(lesson.speech().contains("3 por equis más 6 igual a 30"))
        val question = lesson.questions[1]
        assertTrue(question.speech(false).contains("4 por equis menos 3 igual a 17"))
        assertTrue(question.speech(false).contains("3 coma 5"))
        assertFalse(question.speech(false).contains("4 por 5 menos 3"))
        assertTrue(question.speech(true).contains("4 por 5 menos 3 igual a 17"))
        assertTrue(lesson.questions[2].speech(false).contains("2 por abre paréntesis 9 más 4 cierra paréntesis igual a 26"))
    }

    @Test fun answerKeyIsOnlySpokenAfterChecking() {
        for (card in OfflineLearningLibrary.cards) {
            for (q in requireNotNull(OfflineLearningLibrary.open(card.id)).questions) {
                val key = "La respuesta correcta es la opción " + (q.correctIndex + 1)
                assertFalse(q.speech(false).contains(key))
                assertTrue(q.speech(true).startsWith(key))
                assertEquals(q.speech(false), q.copy(correctIndex = (q.correctIndex + 1) % q.choices.size,
                    explanation = "Oculta").speech(false))
            }
        }
    }
}
