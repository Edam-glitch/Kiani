package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VerifiedPracticeCatalogTest {
    @Test fun citizenshipDistinguishesViolationsFromRefusals() {
        val task = PracticeCourse.CITIZENSHIP.openResponse()
        for (action in listOf("ignoraría sus derechos", "NO respetaría los derechos",
            "sin respetar su derecho", "no ignoraría sus derechos pero violaría los derechos del otro")) {
            val answer = "Escucharía a todos y buscaría un acuerdo, pero $action."
            assertEquals(answer, MathAnswer.INCORRECT, task.evaluate(answer))
            assertTrue(task.partialHint(answer)?.contains("protegerías") == true)
            assertEquals(null, task.partialHint("$answer ana@example.org"))
        }
        for (action in listOf("no ignoraría sus derechos", "sin ignorar los derechos",
            "nunca vulneraría sus derechos", "no debemos ignorar sus derechos")) {
            assertEquals(MathAnswer.CORRECT, task.evaluate("Escucharía para lograr un acuerdo, $action."))
        }
        val refusal = "No escucharía a nadie. Buscaría un acuerdo con respeto."
        assertEquals(MathAnswer.INCORRECT, task.evaluate(refusal))
        assertTrue(task.partialHint(refusal)?.contains("escucharías") == true)
    }

    @Test fun everydayDecisionsTargetMissingStepsInAnyOrder() {
        fun check(course: PracticeCourse, steps: List<String>, hints: List<String>) {
            val task = course.openResponse()
            for (missing in steps.indices) {
                val draft = steps.filterIndexed { i, _ -> i != missing }.reversed().joinToString(" ")
                assertEquals(MathAnswer.INCORRECT, task.evaluate(draft))
                assertTrue(task.partialHint(draft)?.contains(hints[missing]) == true)
                assertEquals(null, task.partialHint("$draft alumno@example.org"))
            }
            val complete = steps.joinToString(" ")
            assertEquals(MathAnswer.CORRECT, task.evaluate(complete))
            assertEquals(null, task.partialHint(complete))
        }
        check(PracticeCourse.PROBLEM_SOLVING,
            listOf("Defino el objetivo.", "Comparo dos opciones.", "Comprobaría si funciona."),
            listOf("tu objetivo", "dos opciones", "el resultado"))
        check(PracticeCourse.CITIZENSHIP,
            listOf("Hablaría con ambas partes.", "Respeto sus derechos.", "Busco un acuerdo."),
            listOf("escucharías", "derechos", "acuerdo concreto"))
    }

    @Test fun financeHintsGuideOneMissingConceptAtATime() {
        val budget = PracticeCourse.BUDGET.openResponse()
        val savings = PracticeCourse.SAVINGS.openResponse()
        fun check(task: ReviewedOpenResponse, answer: String, expected: String) {
            assertEquals(MathAnswer.INCORRECT, task.evaluate(answer))
            assertTrue(task.partialHint(answer)?.contains(expected) == true)
        }
        check(budget, "Anoto mis ingresos.", "Qué gastos")
        check(budget, "Sumo los gastos.", "Qué ingresos")
        check(budget, "Comparo ingresos y gastos.", "Qué saldo")
        check(savings, "Cada mes", "tu meta")
        check(savings, "Elijo una meta", "qué plazo")
        check(savings, "Mi meta en dos meses", "Qué aporte")
        check(savings, "Mi meta requiere un aporte cada mes", "revisarías")
        for (task in listOf(budget, savings)) {
            assertEquals(null, task.partialHint(task.explanation))
            assertEquals(null, task.partialHint("Mi meta de ingresos es privada@example.org"))
            assertEquals(null, task.partialHint("Todavía no lo sé"))
        }
    }

    @Test fun readingHintTargetsOnlyTheMissingConceptWithoutEchoingTheAnswer() {
        val task = PracticeCourse.READING.openResponse()
        val evidence = "La inferencia usa pistas del texto."
        val guess = "Una suposición añade algo sin respaldo."
        assertTrue(task.partialHint(evidence)?.startsWith("¿Qué sería una suposición?") == true)
        assertTrue(task.partialHint(guess)?.startsWith("¿Qué pista del texto") == true)
        assertEquals(MathAnswer.INCORRECT, task.evaluate(evidence))
        for (answer in listOf("", "No lo sé", "$evidence $guess", "$guess ana@example.org", "$evidence 12345678")) {
            assertEquals(null, task.partialHint(answer))
        }
    }

    @Test fun rejectsOverflowEvenWhenThePrefixIsCorrect() {
        val task = PracticeCourse.DIGITAL_SAFETY.openResponse()
        val limit = task.explanation.padEnd(240, '.')
        assertEquals(MathAnswer.CORRECT, task.evaluate(limit))
        assertEquals(MathAnswer.INVALID, task.evaluate(limit + " "))
        assertEquals(MathAnswer.INVALID, task.evaluate(limit + " Pero lo enviaría."))
    }

    @Test fun sensitiveDraftsAreDistinguishedFromIncompleteExplanations() {
        val task = PracticeCourse.PERCENTAGE.openResponse()
        for (draft in listOf("test@example.org", "(300) 123.45.67", "٣٠٠-١٢٣-٤٥٦٧")) {
            assertTrue(task.containsPrivateData(draft))
            assertEquals(MathAnswer.INVALID, task.evaluate(draft))
        }
        assertTrue(!task.containsPrivateData("25%"))
        assertTrue(!task.containsPrivateData(task.explanation))
        assertTrue(PracticeCourse.DIGITAL_SAFETY.openResponse().containsPrivateData("Código 1234"))
    }

    @Test fun safetyHintsPrioritizePrivacyAndIndependentVerification() {
        val task = PracticeCourse.DIGITAL_SAFETY.openResponse()
        for ((draft, hint) in listOf(
            "Consultaría la app oficial." to "en privado",
            "No lo compartiría." to "dato protegerías",
            "No compartiría mi código." to "sitio oficial",
            "No compartiría el código pero lo enviaría al soporte oficial." to "en privado",
            "No enviaría mi código y no usaría la app oficial." to "sitio oficial",
            "No daría el código. Seguiría el enlace del mensaje hasta el sitio oficial." to "sitio oficial"
        )) {
            assertEquals(MathAnswer.INCORRECT, task.evaluate(draft))
            assertTrue(draft, task.partialHint(draft)?.contains(hint) == true)
            assertEquals(null, task.partialHint("$draft ٣٤٥٦"))
        }
        val safe = "No compartiría el código. Abriría la app oficial sin seguir el enlace del mensaje."
        assertEquals(MathAnswer.CORRECT, task.evaluate(safe))
        assertEquals(null, task.partialHint(safe))
    }

    @Test fun digitalSafetyRejectsDisclosureAndRequestsASeparateVerificationStep() {
        val task = PracticeCourse.DIGITAL_SAFETY.openResponse()
        for (answer in listOf(
            "No compartiría el código pero lo enviaría si dicen ser del soporte oficial.",
            "No daría mi código, pero compartiría el código por la app oficial.",
            "No enviaría el código y no pediría ayuda.",
            "No compartiría el código y abriría el sitio del mensaje."
        )) assertEquals(answer, MathAnswer.INCORRECT, task.evaluate(answer))
        assertEquals(MathAnswer.CORRECT, task.evaluate("Nunca enviaría mi código. Pediría ayuda."))
        assertEquals(MathAnswer.CORRECT, task.evaluate("No lo compartiría. Revisaría el código en la app oficial."))
        for (digits in listOf("1234", "12 34 56")) {
            assertEquals(MathAnswer.INVALID, task.evaluate("No compartiría el código $digits y pediría ayuda."))
        }
    }

    @Test fun firstAidRequiresProtectionHelpLocationAndHazardWithoutExplicitRefusals() {
        val task = PracticeCourse.FIRST_AID.openResponse()
        for (answer in listOf(
            "Desde una distancia segura no llamaría a emergencias ni daría la ubicación y el peligro.",
            "No mantendría distancia segura, llamaría a emergencias e indicaría ubicación y riesgo.",
            "A distancia llamaría a emergencias y explicaría el peligro.",
            "Desde un lugar seguro llamaría a emergencias y daría la dirección.",
            "Segura, emergencias, ubicación, peligro."
        )) assertEquals(answer, MathAnswer.INCORRECT, task.evaluate(answer))
        assertEquals(MathAnswer.CORRECT, task.evaluate(
            "No entraría. Llamaría a emergencias e indicaría la dirección y los riesgos."
        ))
    }

    @Test fun concreteOperationsCountOnlyWhenAppliedToBothSides() {
        val task = PracticeCourse.EQUATIONS.openResponse()
        for (example in listOf("Resto tres a ambos lados", "Sumamos 12 a los dos miembros",
            "Divido cada lado entre dos", "Multiplico ambos lados por 4")) {
            assertEquals(example, MathAnswer.CORRECT, task.evaluate("$example y mantengo la igualdad."))
            assertTrue(example, task.partialHint(example)?.contains("relación") == true)
        }
        for (draft in listOf("No resto tres a ambos lados y mantengo la igualdad.",
            "Resto tres a la izquierda y ambos lados siguen valiendo lo mismo.",
            "Divido ambos lados entre 0 y mantengo la igualdad.",
            "Resto tres a ambos lados y no se conserva la igualdad.")) {
            assertEquals(draft, MathAnswer.INCORRECT, task.evaluate(draft))
        }
    }

    @Test fun equationsGuideEachMissingIdeaAndCheckNegatedEquality() {
        val task = PracticeCourse.EQUATIONS.openResponse()
        for ((draft, cue) in listOf(
            "La misma operación conserva la igualdad." to "otro",
            "Ambos lados mantienen el equilibrio." to "restas tres",
            "Hago lo mismo en cada lado." to "relación",
            "La misma operación en ambos lados no conserva la igualdad." to "cinco"
        )) {
            assertEquals(draft, MathAnswer.INCORRECT, task.evaluate(draft))
            assertTrue(draft, task.partialHint(draft)?.contains(cue) == true)
        }
        assertEquals(MathAnswer.CORRECT, task.evaluate("Resto el mismo número a ambos miembros y siguen siendo iguales."))
        assertEquals(null, task.partialHint("Ambos lados test@example.org"))
    }

    @Test fun percentRejectsExplicitlySwappedAmountsEvenWithAllNumbers() {
        val task = PracticeCourse.PERCENTAGE.openResponse()
        for ((draft, cue) in listOf(
            "Con el 25 % ahorro 60 y pago 20." to "la cuarta parte",
            "El descuento es de 60 y quedan 20 con el 25 %." to "la cuarta parte",
            "Con el 25 % pago 20 y ahorro 60." to "la cuarta parte",
            "El 25 % de 80 es 20 y el precio final es 20 en vez de 60." to "tres cuartas",
            "Al descontar el 25 % quedan 20 y no 60." to "tres cuartas"
        )) {
            assertEquals(draft, MathAnswer.INCORRECT, task.evaluate(draft))
            assertTrue(draft, task.partialHint(draft)?.contains(cue) == true)
        }
        for (draft in listOf("Con el 25 % pago 60 y ahorro 20.", "No pago 20. Con el 25 % pago 60.")) {
            assertEquals(draft, MathAnswer.CORRECT, task.evaluate(draft))
        }
    }

    @Test fun percentHintsSeparateRateSavingsAndPayment() {
        val task = PracticeCourse.PERCENTAGE.openResponse()
        for ((draft, cue) in listOf(
            "Ahorro 20 y pago 60." to "porcentaje",
            "Con el 25 % pago 60." to "entre cuatro",
            "El 25 % equivale a 20." to "Resta el ahorro"
        )) {
            assertTrue(draft, task.partialHint(draft)?.contains(cue) == true)
        }
        for (draft in listOf(task.explanation, "Primero calculo el descuento.", "25 % test@example.org")) {
            assertEquals(null, task.partialHint(draft))
        }
    }

    @Test fun percentRubricRequiresWholeNumbersRatherThanEmbeddedDigits() {
        val task = PracticeCourse.PERCENTAGE.openResponse()
        for (answer in listOf("El 125 % da 20 y quedan 60", "El 25 % da 200 y quedan 600",
            "El 25 % da 20 y quedan 60,5", "El 25 % da 20 y quedan 60.75")) {
            assertEquals(answer, MathAnswer.INCORRECT, task.evaluate(answer))
        }
        assertEquals(MathAnswer.CORRECT, task.evaluate("El 25% de 80 es 20, quedan 60."))
    }

    @Test fun partialWordsCannotSupplyRequiredIdeas() {
        assertEquals(MathAnswer.INCORRECT, PracticeCourse.SAVINGS.openResponse()
            .evaluate("El metal está en la mesa. Hay que revisar el aporte."))
        assertEquals(MathAnswer.INCORRECT, PracticeCourse.EQUATIONS.openResponse()
            .evaluate("La misma operación conserva una desigualdad."))
    }

    @Test fun allReviewedExplanationsPassTheirOwnRubric() {
        for (course in PracticeCourse.entries) {
            val task = course.openResponse()
            assertEquals(course.id, MathAnswer.CORRECT, task.evaluate(task.explanation))
        }
    }

    @Test fun solvesSignedEquationsFromTheCoefficients() {
        val exercise = LinearEquationExercise(coefficient = 3, offset = 5, target = -7)
        assertEquals(MathAnswer.CORRECT, exercise.evaluate("-4"))
        assertEquals(MathAnswer.INCORRECT, exercise.evaluate("4"))
        assertEquals(MathAnswer.INVALID, exercise.evaluate("-4; 4"))
    }

    @Test fun evaluatesEveryReviewedChoiceAndRejectsUnknownAnswers() {
        for (course in listOf(PracticeCourse.WATER, PracticeCourse.READING, PracticeCourse.BUDGET,
            PracticeCourse.SAVINGS, PracticeCourse.DIGITAL_SAFETY, PracticeCourse.CITIZENSHIP, PracticeCourse.FIRST_AID,
            PracticeCourse.PROBLEM_SOLVING)) {
            val exercises = (listOf(null, 0, 1, 2).map(course::first) +
                listOf(false, true).map(course::next)).map { it as ChoicePracticeExercise }
            exercises.forEach { exercise ->
                assertEquals(1, exercise.options.count { exercise.evaluate(it.id) == MathAnswer.CORRECT })
                assertEquals(MathAnswer.INVALID, exercise.evaluate("unexpected"))
            }
            assertEquals(4, exercises.take(4).map { it.prompt }.distinct().size)
            assertNotEquals(course.next(false).prompt, course.next(true).prompt)
        }
    }

    @Test fun checksReviewedOpenExplanationsLocallyAndRejectsPersonalData() {
        val correct = mapOf(
            PracticeCourse.PERCENTAGE to "El 25 por ciento de 80 es 20 y al restarlo quedan 60.",
            PracticeCourse.EQUATIONS to "La misma operación en ambos lados conserva la igualdad.",
            PracticeCourse.READING to "Una inferencia usa una pista del texto; una suposición queda sin respaldo.",
            PracticeCourse.WATER to "El vapor se enfría en la superficie fría, se condensa y forma agua en gotas.",
            PracticeCourse.BUDGET to "Comparar los gastos con los ingresos muestra el saldo y ayuda a evitar una deuda.",
            PracticeCourse.SAVINGS to "Definiría una meta y un plazo, calcularía un aporte de ahorro posible y revisaría el avance para ajustarlo.",
            PracticeCourse.DIGITAL_SAFETY to "No compartiría el código y abriría la aplicación oficial para revisar la cuenta.",
            PracticeCourse.CITIZENSHIP to "Escucharía con respeto los derechos de cada persona y propondría una solución pacífica.",
            PracticeCourse.FIRST_AID to "Mantendría una distancia segura, llamaría a emergencias y describiría la ubicación y el peligro.",
            PracticeCourse.PROBLEM_SOLVING to "Aclararía el problema y la meta, compararía cada opción, haría un plan y revisaría el resultado para ajustarlo."
        )
        correct.forEach { (course, answer) ->
            assertEquals(MathAnswer.CORRECT, course.openResponse().evaluate(answer))
            assertEquals(MathAnswer.INCORRECT, course.openResponse().evaluate("Es una explicación válida pero no contiene las ideas requeridas."))
            assertEquals(MathAnswer.INVALID, course.openResponse().evaluate("Mi correo es alumno@example.com"))
            assertEquals(MathAnswer.INVALID, course.openResponse().evaluate("Mi teléfono es 300 123 4567"))
        }
    }

    @Test fun firstAidKeepsUntrainedLearnersOutOfUnsafeProcedures() {
        val first = PracticeCourse.FIRST_AID.first(null) as ChoicePracticeExercise
        assertEquals(MathAnswer.CORRECT, first.evaluate("2"))
        assertEquals(MathAnswer.INCORRECT, first.evaluate("0"))
        assertTrue(PracticeCourse.FIRST_AID.rule.contains("nivel de formación"))
        assertTrue(PracticeCourse.FIRST_AID.rule.contains("escena es segura"))
    }

    @Test fun citizenshipKeepsTheReviewedConstitutionalScope() {
        val first = PracticeCourse.CITIZENSHIP.first(null) as ChoicePracticeExercise
        assertEquals(MathAnswer.CORRECT, first.evaluate("0"))
        assertEquals(MathAnswer.INCORRECT, first.evaluate("1"))
        assertTrue(PracticeCourse.CITIZENSHIP.rule.contains("art. 95"))
        assertTrue(PracticeCourse.CITIZENSHIP.rule.contains("art. 67"))
        assertTrue(PracticeCourse.CITIZENSHIP.rule.contains("art. 23"))
    }

    @Test fun savingsUsesAvailableBalanceWithoutPromisingReturnsOrRequestingRealData() {
        val first = PracticeCourse.SAVINGS.first(null) as ChoicePracticeExercise
        assertEquals(MathAnswer.CORRECT, first.evaluate("1"))
        assertEquals(MathAnswer.INCORRECT, first.evaluate("0"))
        assertTrue(PracticeCourse.SAVINGS.rule.contains("saldo disponible"))
        assertTrue(PracticeCourse.SAVINGS.rule.contains("No cuentes crédito"))
        assertTrue(PracticeCourse.SAVINGS.rule.contains("ni supongas rendimientos"))
        assertEquals(MathAnswer.INVALID,
            PracticeCourse.SAVINGS.openResponse().evaluate("Mi cuenta 123456789 tiene 50 y ahorraré algo."))
    }

    @Test fun digitalSafetyRejectsSharingCodesAndUsesOfficialChannels() {
        val first = PracticeCourse.DIGITAL_SAFETY.first(null) as ChoicePracticeExercise
        assertEquals(MathAnswer.INCORRECT, first.evaluate("0"))
        assertEquals(MathAnswer.CORRECT, first.evaluate("1"))
        val advanced = PracticeCourse.DIGITAL_SAFETY.next(true) as ChoicePracticeExercise
        assertEquals(MathAnswer.CORRECT, advanced.evaluate("0"))
    }

    @Test fun problemSolvingRequiresAPlanAndReviewInsteadOfGuessing() {
        val first = PracticeCourse.PROBLEM_SOLVING.first(null) as ChoicePracticeExercise
        assertEquals(MathAnswer.CORRECT, first.evaluate("1"))
        assertEquals(MathAnswer.INCORRECT, first.evaluate("0"))
        assertTrue(PracticeCourse.PROBLEM_SOLVING.rule.contains("restricciones"))
        assertTrue(PracticeCourse.PROBLEM_SOLVING.rule.contains("ajusta"))
    }

    @Test fun keepsTheExistingPercentageReviewKeysAndIsolatesNewCourses() {
        assertEquals("learner", PracticeCourse.PERCENTAGE.progressScope("learner"))
        assertNotEquals(PracticeCourse.READING.progressScope("learner"), PracticeCourse.WATER.progressScope("learner"))
        assertNotEquals(PracticeCourse.WATER.progressScope("a"), PracticeCourse.WATER.progressScope("b"))
    }
}
