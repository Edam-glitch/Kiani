package com.example.domain.pedagogy

internal enum class AssessmentView {
    SUMMARY, CORRECTIONS, EXAMPLE, APPLICATION;

    fun toggle(target: AssessmentView): AssessmentView = if (this == target) SUMMARY else target
}

internal fun PracticeCourse.relatedFinancePractice(): PracticeCourse? = when (this) {
    PracticeCourse.BUDGET -> PracticeCourse.SAVINGS
    PracticeCourse.SAVINGS -> PracticeCourse.BUDGET
    else -> null
}

internal data class EverydayCase(val question: String, val explanation: String)

internal fun PracticeCourse.everydayCase(): EverydayCase? = when (this) {
    PracticeCourse.BUDGET -> EverydayCase(
        "Recibes 600 y reservas 480 para gastos necesarios. ¿Puedes comprar algo de 140 sin endeudarte?",
        "Quedan 120. Faltan 20 para la compra. Puedes aplazarla sin tocar el dinero de los gastos necesarios.")
    PracticeCourse.SAVINGS -> EverydayCase(
        "Ya ahorraste 30 de una meta de 150. Si apartas 15 por semana, ¿cuántas semanas faltan?",
        "Faltan 120. Al dividir 120 entre 15 obtienes 8 semanas, si mantienes el aporte.")
    PracticeCourse.DIGITAL_SAFETY -> EverydayCase(
        "Un mensaje pide un código para confirmar una entrega. ¿Cómo compruebas si es real?",
        "No compartas el código ni abras el enlace. Consulta el pedido directamente en la aplicación oficial.")
    PracticeCourse.CITIZENSHIP -> EverydayCase(
        "Un parque tiene luces dañadas. ¿Cómo pedirías una reparación sin señalar a ningún vecino?",
        "Describe la ubicación y el problema con respeto, solicita la reparación a la autoridad competente y conserva el comprobante.")
    PracticeCourse.FIRST_AID -> EverydayCase(
        "Ves a una persona caída junto a un cable eléctrico suelto. ¿Cómo pedirías ayuda sin exponerte?",
        "Mantén la distancia, evita que otros se acerquen y llama a emergencias. Indica la ubicación y el riesgo eléctrico. Sigue sus instrucciones.")
    PracticeCourse.PROBLEM_SOLVING -> EverydayCase(
        "Tu autobús se cancela. ¿Cómo elegirías otra ruta para llegar a clase?",
        "Comprueba horarios y compara seguridad, costo y duración. Elige una ruta viable y revisa si sigue disponible.")
    else -> null
}

internal enum class KaleTraditionalBand(val label: String) {
    MASTERED("Dominio comprobado"),
    DEVELOPING("En progreso"),
    REINFORCEMENT("Necesita refuerzo")
}

internal data class KaleAssessmentSummary(
    val correct: Int,
    val total: Int,
    val percent: Int,
    val traditionalBand: KaleTraditionalBand,
    val decision: KaleEvaluationDecision,
    val nextClass: String,
    val grantsReward: Boolean = false
) {
    fun missedStages(results: List<Boolean>): List<Int> {
        require(results.size == total && results.count { it } == correct)
        return results.mapIndexedNotNull { index, passed -> if (passed) null else index + 1 }
    }

    val reviewPrompt: String
        get() = "Consultaste el ejemplo de Mochi Profesor. Intenta explicar el primer paso sin mirarlo."

    fun spokenCorrections(
        results: List<Boolean>,
        reviewedStages: Collection<Int> = emptyList(),
        exerciseAt: (Int) -> CheckedPracticeExercise
    ): String =
        missedStages(results).joinToString(" ") { number ->
            val item = exerciseAt(number)
            val guidance = if (number in reviewedStages) "$reviewPrompt " else ""
            "Reto $number. ${item.prompt} ${guidance}Corrección. ${item.explanation}"
        }.forPracticeSpeech()

    fun retrySummary(method: KaleMethod): String =
        "Intento anterior con ${method.label} · $correct de $total ($percent%)"

    fun resultNarration(
        course: PracticeCourse,
        view: AssessmentView,
        previousResult: String? = null,
        currentMethod: KaleMethod? = null,
        reviewNotice: String? = null
    ): PracticeNarration {
        val comparison = previousResult != null && currentMethod != null
        val result = if (previousResult != null && currentMethod != null) {
            "${previousResult.replace(" · ", ". ")}. Ahora con ${currentMethod.label}. ${spokenSummary(course)}"
        } else spokenSummary(course)
        val summary = listOfNotNull(result, reviewNotice).joinToString(" ")
        val scenario = course.everydayCase()
        if (scenario == null) return PracticeNarration(
            if (!comparison) "Escuchar resultado y próximo paso" else "Escuchar comparación y próximo paso",
            summary.forPracticeSpeech()
        )
        val prompt = "Caso cotidiano sin nota. ${scenario.question}"
        return if (view == AssessmentView.APPLICATION) {
            PracticeNarration("Escuchar caso y solución", "$prompt Solución. ${scenario.explanation}".forPracticeSpeech())
        } else {
            PracticeNarration(
                if (!comparison) "Escuchar resultado y caso" else "Escuchar comparación y caso",
                "$summary $prompt".forPracticeSpeech()
            )
        }
    }

    fun spokenSummary(course: PracticeCourse): String =
        "Acertaste $correct de $total. $percent por ciento. ${traditionalBand.label}. " +
            "${decision.message} ${guidanceFor(course).replace(" · ", ". ")}"

    fun guidanceFor(course: PracticeCourse): String {
        val activity = when (decision.action) {
            KaleNextAction.REINFORCE -> course.reinforcement
            KaleNextAction.PRACTICE -> "Vuelve a intentarlo con otro ejemplo. ${course.openResponse().prompt}"
            KaleNextAction.ADVANCE -> "En el próximo repaso, recuerda esta idea sin mirar tus apuntes. ${course.objective}"
        }
        return "${course.title} · $nextClass $activity"
    }
}

/**
 * Combines a conventional score with KALE's adaptive route. Only reviewed
 * correctness is used: duration, reading speed and optional drafts are absent.
 * This summary never grants coins or grades by itself.
 */
internal object MochiAssessment {
    data class SavingsCheck(val first: Int, val second: Int, val third: Int) {
        val total = first + second + third
        val choices = listOf(third, total, total + third)
        fun feedback(answer: Int, cumulative: Boolean): String = when {
            answer == total + third -> "Has contado dos veces el último aporte. Revisa la tercera semana."
            cumulative && answer == third -> "Ese es solo el último aporte. Suma las tres semanas."
            !cumulative && answer == total -> "Ese es el acumulado. Busca solo lo que añadiste en la tercera semana."
            cumulative && answer == total -> "Correcto. $first más $second más $third suman $total mil pesos."
            !cumulative && answer == third -> "Correcto. Añadiste $third mil pesos en la tercera semana."
            else -> error("Opción de ahorro desconocida")
        }
    }

    data class BudgetCheck(val income: Int, val expenses: Int, val saving: Int) {
        val before = income - expenses
        val after = before - saving
        val choices = listOf(income, before, after).sorted()
        fun feedback(answer: Int, reserved: Boolean): String {
            if (answer == income) return "Ese es el ingreso. Resta primero los $expenses mil de gastos."
            if (!reserved && answer == after) return "Ya descontaste el ahorro. Calcula primero el saldo tras pagar los gastos."
            if (reserved && answer == before) return "Falta descontar el aporte previsto de $saving mil."
            val value = if (reserved) after else before
            require(answer == value)
            return when {
                value < 0 -> "Correcto. Faltan ${-value} mil para cubrir lo previsto."
                value == 0 -> "Correcto. El saldo queda en cero."
                else -> "Correcto. Quedan $value mil disponibles."
            }
        }
    }

    fun summarize(correct: Int, total: Int, currentMethod: KaleMethod): KaleAssessmentSummary {
        val decision = KalePracticeEvaluator.decide(correct, total, currentMethod)
        val percent = (correct * 100 + total / 2) / total
        val band = when (decision.action) {
            KaleNextAction.ADVANCE -> KaleTraditionalBand.MASTERED
            KaleNextAction.PRACTICE -> KaleTraditionalBand.DEVELOPING
            KaleNextAction.REINFORCE -> KaleTraditionalBand.REINFORCEMENT
        }
        val next = when (decision.recommendedMethod) {
            KaleMethod.ESPACIADA ->
                "En la próxima clase, continúa con el siguiente objetivo y haz un repaso espaciado."
            KaleMethod.RECUPERACION ->
                "Practica la misma habilidad con recuperación activa antes de avanzar."
            KaleMethod.DOMINIO ->
                "Usa el aprendizaje por dominio. Revisa cada paso y comprueba que puedes repetirlo sin ayuda."
            else -> "Practica la misma habilidad con el método ${decision.recommendedMethod.label}."
        }
        return KaleAssessmentSummary(correct, total, percent, band, decision, next)
    }
}
