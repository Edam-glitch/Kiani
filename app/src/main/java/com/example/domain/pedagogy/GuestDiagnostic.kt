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


    // Two additional situations per slot; each preserves the same four approaches.
    // Existing stored v1 text is accepted, and routing never depends on network or clock.
    private val alternatePreferences = listOf(
        listOf(
            item("Te prestan materiales para crear algo. ¿Qué te gustaría hacer primero?", "Hacer una prueba pequeña" to ACTIVO, "Construir un objeto útil" to EXPERIENCIAL, "Inspirarme en algo que ya conozco" to SIGNIFICATIVO, "Explorar qué permiten los materiales" to DESCUBRIMIENTO),
            item("Quieres aprender un pasatiempo nuevo. ¿Qué comienzo disfrutarías?", "Intentar una actividad sencilla" to ACTIVO, "Hacer un pequeño proyecto" to EXPERIENCIAL, "Relacionarlo con un pasatiempo que ya tengo" to SIGNIFICATIVO, "Descubrir sus posibilidades" to DESCUBRIMIENTO)
        ),
        listOf(
            item("Abres un libro sobre un tema desconocido. ¿Qué te gustaría encontrar primero?", "Una demostración" to OBSERVACIONAL, "Una ilustración con narración" to MULTISENSORIAL, "Una pregunta interesante" to REFLEXIVO, "Un caso por resolver" to PROBLEMAS),
            item("Una amistad te ofrece enseñarte algo nuevo. ¿Qué le pedirías?", "Que me muestre cómo lo hace" to OBSERVACIONAL, "Que combine dibujos y explicación" to MULTISENSORIAL, "Que conversemos sobre las ideas" to REFLEXIVO, "Que me proponga un reto" to PROBLEMAS)
        ),
        listOf(
            item("Si eligieras una actividad para una tarde libre, ¿cuál te atraería?", "Hacer varios intentos cortos" to ACTIVO, "Crear algo que pueda usar" to EXPERIENCIAL, "Explorar un tema relacionado con mis intereses" to SIGNIFICATIVO, "Investigar una curiosidad" to DESCUBRIMIENTO),
            item("En un taller con materiales variados, ¿qué escogerías?", "Practicar una técnica" to ACTIVO, "Preparar un proyecto" to EXPERIENCIAL, "Usar ideas de otro taller" to SIGNIFICATIVO, "Combinar materiales de formas nuevas" to DESCUBRIMIENTO)
        ),
        listOf(
            item("Una instrucción te deja dudas. ¿Qué tipo de ayuda prefieres?", "Ver a alguien seguirla" to OBSERVACIONAL, "Tener un esquema y una explicación oral" to MULTISENSORIAL, "Conversar sobre el motivo de cada paso" to REFLEXIVO, "Probar un caso con apoyo" to PROBLEMAS),
            item("En un juego nuevo encuentras una parte difícil. ¿Qué te gustaría consultar?", "Una demostración de esa parte" to OBSERVACIONAL, "Una guía visual comentada" to MULTISENSORIAL, "Una conversación sobre las reglas" to REFLEXIVO, "Un desafío más sencillo" to PROBLEMAS)
        ),
        listOf(
            item("Acabas de conocer una historia interesante. ¿Qué actividad te apetece después?", "Recrear una parte" to ACTIVO, "Representar una situación de la historia" to EXPERIENCIAL, "Conectarla con algo que he vivido" to SIGNIFICATIVO, "Investigar una idea que apareció" to DESCUBRIMIENTO),
            item("Descubres una técnica que te gusta. ¿Cómo preferirías retomarla otro día?", "Repetir un ejercicio breve" to ACTIVO, "Aplicarla en una tarea real" to EXPERIENCIAL, "Conectarla con otra técnica" to SIGNIFICATIVO, "Probar una variante nueva" to DESCUBRIMIENTO)
        ),
        listOf(
            item("Entras a una exposición sobre algo desconocido. ¿Qué te atraería primero?", "Ver una demostración" to OBSERVACIONAL, "Escuchar una explicación con imágenes" to MULTISENSORIAL, "Leer una pregunta para reflexionar" to REFLEXIVO, "Intentar una actividad propuesta" to PROBLEMAS),
            item("Te invitan a un curso breve. ¿Qué formato de introducción escogerías?", "Un ejemplo completo" to OBSERVACIONAL, "Una presentación visual y sonora" to MULTISENSORIAL, "Una charla sobre las ideas principales" to REFLEXIVO, "Un reto concreto para comenzar" to PROBLEMAS)
        ),
        listOf(
            item("Puedes organizar un proyecto con libertad. ¿Qué parte te gustaría explorar más?", "Probar distintas soluciones" to ACTIVO, "Construir una versión del proyecto" to EXPERIENCIAL, "Conectar el proyecto con un interés personal" to SIGNIFICATIVO, "Investigar alternativas inesperadas" to DESCUBRIMIENTO),
            item("En una actividad de ciencias sin nota, ¿qué preferirías hacer?", "Ensayar varias veces" to ACTIVO, "Simular una situación cotidiana" to EXPERIENCIAL, "Relacionar el fenómeno con experiencias conocidas" to SIGNIFICATIVO, "Explorar una pregunta propia" to DESCUBRIMIENTO)
        ),
        listOf(
            item("Al cerrar un taller, ¿qué actividad final te gustaría?", "Revisar una demostración" to OBSERVACIONAL, "Preparar un resumen ilustrado o narrado" to MULTISENSORIAL, "Contar lo que entendí" to REFLEXIVO, "Probar un caso distinto" to PROBLEMAS),
            item("Quieres volver a un tema que disfrutaste. ¿Qué recurso abrirías?", "Un ejemplo con todos los pasos" to OBSERVACIONAL, "Una guía de imágenes y texto" to MULTISENSORIAL, "Una conversación de preguntas y respuestas" to REFLEXIVO, "Una actividad para resolver" to PROBLEMAS)
        )
    )

    private fun variants(index: Int): List<Preference> =
        preferences.getOrNull(index)?.let { listOf(it) + alternatePreferences[index] }.orEmpty()

    private const val ADAPTIVE = "Preferencia adaptativa"
    private val contrasts = listOf(
        item("Ya intentaste aprender algo nuevo. ¿Qué te gustaría hacer ahora?", "Ensayar de nuevo por mi cuenta" to ACTIVO, "Ver cómo lo hace alguien con experiencia" to OBSERVACIONAL, "Conversar sobre lo que descubrí" to REFLEXIVO, "Aplicarlo en un proyecto" to EXPERIENCIAL),
        item("Si pudieras escoger el formato de una explicación, ¿cuál abrirías?", "Un ejemplo de mi vida diaria" to SIGNIFICATIVO, "Un esquema con narración" to MULTISENSORIAL, "Un reto para resolver" to PROBLEMAS, "Una exploración con pistas" to DESCUBRIMIENTO),
        item("Cuando te entusiasma una idea, ¿cómo te gusta profundizar?", "Probarla en una actividad real" to EXPERIENCIAL, "Mirar una demostración" to OBSERVACIONAL, "Explorar otras posibilidades" to DESCUBRIMIENTO, "Explicar por qué funciona" to REFLEXIVO),
        item("Si tienes que preparar una actividad que te interesa, ¿qué recurso prefieres?", "Ejercicios breves para practicar" to ACTIVO, "Un caso con un objetivo claro" to PROBLEMAS, "Un mapa visual con audio" to MULTISENSORIAL, "Ejemplos que conecten con mis intereses" to SIGNIFICATIVO),
        item("Después de una explicación, ¿qué te gustaría elegir para seguir?", "Hacer un proyecto pequeño" to EXPERIENCIAL, "Resolver un caso concreto" to PROBLEMAS, "Ver una segunda demostración" to OBSERVACIONAL, "Relacionarlo con algo familiar" to SIGNIFICATIVO),
        item("En un tema que despierta tu curiosidad, ¿qué actividad escogerías?", "Explorar pistas por mi cuenta" to DESCUBRIMIENTO, "Practicar una técnica" to ACTIVO, "Dibujar o escuchar una explicación" to MULTISENSORIAL, "Pensar y comentar las ideas" to REFLEXIVO),
        item("Cuando tienes varias maneras de repasar, ¿cuál te apetece más?", "Intentar una tarea breve" to ACTIVO, "Crear una representación de la idea" to EXPERIENCIAL, "Revisar un ejemplo completo" to OBSERVACIONAL, "Combinar imágenes y explicaciones" to MULTISENSORIAL),
        item("En una actividad sin nota, ¿qué parte te gustaría disfrutar?", "Buscar conexiones nuevas" to DESCUBRIMIENTO, "Plantear una explicación propia" to REFLEXIVO, "Relacionar lo aprendido con mi entorno" to SIGNIFICATIVO, "Resolver un desafío a mi ritmo" to PROBLEMAS)
    )
    private val bank = preferences.indices.flatMap(::variants) + contrasts
    val retakeCount: Int get() = bank.size
    private val keys = LearningApproach.entries.map { it.key }
    private val probes = bank.mapIndexed { i, item ->
        PreferenceInferenceEngine.Probe(i.toString(), item.options.map { it.second.key })
    }
    private fun adaptive(answers: List<DiagnosticAnswerRecord>) = answers.isEmpty() || answers.first().categoryLabel == ADAPTIVE
    private fun evidence(answers: List<DiagnosticAnswerRecord>): List<PreferenceInferenceEngine.Choice> =
        answers.mapNotNull { record ->
            val index = bank.indexOfFirst { it.question == record.questionText }
            val probe = probes.getOrNull(index) ?: return@mapNotNull null
            if (record.approachTag !in probe.approaches) return@mapNotNull null
            PreferenceInferenceEngine.Choice(probe, record.approachTag)
        }

    private fun adaptiveNext(answers: List<DiagnosticAnswerRecord>, round: Int): DiagnosticQuestion? {
        val choices = evidence(answers)
        if (choices.size != answers.size) return null
        val probe = PreferenceInferenceEngine.select(keys, probes, choices, round) ?: return null
        val item = bank[probe.id.toInt()]
        val step = answers.size
        val shift = (step + round) % item.options.size
        return DiagnosticQuestion(stepIndex = step, totalSteps = PreferenceInferenceEngine.MAX,
            categoryLabel = ADAPTIVE, questionText = item.question, scenarioContext = "",
            liveInsightBanner = "", options = item.options.indices.map { i ->
                val (label, approach) = item.options[(i + shift) % item.options.size]
                DiagnosticOption(id = "adaptive_${step}_${probe.id}_$i", text = label,
                    approachTag = approach.key, correctForMiniTask = true)
            })
    }

    internal fun adaptiveRanking(answers: List<DiagnosticAnswerRecord>): List<Pair<String, Double>> {
        val axes = PreferenceInferenceEngine.posterior(keys, evidence(answers))
        return PreferenceInferenceEngine.ranked(axes).map { it to axes.getValue(it).mean }
    }

    private fun isLegacy(answers: List<DiagnosticAnswerRecord>): Boolean =
        answers.firstOrNull()?.questionText?.let { variants(0).none { item -> item.question == it } } == true

    private fun preferenceQuestion(index: Int, variant: Int = 0): DiagnosticQuestion? {
        val item = variants(index).getOrNull(variant) ?: return null
        val shift = index % item.options.size
        return DiagnosticQuestion(stepIndex = index, totalSteps = preferences.size,
            categoryLabel = "Preferencia cotidiana", questionText = item.question,
            scenarioContext = "", liveInsightBanner = "Elige lo que prefieres.",
            options = item.options.indices.map { i ->
                val (label, approach) = item.options[(i + shift) % item.options.size]
                DiagnosticOption(id = "preference_${index}_${variant}_$i", text = label,
                    approachTag = approach.key, correctForMiniTask = true)
            })
    }

    private fun legacyNext(student: GuestStudentProfile, answers: List<DiagnosticAnswerRecord>): DiagnosticQuestion? =
        LocalDiagnosticQuestions.select(student.age?.toLong() ?: 10L, student.educationLevel.orEmpty(),
            controller.evaluateNextStep(answers), answers, emptyList())

    fun next(student: GuestStudentProfile, answers: List<DiagnosticAnswerRecord>, round: Int = 0): DiagnosticQuestion? =
        if (adaptive(answers)) adaptiveNext(answers, round) else if (isLegacy(answers)) legacyNext(student, answers) else {
            val index = answers.size
            val seed = answers.fold(student.age ?: 10) { acc, answer -> 31 * acc + answer.approachTag.hashCode() }
            preferenceQuestion(index, Math.floorMod(seed + round, 3))
        }

    fun valid(student: GuestStudentProfile, answers: List<DiagnosticAnswerRecord>, round: Int = 0): Boolean {
        if (answers.size > controller.maxQuestions) return false
        return answers.withIndex().all { (index, record) ->
            val question = if (adaptive(answers)) adaptiveNext(answers.take(index), round) else if (isLegacy(answers)) legacyNext(student, answers.take(index)) else {
                val variant = variants(index).indexOfFirst { it.question == record.questionText }
                preferenceQuestion(index, variant)
            }
            question != null && record.stepIndex == index &&
                question.questionText == record.questionText && question.categoryLabel == record.categoryLabel &&
                question.options.any { it.text == record.selectedOptionText && it.approachTag == record.approachTag && it.correctForMiniTask == record.solvedCorrectly }
        }
    }

    fun submit(student: GuestStudentProfile, answers: List<DiagnosticAnswerRecord>,
               expectedStep: Int, optionId: String, round: Int = 0): List<DiagnosticAnswerRecord> {
        val q = next(student, answers, round) ?: return answers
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
        if (answers.isEmpty()) null
        else if (adaptive(answers)) {
            val choices = evidence(answers)
            if (choices.size == answers.size && PreferenceInferenceEngine.shouldStop(keys, choices))
                LocalLearningRecommendation.analyzeAdaptive(answers, adaptiveRanking(answers)) else null
        } else if (if (isLegacy(answers)) controller.evaluateNextStep(answers).shouldFinalize else answers.size == preferences.size)
            LocalLearningRecommendation.analyze(answers) else null
}
