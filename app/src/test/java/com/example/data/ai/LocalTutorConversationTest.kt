package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test
import com.example.data.preferences.GuestProgress
import com.example.data.preferences.LocalStudyPlan

class LocalTutorConversationTest {
    @Test fun examplesAndExercisesUseKnownConceptAndActualAnswerKey() {
        val concept = requireNotNull(KianiKnowledgeBase.exact("área del rectángulo"))
        val history = listOf("¿Qué es el área del rectángulo?")
        assertTrue(LocalTutorConversation.answer("Dame un ejemplo",history)!!.contains(concept.example))
        val exercise = requireNotNull(KnowledgePractice.exercise(concept.id))
        val practice = LocalTutorConversation.answer("Dame un ejercicio",history)!!
        assertTrue(practice.contains(exercise.prompt))
        assertTrue(exercise.options.all { practice.contains(it) })
        assertFalse(practice.contains(exercise.feedback))
        val solution = LocalTutorConversation.answer("Dame la respuesta",history + "Dame un ejercicio")!!
        assertTrue(solution.contains(exercise.options[exercise.correct]))
        assertTrue(solution.contains(exercise.feedback))
    }

    @Test fun allPackagedLessonsSupportExamplesAndPracticeFollowUps() {
        com.example.ui.components.OfflineLearningLibrary.cards.forEach { card ->
            val lesson = requireNotNull(com.example.ui.components.OfflineLearningLibrary.open(card.id))
            assertEquals(card.id,LocalCurriculumTutor.resolve(card.title)?.card?.id)
            val history = listOf(card.title)
            val q = lesson.questions.first()
            assertTrue(LocalTutorConversation.answer("Dame un ejemplo",history)!!.contains(lesson.example))
            val exercise = LocalTutorConversation.answer("Dame un ejercicio",history)!!
            assertTrue(exercise.contains(q.prompt))
            assertTrue(q.choices.all { exercise.contains(it) })
            val solution = LocalTutorConversation.answer("Dame la respuesta",history+"Dame un ejercicio")!!
            assertTrue(solution.contains(q.choices[q.correctIndex]))
            assertTrue(solution.contains(q.explanation))
        }
    }

    @Test fun unknownRecentQuestionDoesNotReuseAnUnrelatedEarlierTopic() {
        assertTrue(LocalTutorConversation.answer("Dame un ejemplo",listOf("área del rectángulo","tema inexistente zeta"))!!.contains("De qué concepto"))
        assertNull(LocalTutorConversation.answer("tema inexistente zeta",emptyList()))
        assertTrue(LocalTutorConversation.answer("Dame la respuesta",listOf("área del rectángulo"))!!.contains("primero"))
    }

    @Test fun diagnosisChangesPresentationOrderNotFacts() {
        val topic = "área del rectángulo"
        val c = requireNotNull(KianiKnowledgeBase.exact(topic))
        val example = LocalTutorConversation.answer("Explícalo de nuevo",listOf(topic),"activo")!!
        val theory = LocalTutorConversation.answer("Explícalo de nuevo",listOf(topic),"reflexivo")!!
        assertTrue(example.indexOf(c.example) < example.indexOf(c.explanation))
        assertTrue(theory.indexOf(c.explanation) < theory.indexOf(c.example))
    }

    @Test fun studyPlanUsesActualPendingAndReviewEvidence() {
        val initial = GuestProgress()
        val first = requireNotNull(LocalStudyPlan.next(initial,20000))
        assertEquals("fractions",first.id)
        val done = initial.finishPractice(first.id,3,3,false,false,20000)
        assertNotEquals(first.id,LocalStudyPlan.next(done,20000)?.id)
        assertEquals(first.id,LocalStudyPlan.next(done,20003)?.id)
        assertTrue(LocalStudyPlan.tutorAnswer(initial,"¿Qué estudio hoy?")!!.contains(first.title))
    }
}
