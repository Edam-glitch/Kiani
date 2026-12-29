package com.example.domain.pedagogy

import org.junit.Assert.*
import org.junit.Test

class PracticeNarrationTest {
    @Test fun onlyAnIncorrectOpenResponseSpeaksItsReviewedHint() {
        val task = PracticeCourse.FIRST_AID.openResponse()
        val draft = "Desde un lugar seguro conozco el número de emergencia. Describiría la ubicación y el peligro."
        val index = task.partialHintIndex(draft)
        val spoken = task.narration(MathAnswer.INCORRECT, index)
        assertTrue(spoken.text.contains(FirstAidFocus.CALL.prompt))
        assertFalse(spoken.text.contains("conozco el número"))
        for (result in listOf(null, MathAnswer.INVALID, MathAnswer.CORRECT)) {
            assertEquals(task.narration(result), task.narration(result, index))
        }
        assertEquals(task.narration(MathAnswer.INCORRECT), task.narration(MathAnswer.INCORRECT, Int.MAX_VALUE))
    }

    @Test fun firstAidNeedsAnActionBeyondNamingTheService() {
        val task = PracticeCourse.FIRST_AID.openResponse()
        fun answer(action: String) = "Desde un lugar seguro $action. Describiría la ubicación y el peligro."
        for (action in listOf("emergencias", "conozco el número de emergencia", "llamaría a un amigo sin avisar a emergencias", "no aviso a emergencias")) {
            assertEquals(action, MathAnswer.INCORRECT, task.evaluate(answer(action)))
            assertEquals(action, FirstAidFocus.CALL, task.firstAidFocus(answer(action)))
        }
        for (action in listOf("llamaré al número de emergencia", "aviso de inmediato a emergencias", "contactaría con el servicio local de emergencias", "pediría ayuda")) {
            assertEquals(action, MathAnswer.CORRECT, task.evaluate(answer(action)))
        }
    }

    @Test fun firstAidDistinguishesApproachingDangerFromRefusingToApproach() {
        val task = PracticeCourse.FIRST_AID.openResponse()
        val report = "avisaría a emergencias de la ubicación y el peligro"
        for (target in listOf("al peligro", "al cable", "a la escena", "al fuego", "a la zona peligrosa")) {
            val unsafe = "Desde un lugar seguro $report, pero me acercaría $target."
            assertEquals(unsafe, MathAnswer.INCORRECT, task.evaluate(unsafe))
            assertEquals(FirstAidFocus.DISTANCE, task.firstAidFocus(unsafe))
            for (negative in listOf("No", "Nunca", "Jamás")) {
                val safe = "$negative me acercaría $target y $report."
                assertEquals(safe, MathAnswer.CORRECT, task.evaluate(safe))
                assertNull(task.firstAidFocus(safe))
            }
        }
        for (refusal in listOf("no avisaría", "jamás llamaría", "sin avisar")) {
            val answer = "Mantendría distancia segura, $refusal a emergencias de la ubicación y el riesgo."
            assertEquals(FirstAidFocus.CALL, task.firstAidFocus(answer))
        }
    }

    @Test fun firstAidRetryPrioritizesUnsafeActionsAndNeverRepeatsPrivateText() {
        val task = PracticeCourse.FIRST_AID.openResponse()
        assertEquals(FirstAidFocus.DISTANCE, task.firstAidFocus("Avisaría a emergencias del peligro y la ubicación."))
        assertEquals(FirstAidFocus.CALL, task.firstAidFocus("Desde un lugar seguro describiría la ubicación y el riesgo."))
        assertEquals(FirstAidFocus.LOCATION, task.firstAidFocus("Desde un lugar seguro avisaría a emergencias del riesgo."))
        assertEquals(FirstAidFocus.HAZARD, task.firstAidFocus("Desde un lugar seguro daría la ubicación a emergencias."))
        assertEquals(FirstAidFocus.CALL, task.firstAidFocus("No llamaría a emergencias."))
        assertEquals(FirstAidFocus.HAZARD, task.firstAidFocus("Desde un lugar seguro daría la ubicación a emergencias pero no mencionaría el peligro."))
        assertNull(task.firstAidFocus(task.explanation))
        assertNull(task.firstAidFocus("Emergencias privado@example.org"))
        assertNull(task.firstAidFocus("No lo recuerdo."))
    }

    @Test fun citizenshipRetryPrioritizesContradictionsAndRejectsPrivateInput() {
        val task = PracticeCourse.CITIZENSHIP.openResponse()
        assertEquals(CitizenshipFocus.LISTEN, task.citizenshipFocus("Propongo un acuerdo con respeto."))
        assertEquals(CitizenshipFocus.RIGHTS, task.citizenshipFocus("Escucharía y buscaría una solución."))
        assertEquals(CitizenshipFocus.AGREEMENT, task.citizenshipFocus("Escucharía con respeto."))
        assertEquals(CitizenshipFocus.LISTEN, task.citizenshipFocus("No escucharía y propondría un acuerdo con respeto."))
        assertEquals(CitizenshipFocus.RIGHTS, task.citizenshipFocus("Ignoraría sus derechos."))
        assertNull(task.citizenshipFocus("Escucharía con respeto y propondría un acuerdo."))
        assertNull(task.citizenshipFocus("Escucharía a privado@example.org"))
        assertNull(task.citizenshipFocus("No lo recuerdo."))
    }

    @Test fun everydayRetryTargetsTheFirstMissingStepWithoutKeepingPrivateText() {
        val task = PracticeCourse.PROBLEM_SOLVING.openResponse()
        assertEquals(ProblemFocus.GOAL, task.problemFocus("Revisaría el plan."))
        assertEquals(ProblemFocus.OPTIONS, task.problemFocus("Comparo el resultado con la meta."))
        assertEquals(ProblemFocus.REVIEW, task.problemFocus("Defino el objetivo y comparo opciones."))
        assertNull(task.problemFocus("Defino el objetivo y comparo opciones para revisar el resultado."))
        assertNull(task.problemFocus("Mi plan es escribir a privado@example.org"))
        assertNull(task.problemFocus("No lo recuerdo."))
    }

    @Test fun safetyRetryPrioritizesDisclosureAndIgnoresSensitiveInput() {
        val task = PracticeCourse.DIGITAL_SAFETY.openResponse()
        assertEquals(SafetyFocus.PRIVACY, task.safetyFocus("Consultaría la app oficial."))
        assertEquals(SafetyFocus.PRIVACY, task.safetyFocus("No comparto el código pero lo enviaría."))
        assertEquals(SafetyFocus.CHANNEL, task.safetyFocus("No comparto el código."))
        assertEquals(SafetyFocus.CHANNEL, task.safetyFocus("No comparto el código y abriría el enlace del mensaje."))
        assertNull(task.safetyFocus("No comparto el código y consulto la app oficial."))
        assertNull(task.safetyFocus("No comparto el código 7"))
        assertNull(task.safetyFocus("Código privado@example.org"))
        assertNull(task.safetyFocus("No lo recuerdo."))
    }

    @Test fun savingsReviewUsesOnlyPartialNonSensitiveEvidence() {
        val task = PracticeCourse.SAVINGS.openResponse()
        assertEquals(SavingsFocus.GOAL, task.savingsFocus("Revisaría el aporte cada semana."))
        assertEquals(SavingsFocus.DEADLINE, task.savingsFocus("Revisaría mi aporte para la meta."))
        assertEquals(SavingsFocus.CONTRIBUTION, task.savingsFocus("Revisaría la meta cada semana."))
        assertEquals(SavingsFocus.REVIEW, task.savingsFocus("Defino meta, plazo y aporte."))
        assertNull(task.savingsFocus("Defino meta, plazo y aporte para revisar el avance."))
        assertNull(task.savingsFocus("Mi meta es privada@example.org"))
        assertNull(task.savingsFocus("No lo recuerdo."))
    }

    @Test fun budgetRetryTargetsOnlyMissingConceptsInPartialAnswers() {
        val task = PracticeCourse.BUDGET.openResponse()
        assertEquals(BudgetFocus.EXPENSES, task.budgetFocus("Los ingresos afectan al saldo."))
        assertEquals(BudgetFocus.INCOME, task.budgetFocus("Los gastos reducen el saldo."))
        assertEquals(BudgetFocus.BALANCE, task.budgetFocus("Comparo gastos e ingresos."))
        assertNull(task.budgetFocus("Comparo gastos e ingresos para evitar una deuda."))
        assertNull(task.budgetFocus("Gastos privado@example.org"))
        assertNull(task.budgetFocus("No lo recuerdo."))
    }

    @Test fun waterReviewDistinguishesMissingConceptsAndRejectsPrivateText() {
        val task = PracticeCourse.WATER.openResponse()
        assertEquals(WaterFocus.VAPOR, task.waterFocus("La superficie fría tiene gotas."))
        assertEquals(WaterFocus.DROPS, task.waterFocus("El vapor se enfría."))
        assertEquals(WaterFocus.COOLING, task.waterFocus("El vapor forma gotas."))
        assertEquals(WaterFocus.CHANGE, task.waterFocus("El vapor no se enfría y forma gotas."))
        assertNull(task.waterFocus("El vapor se enfría y forma gotas."))
        assertNull(task.waterFocus("Vapor privado@example.org"))
        assertNull(task.waterFocus("No lo recuerdo."))
    }

    @Test fun readingFocusRequiresPartialEvidenceAndRejectsSensitiveOrUnrelatedText() {
        val task = PracticeCourse.READING.openResponse()
        assertEquals(ReadingFocus.EVIDENCE, task.readingFocus("Una suposición inventa algo."))
        assertEquals(ReadingFocus.ASSUMPTION, task.readingFocus("Busco pistas del texto."))
        check(task.readingFocus("Busco pistas en privado@example.org") == null)
        check(task.readingFocus("Me gustan las historias.") == null)
    }

    @Test fun signedEquationsReadTheQuestionBeforeRevealingTheSolution() {
        val task = LinearEquationExercise(3, 5, -7)
        assertEquals("¿Cuánto vale equis en 3 por equis más 5 igual a menos 7?", task.narration(null).text)
        assertEquals(task.narration(null), task.narration(MathAnswer.INVALID))
        assertEquals("Respuesta correcta. Resta 5 en ambos lados. Queda 3 por equis igual a menos 12. " +
            "Divide ambos lados entre 3 y obtienes equis igual a menos 4.", task.narration(MathAnswer.CORRECT).text)
        assertEquals("¿Cuánto vale equis en 4 por equis menos 3 igual a 13?",
            LinearEquationExercise(4, -3, 13).narration(null).text)
    }

    @Test fun discountsUseSpanishOperatorsWithoutChangingVisibleText() {
        val task = PercentageExercise(50, 15, remaining = true)
        assertEquals("Un producto cuesta 50 pesos y tiene un descuento del 15 por ciento. ¿Cuántos pesos pagas?",
            task.narration(null).text)
        assertTrue(task.narration(MathAnswer.INCORRECT).text.contains("50 por 15 dividido entre 100 igual a 7 coma 5."))
        assertTrue(task.narration(MathAnswer.CORRECT).text.endsWith("50 menos 7 coma 5 igual a 42 coma 5."))
        assertTrue(task.prompt.contains("15 %"))
    }

    @Test fun lessonExamplesAndEveryReviewLevelUseSpokenMath() {
        val operators = Regex("""[×÷%−+=]|-\d|\bx\b|\dx\b""")
        for (course in listOf(PracticeCourse.EQUATIONS, PracticeCourse.PERCENTAGE)) {
            val lesson = "${course.rule} ${course.exampleExplanation}".forPracticeSpeech()
            assertFalse(lesson, operators.containsMatchIn(lesson))
            for (level in listOf(null, 0, 1, 2)) {
                val exercise = course.first(level)
                for (result in listOf(null, MathAnswer.INVALID, MathAnswer.CORRECT, MathAnswer.INCORRECT)) {
                    val spoken = exercise.narration(result).text
                    assertFalse(spoken, operators.containsMatchIn(spoken))
                }
            }
        }
        assertEquals("Explica el texto y el contexto.", "Explica el texto y el contexto.".forPracticeSpeech())
    }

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
                assertTrue(spoken.text.startsWith(exercise.prompt.forPracticeSpeech()))
                assertFalse(spoken.text.contains(exercise.explanation.forPracticeSpeech()))
                val retry = exercise.narration(MathAnswer.INVALID)
                if (exercise is ReviewedOpenResponse) {
                    assertEquals("Escuchar cómo corregir", retry.label)
                    assertEquals("${exercise.correctionHint} ${exercise.prompt}".forPracticeSpeech(), retry.text)
                    assertFalse(retry.text.contains(exercise.explanation))
                    if (course == PracticeCourse.DIGITAL_SAFETY) assertTrue(retry.text.contains("códigos"))
                } else assertEquals(spoken, retry)
                if (exercise is ChoicePracticeExercise) {
                    exercise.options.forEach { assertTrue(spoken.text.contains(it.text)) }
                } else assertEquals(exercise.prompt.forPracticeSpeech(), spoken.text)
                assertEquals("Respuesta correcta. ${exercise.explanation}".forPracticeSpeech(), exercise.narration(MathAnswer.CORRECT).text)
                assertEquals("Respuesta incorrecta. ${exercise.explanation}".forPracticeSpeech(), exercise.narration(MathAnswer.INCORRECT).text)
            }
        }
    }
}
