package com.example.domain.pedagogy

import org.junit.Assert.*
import org.junit.Test

class PracticeNarrationTest {
    @Test fun choiceNarrationPreservesOrderAndHidesInternalKeys() {
        val exercise = ChoicePracticeExercise("¿Qué color?", "La solución es azul.",
            listOf(PracticeOption("hidden-1", "Azul"), PracticeOption("hidden-2", "Rojo.")), "hidden-1")
        assertEquals("¿Qué color? Opción 1. Azul. Opción 2. Rojo.", exercise.narration(null).text)
        assertEquals(exercise.narration(null), exercise.narration(MathAnswer.INVALID))
    }

    @Test fun onlyCheckedAnswersExposeFeedbackAcrossTheCatalog() {
        for (course in PracticeCourse.entries) {
            val exercises = listOf(course.first(null), course.next(true), course.next(false), course.openResponse())
            for (exercise in exercises) {
                val spoken = exercise.narration(null)
                assertTrue(spoken.text.startsWith(exercise.prompt))
                assertFalse(spoken.text.contains(exercise.explanation))
                assertEquals(spoken, exercise.narration(MathAnswer.INVALID))
                if (exercise is ChoicePracticeExercise) {
                    exercise.options.forEach { assertTrue(spoken.text.contains(it.text)) }
                } else assertEquals(exercise.prompt, spoken.text)
                assertEquals("Respuesta correcta. ${exercise.explanation}", exercise.narration(MathAnswer.CORRECT).text)
                assertEquals("Respuesta incorrecta. ${exercise.explanation}", exercise.narration(MathAnswer.INCORRECT).text)
            }
        }
    }
}
