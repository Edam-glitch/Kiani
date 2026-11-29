package com.example.domain.pedagogy

import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.DiagnosticQuestion
import com.example.data.model.DiagnosticOption
import com.example.data.model.LearningApproach
import com.example.data.model.LearningApproach.*
import com.example.data.model.LearningProfileAnalysis
import com.example.data.preferences.GuestStudentProfile
import com.example.data.repository.LocalDiagnosticQuestions

/** Shared bundled bank and controller; no account or remote transport. */
internal object GuestDiagnostic {
    private val controller = DynamicDiagnosticController()

    // Original self-report items. No answer is graded; the historical boolean is
    // neutral for preference records and is never counted as task performance.
    private data class Preference(val question: String, val options: List<Pair<String, LearningApproach>>)
    private fun item(question: String, vararg options: Pair<String, LearningApproach>) = Preference(question, options.toList())
    private val preferences = listOf(
        item("Imagina que quieres aprender a preparar algo nuevo. ¿Qué te apetecería hacer primero?",
            "Intentar un primer paso por mi cuenta" to ACTIVO, "Prepararla paso a paso mientras pruebo los ingredientes" to EXPERIENCIAL, "Relacionarlo con una receta que conozco" to SIGNIFICATIVO, "Explorar distintas combinaciones" to DESCUBRIMIENTO),
        item("Te presentan un tema que nunca has estudiado. ¿Qué inicio te atrae más?",
            "Un ejemplo resuelto" to OBSERVACIONAL, "Una historia o un dibujo con explicación" to MULTISENSORIAL, "Una pregunta que me haga pensar" to REFLEXIVO, "Un problema para intentar resolver" to PROBLEMAS),
        item("Tienes un rato para estudiar a tu manera. ¿Qué actividad elegirías?",
            "Practicar con ejercicios breves" to ACTIVO, "Hacer un proyecto pequeño" to EXPERIENCIAL, "Conectar ideas con mi vida cotidiana" to SIGNIFICATIVO, "Investigar por mi cuenta" to DESCUBRIMIENTO),
        item("Cuando una explicación se te hace difícil, ¿qué prefieres probar?",
            "Observar un ejemplo distinto" to OBSERVACIONAL, "Escuchar y mirar un esquema" to MULTISENSORIAL, "Conversar sobre por qué ocurre" to REFLEXIVO, "Resolver un caso paso a paso" to PROBLEMAS),
        item("Si mañana quisieras recordar algo que aprendiste hoy, ¿qué te gustaría hacer?",
            "Ponerlo en práctica otra vez" to ACTIVO, "Inventar una situación donde usarlo" to EXPERIENCIAL, "Asociarlo con algo familiar" to SIGNIFICATIVO, "Explorar un detalle que me dio curiosidad" to DESCUBRIMIENTO),
        item("Vas a aprender a usar una herramienta nueva. ¿Cómo prefieres empezar?",
            "Mirar una demostración" to OBSERVACIONAL, "Consultar instrucciones con ilustraciones" to MULTISENSORIAL, "Entender primero para qué sirve y por qué" to REFLEXIVO, "Empezar con una tarea concreta" to PROBLEMAS),
        item("En una clase que puedes organizar tú, ¿qué te gustaría hacer durante la mayor parte del tiempo?",
            "Ensayar distintas soluciones" to ACTIVO, "Construir o simular algo" to EXPERIENCIAL, "Usar ejemplos relacionados con mis intereses" to SIGNIFICATIVO, "Descubrir conexiones por mi cuenta" to DESCUBRIMIENTO),
        item("Al terminar un tema, ¿qué forma de repaso escogerías?",
            "Revisar un ejemplo de principio a fin" to OBSERVACIONAL, "Combinar diagramas, texto o narración" to MULTISENSORIAL, "Explicar con mis propias palabras" to REFLEXIVO, "Intentar resolver una situación nueva" to PROBLEMAS)
    )

    private fun isLegacy(answers: List<DiagnosticAnswerRecord>): Boolean =
        answers.firstOrNull()?.questionText?.let { it != preferences.first().question } == true

    private fun preferenceQuestion(index: Int): DiagnosticQuestion? {
        val item = preferences.getOrNull(index) ?: return null
        val shift = index % item.options.size
        return DiagnosticQuestion(stepIndex = index, totalSteps = preferences.size,
            categoryLabel = "Preferencia cotidiana", questionText = item.question,
            scenarioContext = "", liveInsightBanner = "Elige lo que prefieres.",
            options = item.options.indices.map { i ->
                val (label, approach) = item.options[(i + shift) % item.options.size]
                DiagnosticOption(id = "preference_${index}_$i", text = label,
                    approachTag = approach.key, correctForMiniTask = true)
            })
    }

    private fun legacyNext(student: GuestStudentProfile, answers: List<DiagnosticAnswerRecord>): DiagnosticQuestion? =
        LocalDiagnosticQuestions.select(student.age?.toLong() ?: 10L, student.educationLevel.orEmpty(),
            controller.evaluateNextStep(answers), answers, emptyList())

    fun next(student: GuestStudentProfile, answers: List<DiagnosticAnswerRecord>): DiagnosticQuestion? =
        if (isLegacy(answers)) legacyNext(student, answers) else preferenceQuestion(answers.size)

    fun valid(student: GuestStudentProfile, answers: List<DiagnosticAnswerRecord>): Boolean {
        if (answers.size > controller.maxQuestions) return false
        return answers.withIndex().all { (index, record) ->
            val question = if (isLegacy(answers)) legacyNext(student, answers.take(index)) else preferenceQuestion(index)
            question != null && record.stepIndex == index &&
                question.questionText == record.questionText && question.categoryLabel == record.categoryLabel &&
                question.options.any { it.text == record.selectedOptionText && it.approachTag == record.approachTag && it.correctForMiniTask == record.solvedCorrectly }
        }
    }

    fun submit(student: GuestStudentProfile, answers: List<DiagnosticAnswerRecord>,
               expectedStep: Int, optionId: String): List<DiagnosticAnswerRecord> {
        val q = next(student, answers) ?: return answers
        if (q.stepIndex != expectedStep) return answers
        val option = q.options.firstOrNull { it.id == optionId } ?: return answers
        val record = DiagnosticAnswerRecord(
            stepIndex = q.stepIndex, categoryLabel = q.categoryLabel, questionText = q.questionText,
            selectedOptionText = option.text, approachTag = option.approachTag,
            solvedCorrectly = option.correctForMiniTask
        )
        return controller.appendAnswerSafely(answers, record) ?: answers
    }

    fun recommendation(answers: List<DiagnosticAnswerRecord>): LearningProfileAnalysis? =
        if (answers.isNotEmpty() && (if (isLegacy(answers)) controller.evaluateNextStep(answers).shouldFinalize else answers.size == preferences.size))
            LocalLearningRecommendation.analyze(answers)
        else null
}
