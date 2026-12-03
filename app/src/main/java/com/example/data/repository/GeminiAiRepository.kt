package com.example.data.repository

import android.util.Log
import com.example.data.ai.AiModelFallbackPolicy
import com.example.data.ai.AiResponseValidator
import com.example.data.ai.GeminiModelRegistry
import com.example.data.ai.LearningTextGateway
import com.example.data.model.ActivityKind
import com.example.data.model.AdaptiveMinigame
import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.DiagnosticOption
import com.example.data.model.DiagnosticQuestion
import com.example.data.model.EvaluationRecord
import com.example.data.model.EvaluationType
import com.example.data.model.GeneratedLesson
import com.example.data.model.LearningApproach
import com.example.data.model.LearningProfileAnalysis
import com.example.data.model.LearningTopic
import com.example.data.model.LessonActivity
import com.example.data.model.MatchPair
import com.example.data.model.MinigameRound
import com.example.data.model.OpenAnswerGrade
import com.example.data.model.OrganizedTopicDraft
import com.example.data.model.ProfileEvolutionResult
import com.example.data.model.StudentProfile
import com.example.data.model.TutorMessage
import com.example.data.model.VirtualPet
import com.example.data.security.PrivacySanitizer
import com.example.domain.pedagogy.AdaptiveInstructionalPlan
import com.example.domain.pedagogy.DiagnosticStepDecision
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.SubjectCurriculumCatalog
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerationConfig
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "GeminiAiRepository"
private const val AI_TIMEOUT_MS = 60_000L
private const val DIAGNOSTIC_QUESTION_TIMEOUT_MS = 20_000L

class GeminiAiRepository(private val gateway: LearningTextGateway? = null) : LearningAiProvider {

    private val preparedLessons = PreparedLessonCache()
    override fun clearPreparedLesson() = preparedLessons.clear()

    private val approachesLegend = LearningApproach.entries.joinToString(", ") { "${it.key} (${it.title})" }
    private val strategiesLegend = PedagogicalStrategy.entries.joinToString(", ") { "${it.key} (${it.displayName})" }

    // Lazy thread-safe cache of configured GenerativeModel instances keyed by "<task>:<modelName>"
    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    private fun getOrCreateModel(
        cacheKey: String,
        modelName: String,
        config: GenerationConfig? = null
    ): GenerativeModel = modelCache.computeIfAbsent("$cacheKey:$modelName") {
        if (config != null) {
            Firebase.ai.generativeModel(modelName = modelName, generationConfig = config)
        } else {
            Firebase.ai.generativeModel(modelName = modelName)
        }
    }

    private suspend fun generateText(task: String, model: String, prompt: String,
        config: () -> GenerationConfig?): String? {
        val alternate = gateway
        if (alternate != null) return alternate.complete(task, prompt, task != "pet_dialogue")
        return getOrCreateModel(task, model, config()).generateContent(prompt).text
    }

    // For the first-party gateway the server owns model selection and retries.
    // Never fall back to Gemini when an alternative transport is configured.
    private fun primaryModel(legacy: String) = if (gateway == null) legacy else "kiani-gateway"
    private fun fallbackModel(legacy: String) = if (gateway == null) legacy else "kiani-gateway"

    // --- SCHEMAS (constructed lazily, shared cleanly across primary & fallback models) ---

    private val diagnosticQuestionConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = Schema.obj(
                properties = mapOf(
                    "categoryLabel" to Schema.string("Tipo de reto breve: Situación cotidiana, Reto práctico, Razonamiento, Memoria o Comprensión"),
                    "questionText" to Schema.string("Pregunta natural en español de Colombia, máximo 25 palabras"),
                    "scenarioContext" to Schema.string("Contexto imprescindible y breve, máximo 25 palabras; vacío si la pregunta se entiende sola"),
                    "liveInsightBanner" to Schema.string("Mensaje animado y real basado exclusivamente en respuestas previas (sin inventar datos)"),
                    "options" to Schema.array(
                        Schema.obj(
                            properties = mapOf(
                                "id" to Schema.string(),
                                "text" to Schema.string("Opción natural, clara y de máximo 12 palabras"),
                                "approachTag" to Schema.enumeration(LearningApproach.entries.map { it.key }),
                                "correctForMiniTask" to Schema.boolean("true si resuelve correctamente el mini reto cognitivo o siempre true si es de preferencia práctica")
                            )
                        )
                    )
                )
            )
        }
    }

    private val profileAnalysisConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = Schema.obj(
                properties = mapOf(
                    "primaryApproach" to Schema.enumeration(LearningApproach.entries.map { it.key }),
                    "secondaryApproaches" to Schema.array(Schema.enumeration(LearningApproach.entries.map { it.key })),
                    "scores" to Schema.array(
                        Schema.obj(
                            properties = mapOf(
                                "approach" to Schema.enumeration(LearningApproach.entries.map { it.key }),
                                "score" to Schema.integer("Puntaje de 20 a 98 basado en evidencia real")
                            )
                        )
                    ),
                    "strengths" to Schema.array(Schema.string("Fortaleza educativa concreta")),
                    "strategies" to Schema.array(Schema.string("Estrategia práctica recomendada")),
                    "explanation" to Schema.string("Explicación sencilla, motivadora y sin etiquetas psicológicas rígidas"),
                    "confidencePercent" to Schema.integer("Confianza real de la evaluación entre 65 y 95")
                )
            )
        }
    }

    private val topicOrganizerConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = Schema.obj(
                properties = mapOf(
                    "topics" to Schema.array(
                        Schema.obj(
                            properties = mapOf(
                                "title" to Schema.string("Título claro y atractivo del tema"),
                                "subject" to Schema.string("Área académica colombiana: Derecho, Literatura, Lengua Castellana, Matemáticas, Álgebra, Español, Inglés, Japonés, Ciencias Naturales, Ciencias Sociales, etc."),
                                "summary" to Schema.string("Resumen motivador de 1-2 frases"),
                                "recommendedApproach" to Schema.enumeration(LearningApproach.entries.map { it.key }),
                                "lessonTitles" to Schema.array(Schema.string("Título de micro-lección de 3-7 min (exactamente 4 lecciones progresivas)"))
                            )
                        )
                    )
                )
            )
        }
    }

    private val lessonConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = Schema.obj(
                properties = mapOf(
                    "lessonTitle" to Schema.string(),
                    "estimatedMinutes" to Schema.integer("Duración entre 3 y 7 minutos"),
                    "learningObjective" to Schema.string("Objetivo medible en una frase"),
                    "microIntroTitle" to Schema.string("Título corto del concepto clave"),
                    "microIntroBody" to Schema.string("Explicación clara y concisa (máximo 70 palabras, sin bloques largos)"),
                    "colombianExample" to Schema.string("Ejemplo real y cercano al contexto colombiano"),
                    "reviewSummary" to Schema.string("Repaso breve de la idea que el estudiante debe recordar"),
                    "petEncouragement" to Schema.string("Frase breve y alegre de la mascota acompañando la clase"),
                    "activities" to Schema.array(
                        Schema.obj(
                            properties = mapOf(
                                "id" to Schema.string(),
                                "kind" to Schema.enumeration(ActivityKind.entries.map { it.key }),
                                "prompt" to Schema.string("Consigna clara de la actividad"),
                                "contextCard" to Schema.string("Caso cotidiano, oración con espacio _____, o contexto breve"),
                                "options" to Schema.array(Schema.string("Opciones de respuesta o pasos desordenados")),
                                "correctAnswer" to Schema.string("Respuesta correcta exacta; para order_steps separar los pasos en orden correcto con '|'"),
                                "matchPairs" to Schema.array(
                                    Schema.obj(
                                        properties = mapOf(
                                            "left" to Schema.string(),
                                            "right" to Schema.string()
                                        )
                                    )
                                ),
                                "hint" to Schema.string("Pista pedagógica sin regalar la respuesta"),
                                "explanation" to Schema.string("Explicación breve e inmediata del porqué"),
                                "alternativeExample" to Schema.string("Otro ejemplo sencillo en caso de que el estudiante no comprenda")
                            )
                        )
                    )
                )
            )
        }
    }

    private val openAnswerConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = Schema.obj(
                properties = mapOf(
                    "understood" to Schema.boolean(),
                    "scoreOutOfFive" to Schema.double("Nota justa entre 0.0 y 5.0 según comprensión real"),
                    "feedback" to Schema.string("Retroalimentación empática, precisa y constructiva"),
                    "improvementTip" to Schema.string("Consejo puntual para afianzar el concepto"),
                    "alternativeExample" to Schema.string("Nuevo ejemplo cotidiano colombiano para reforzar")
                )
            )
        }
    }

    private val minigameConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = Schema.obj(
                properties = mapOf(
                    "title" to Schema.string("Nombre divertido del minijuego"),
                    "gameModeLabel" to Schema.string("Tipo de minijuego adaptado al enfoque"),
                    "storyIntro" to Schema.string("Introducción breve donde participa la mascota virtual del estudiante"),
                    "rounds" to Schema.array(
                        Schema.obj(
                            properties = mapOf(
                                "prompt" to Schema.string("Situación o reto de la ronda integrando el tema académico"),
                                "petActionCue" to Schema.string("Acción o frase de la mascota en esta ronda"),
                                "options" to Schema.array(Schema.string("3 o 4 decisiones/respuestas posibles")),
                                "correctOption" to Schema.string("Opción exactamente igual a una de options"),
                                "feedbackWin" to Schema.string("Celebración y explicación breve al acertar"),
                                "feedbackTryAgain" to Schema.string("Explicación amigable si se equivoca")
                            )
                        )
                    )
                )
            )
        }
    }

    private val evolutionConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = Schema.obj(
                properties = mapOf(
                    "evolved" to Schema.boolean("true solo si hay evidencia real de mejora con otro enfoque"),
                    "newPrimaryApproach" to Schema.enumeration(LearningApproach.entries.map { it.key }),
                    "scores" to Schema.array(
                        Schema.obj(
                            properties = mapOf(
                                "approach" to Schema.enumeration(LearningApproach.entries.map { it.key }),
                                "score" to Schema.integer("Puntaje actualizado 15..99")
                            )
                        )
                    ),
                    "noticeMessage" to Schema.string("Notificación motivadora solo si evolved=true")
                )
            )
        }
    }

    // --- METHODS (ALL PROTECTED BY AUTOMATIC MODEL FALLBACK & VALIDATION) ---

    override suspend fun generateNextDiagnosticQuestion(
        nickname: String,
        age: Long,
        grade: String,
        stepDecision: DiagnosticStepDecision,
        previousAnswers: List<DiagnosticAnswerRecord>,
        excludedQuestions: List<String>
    ): DiagnosticQuestion {
        // The bundled bank is available immediately; network is only needed
        // when the alternatives for this step have been exhausted.
        LocalDiagnosticQuestions.select(age, grade, stepDecision, previousAnswers, excludedQuestions)?.let {
            return it
        }
        val stepIndex = stepDecision.nextStepIndex
        val estimatedTotal = stepDecision.adaptiveEstimatedTotal
        val historySummary = if (previousAnswers.isEmpty()) {
            "Aún no hay respuestas previas (esta es la pregunta 1)."
        } else {
            previousAnswers.joinToString("\n") {
                "- Paso ${it.stepIndex + 1} (${it.categoryLabel}): pregunta='${it.questionText.take(100)}' | eligió='${it.selectedOptionText}' [enfoque=${it.approachTag}, resolvióBien=${it.solvedCorrectly}]"
            }
        }
        val targetStrategies = stepDecision.targetStrategiesToProbe.joinToString(", ") { it.displayName }

        val rejectedSummary = excludedQuestions.takeLast(6).joinToString("\n") { "- ${it.take(240)}" }
        val prompt = """
            Crea un reto breve de Kiani, una app educativa para estudiantes de Colombia de distintos niveles y edades.
            Edad: $age años. Nivel registrado: $grade. No conoces su carrera ni sus materias concretas.
            Reto #${stepIndex + 1}; estimado adaptable: $estimatedTotal.
            Dimensión objetivo: ${stepDecision.nextCognitiveDimension}.
            Estrategias a contrastar: $targetStrategies.
            Enfoques válidos para approachTag: $approachesLegend.
            Historial de respuestas (adapta y evita repetir situaciones):
            $historySummary
            Preguntas que no se entendieron (no cuentan como respuestas ni errores):
            $rejectedSummary

            Reglas:
            - Si hay preguntas rechazadas, conserva la dimensión objetivo pero usa una situación distinta, palabras más fáciles y ninguna pregunta rechazada. No extraigas conclusiones sobre la persona a partir de esos rechazos.
            - Ajusta vocabulario, dificultad y situación a edad y nivel, sin inferir la profesión, carrera, intereses ni conocimientos especializados.
            - Usa situaciones familiares: juegos, historias, organizar una salida, recordar instrucciones, resolver un problema diario, estudiar un tema general. No programación, ingeniería, jerga universitaria ni tecnicismos. Cualquier conocimiento necesario debe estar en el enunciado.
            - Estilo quiz juvenil y natural; plantea una sola situación y una sola pregunta. questionText máximo 25 palabras; scenarioContext vacío salvo si aporta información necesaria (máximo 25 palabras). No dupliques contenido.
            - Cuatro opciones breves (máximo 12 palabras cada una), distintas y comprensibles, con IDs únicos y approachTag distintos de la lista. No menciones los nombres de los enfoques al estudiante.
            - Alterna preferencias con retos observables de comprensión, memoria, deducción o aplicación, siguiendo la dimensión objetivo. En preferencias todas las opciones son válidas; en retos objetivos la corrección debe depender de la evidencia dada, no del enfoque preferido.
            - No etiquetes psicológicamente ni sugieras una forma única de aprender. No penalices el ritmo de respuesta.
            - categoryLabel: título breve cotidiano. liveInsightBanner: máximo 12 palabras, sin inventar conclusiones ni elogios por aciertos no observados. En el primer reto solo una bienvenida.
        """.trimIndent()

        return AiModelFallbackPolicy.executeWithFallback(
            operationName = "diagnostic_question",
            primaryModel = primaryModel(GeminiModelRegistry.FAST_LITE),
            fallbackModel = fallbackModel(GeminiModelRegistry.PRIMARY_FLASH),
            timeoutMs = DIAGNOSTIC_QUESTION_TIMEOUT_MS
        ) { modelName ->
            val response = generateText("diagnostic_question", modelName, prompt) { diagnosticQuestionConfig }
            val json = JSONObject(response ?: error("Respuesta vacía del motor educativo"))
            val optionsArr = json.getJSONArray("options")
            val options = (0 until optionsArr.length()).map { i ->
                val o = optionsArr.getJSONObject(i)
                DiagnosticOption(
                    id = "opt_${stepIndex}_$i",
                    text = o.getString("text"),
                    approachTag = o.getString("approachTag"),
                    correctForMiniTask = o.getBoolean("correctForMiniTask")
                )
            }
            val rawQuestion = DiagnosticQuestion(
                stepIndex = stepIndex,
                totalSteps = estimatedTotal,
                categoryLabel = json.optString("categoryLabel", "Reto adaptativo"),
                questionText = json.getString("questionText"),
                scenarioContext = json.optString("scenarioContext", ""),
                liveInsightBanner = json.optString("liveInsightBanner", "¡Genial! Cada respuesta nos ayuda a conocerte mejor."),
                options = options
            )
            DiagnosticQuestionQuality.requireUsable(rawQuestion, excludedQuestions + previousAnswers.map { it.questionText })
            AiResponseValidator.validateDiagnosticQuestion(rawQuestion)
        }
    }

    override suspend fun analyzeLearningProfile(
        nickname: String,
        age: Long,
        grade: String,
        answers: List<DiagnosticAnswerRecord>
    ): LearningProfileAnalysis {
        // The local assessment has a deterministic answer key and can be
        // analyzed without a model request. Mixed/legacy sessions retain AI.
        if (answers.isNotEmpty() && answers.all(LocalDiagnosticQuestions::containsAnswer)) {
            return com.example.domain.pedagogy.LocalLearningRecommendation.analyze(answers)
        }
        val safeNick = PrivacySanitizer.sanitizeNickname(nickname)
        val summary = answers.joinToString("\n") {
            "Paso ${it.stepIndex + 1} (${it.categoryLabel}): Pregunta='${it.questionText}' | Respuesta='${it.selectedOptionText}' | Enfoque='${it.approachTag}' | AciertosMiniReto=${it.solvedCorrectly}"
        }
        val prompt = """
            Analiza TODAS las respuestas REALES (${answers.size} pasos adaptativos) del diagnóstico de $safeNick ($age años, grado $grade en Colombia) en Kiani.
            Respuestas registradas:
            $summary
            
            Enfoques educativos a considerar: $approachesLegend.
            Teorías pedagógicas del motor interno: $strategiesLegend.
            
            Instrucciones:
            - Identifica la combinación actual de estrategias que mejores resultados promete según evidencia real de comprensión y resolución (nunca como categoría permanente ni diagnóstico psicológico).
            - Las preguntas con categoría 'Preferencia cotidiana' expresan preferencias declaradas; su marca de acierto no es una prueba de rendimiento. En 'Reto práctico' el enfoque identifica la habilidad explorada, no una preferencia inferida de la opción elegida. Separa esos dos tipos de evidencia. No deduzcas superioridad de una estrategia solo por elegirla.
            - Entrega puntajes (20..96) para al menos 6 enfoques reflejando las respuestas reales.
            - Incluye 3 fortalezas sustentadas y 3 estrategias concretas, ajustadas a la edad y al nivel registrado en Colombia. No supongas una carrera. Presenta enfoques complementarios (dos o más si existe evidencia), no inventes fortalezas ni clasifiques a la persona en un estilo fijo.
            - Redacta explanation en tono cercano aclarando explícitamente que este perfil evoluciona con la práctica y puede variar según la materia (Derecho, Matemáticas, Literatura, Idiomas, Ciencias, etc.).
        """.trimIndent()

        return AiModelFallbackPolicy.executeWithFallback(
            operationName = "profile_analysis",
            primaryModel = primaryModel(GeminiModelRegistry.PRIMARY_FLASH),
            fallbackModel = fallbackModel(GeminiModelRegistry.FAST_LITE),
            timeoutMs = AI_TIMEOUT_MS
        ) { modelName ->
            val response = generateText("profile_analysis", modelName, prompt) { profileAnalysisConfig }
            val json = JSONObject(response ?: error("Respuesta vacía del motor educativo"))
            val scoresMap = mutableMapOf<String, Long>()
            val scoresArr = json.optJSONArray("scores") ?: JSONArray()
            for (i in 0 until scoresArr.length()) {
                val item = scoresArr.getJSONObject(i)
                val key = LearningApproach.fromKey(item.optString("approach")).key
                scoresMap[key] = item.optLong("score", 55L).coerceIn(15L, 98L)
            }
            val raw = LearningProfileAnalysis(
                primaryApproach = LearningApproach.fromKey(json.getString("primaryApproach")).key,
                secondaryApproaches = json.optJSONArray("secondaryApproaches").toStringList()
                    .map { LearningApproach.fromKey(it).key },
                approachScores = scoresMap,
                strengths = json.optJSONArray("strengths").toStringList(),
                strategies = json.optJSONArray("strategies").toStringList(),
                explanation = json.getString("explanation"),
                confidencePercent = json.optLong("confidencePercent", 82L).coerceIn(60L, 96L)
            )
            AiResponseValidator.validateProfileAnalysis(raw)
        }
    }

    override suspend fun organizeTopicsIntoPaths(
        rawTopicsInput: String,
        profile: StudentProfile
    ): List<OrganizedTopicDraft> {
        val safeInput = PrivacySanitizer.redactPersonalData(rawTopicsInput)
        val safeNick = PrivacySanitizer.sanitizeNickname(profile.nickname)
        val subjectCatalog = SubjectCurriculumCatalog.subjectTaxonomyPromptSummary()
        val subjectPrefs = if (profile.subjectStrategyMap.isEmpty()) {
            "Sin historial por materia aún"
        } else {
            profile.subjectStrategyMap.entries.joinToString(", ") { "${it.key} -> ${it.value}" }
        }

        val prompt = """
            El estudiante $safeNick (grado ${profile.gradeLabel} en Colombia) quiere aprender los siguientes temas hoy en Kiani:
            "$safeInput"
            
            Enfoque predominante general actual: ${LearningApproach.fromKey(profile.primaryApproach).title}.
            Estrategias observadas por materia: $subjectPrefs.
            Materias principales soportadas: $subjectCatalog (y cualquier otro tema académico válido introducido por el estudiante).
            
            Organiza automáticamente estos temas (pueden venir separados por comas, saltos de línea o en una frase) en una ruta de aprendizaje clara, progresiva y rigurosa.
            Reglas:
            - Si algún texto no es apropiado para menores, ignóralo o redirígelo a un tema escolar constructivo.
            - Máximo 5 temas por solicitud.
            - Clasifica cada tema en su materia exacta (ej. Derecho, Literatura, Lengua Castellana, Matemáticas, Álgebra, Español, Inglés, Japonés, Ciencias Naturales, Ciencias Sociales u otra disciplina académica precisa).
            - Cada tema debe tener exactamente 4 micro-lecciones progresivas de 3 a 7 minutos (títulos cortos y claros).
            - Asegura precisión académica (Constitución Política de Colombia 1991, RAE, álgebra/matemáticas, gramática inglesa/japonesa con kana+romaji, ciencias).
        """.trimIndent()

        return AiModelFallbackPolicy.executeWithFallback(
            operationName = "topic_organizer",
            primaryModel = primaryModel(GeminiModelRegistry.PRIMARY_FLASH),
            fallbackModel = fallbackModel(GeminiModelRegistry.FAST_LITE),
            timeoutMs = AI_TIMEOUT_MS
        ) { modelName ->
            val response = generateText("topic_organizer", modelName, prompt) { topicOrganizerConfig }
            val json = JSONObject(response ?: error("Respuesta vacía del motor educativo"))
            val arr = json.getJSONArray("topics")
            val drafts = (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                OrganizedTopicDraft(
                    title = obj.getString("title"),
                    subject = obj.optString("subject", "General"),
                    summary = obj.optString("summary", ""),
                    recommendedApproach = LearningApproach.fromKey(obj.optString("recommendedApproach")).key,
                    lessonTitles = obj.optJSONArray("lessonTitles").toStringList()
                )
            }
            AiResponseValidator.validateTopicDrafts(drafts)
        }
    }

    override suspend fun generateAdaptiveLesson(
        profile: StudentProfile,
        pet: VirtualPet?,
        topic: LearningTopic,
        lessonIndex: Int,
        evaluationType: EvaluationType,
        recentWeakConcepts: List<String>,
        instructionalPlan: AdaptiveInstructionalPlan?
    ): GeneratedLesson {
        val safeNick = PrivacySanitizer.sanitizeNickname(profile.nickname)
        val primaryStrategy = instructionalPlan?.primaryStrategy
            ?: PedagogicalStrategy.fromKey(profile.primaryApproach)
        val approach = primaryStrategy.mappedApproach
        val subjectProfile = SubjectCurriculumCatalog.profileFor(topic.subject)
        val lessonTitle = topic.lessonTitles.getOrNull(lessonIndex) ?: "Lección ${lessonIndex + 1}: ${topic.title}"
        val petName = pet?.name ?: "Kiani"
        val weakText = if (recentWeakConcepts.isEmpty()) "Ninguna registrada aún" else recentWeakConcepts.joinToString(", ")
        val maxWords = instructionalPlan?.maxIntroWords ?: 65
        val zpdLevel = instructionalPlan?.zpdScaffoldingLevel ?: 2
        val targetDifficulty = instructionalPlan?.targetDifficulty ?: topic.difficultyLevel.toInt()
        val formats = instructionalPlan?.contentFormats ?: subjectProfile.recommendedFormats
        val supportingNames = instructionalPlan?.supportingStrategies?.joinToString(", ") { it.displayName }
            ?: "Teoría de la carga cognitiva, Recuperación activa"

        val modeInstruction = when (evaluationType) {
            EvaluationType.QUIZ_LECCION ->
                "Micro-lección interactiva de 3 a 7 minutos: explicación ultra clara + 5 actividades variadas integrando ${formats.joinToString(", ")} (al menos 1 case_scenario o multiple_choice, 1 fill_blank, 1 true_false, 1 order_steps o match_pairs, y 1 open_ended evaluada por IA)."
            EvaluationType.MINITEST_ADAPTATIVO ->
                "MINITEST ADAPTATIVO DE REEVALUACIÓN (4 actividades enfocadas): detectamos estancamiento previo. Cambia completamente la metodología usando ${primaryStrategy.displayName} (${formats.joinToString(", ")}) con preguntas diagnósticas claras para desbloquear la comprensión sin presionar por tiempo."
            EvaluationType.EXAMEN_TEMA ->
                "Examen riguroso del tema (5 preguntas exigentes con situaciones nuevas, casos de estudio y 1 pregunta abierta para verificar comprensión y transferencia real en escala colombiana 0.0-5.0)."
            EvaluationType.REPASO_ESPACIADO ->
                "Sesión de recuperación activa y repetición espaciada: PROHIBIDO repetir preguntas mecánicas. Reformula el concepto con analogías, debates o casos aplicados completamente nuevos."
            EvaluationType.EXAMEN_SORPRESA ->
                "Desafío sorpresa breve (4 preguntas rápidas y aplicadas) anunciado por $petName para comprobar retención real sin presión."
            else ->
                "Evaluación integradora con 5 actividades variadas y aplicadas."
        }

        val prompt = """
            Eres Mochi, el profesor de Kiani. Explica con empatía, sin asumir rasgos fijos ni inventar hechos.
            Crea una experiencia educativa real, precisa y motivadora en español para $safeNick (${profile.age} años, ${profile.gradeLabel}, Colombia) en Kiani.
            Tema: "${topic.title}" (Materia: ${subjectProfile.canonicalName}).
            Guía curricular de la materia: ${subjectProfile.curriculumGuidance}
            Subtema/Lección: "$lessonTitle".
            Nivel de dificultad objetivo: $targetDifficulty/5.
            
            PLAN DEL MOTOR PEDAGÓGICO ADAPTATIVO:
            - Estrategia principal: ${primaryStrategy.displayName} -> ${primaryStrategy.instructionDirective}
            - Estrategias de apoyo: $supportingNames.
            - Formatos de contenido a integrar: ${formats.joinToString(", ")} (puedes combinar lecturas breves, historias, ejemplos cotidianos, juegos, simulaciones, debates, ejercicios prácticos, analogías, preguntas socráticas y casos de estudio).
            - Nivel de andamiaje Vygotsky (ZDP): $zpdLevel/3.
            - Dificultades previas a reforzar: $weakText.
            - Mascota acompañante mochi: $petName.
            
            Tipo de sesión: $modeInstruction
            
            Reglas estrictas de calidad y Carga Cognitiva:
            - Devuelve learningObjective, microIntroBody, colombianExample, activities y reviewSummary como partes distintas.
            - microIntroBody <= $maxWords palabras (cero muros de texto).
            - Si la materia es Japonés, incluye hiragana/katakana + romaji + significado claro. Si es Inglés, alterna instrucciones claras y práctica comunicativa real. Si es Derecho, usa Constitución de Colombia 1991 y casos ciudadanos reales.
            - Para cada actividad:
              * multiple_choice / case_scenario: 4 opciones claras en options; correctAnswer debe coincidir EXACTAMENTE con una opción.
              * true_false: options = ["Verdadero", "Falso"]; correctAnswer = "Verdadero" o "Falso".
              * fill_blank: contextCard contiene la oración con "____"; options vacío o 3 palabras sugeridas; correctAnswer es la palabra/expresión exacta.
              * order_steps: options contiene 3 o 4 pasos en orden DESORDENADO; correctAnswer contiene esos mismos pasos en el ORDEN CORRECTO unidos por "|".
              * match_pairs: matchPairs contiene 3 pares {left, right}; options vacío; correctAnswer = "match".
              * open_ended: pregunta socrática o de aplicación real; options vacío; correctAnswer resume los criterios clave esperados.
            - Incluye SIEMPRE hint (andamiaje sin regalar la respuesta), explanation y alternativeExample útiles.
        """.trimIndent()

        val cacheKey = if (evaluationType == EvaluationType.QUIZ_LECCION && profile.userId.isNotBlank()) {
            PreparedLessonCache.key("lesson-preview-v1", profile.userId, topic.id, lessonIndex.toString(),
                topic.completedLessons.toString(), prompt)
        } else null
        if (cacheKey != null) preparedLessons.get(cacheKey)?.let { return it }
        else preparedLessons.clear()

        val lesson = AiModelFallbackPolicy.executeWithFallback(
            operationName = "adaptive_lesson",
            primaryModel = primaryModel(GeminiModelRegistry.PRIMARY_FLASH),
            fallbackModel = fallbackModel(GeminiModelRegistry.FAST_LITE),
            timeoutMs = AI_TIMEOUT_MS
        ) { modelName ->
            val response = generateText("adaptive_lesson", modelName, prompt) { lessonConfig }
            val json = JSONObject(response ?: error("Respuesta vacía del motor educativo"))
            val activitiesArr = json.getJSONArray("activities")
            val activities = (0 until activitiesArr.length()).map { i ->
                val a = activitiesArr.getJSONObject(i)
                val pairsArr = a.optJSONArray("matchPairs") ?: JSONArray()
                val pairs = (0 until pairsArr.length()).map { pIdx ->
                    val p = pairsArr.getJSONObject(pIdx)
                    MatchPair(left = p.optString("left"), right = p.optString("right"))
                }.filter { it.left.isNotBlank() && it.right.isNotBlank() }

                LessonActivity(
                    id = a.optString("id", "act_$i"),
                    kind = ActivityKind.fromKey(a.optString("kind")),
                    prompt = a.getString("prompt"),
                    contextCard = a.optString("contextCard", ""),
                    options = a.optJSONArray("options").toStringList(),
                    correctAnswer = a.optString("correctAnswer", ""),
                    matchPairs = pairs,
                    hint = a.optString("hint", "Piensa en el concepto principal y cómo se aplica."),
                    explanation = a.optString("explanation", ""),
                    alternativeExample = a.optString("alternativeExample", "")
                )
            }

            fun requiredText(key: String, maximum: Int): String {
                val value = (json.opt(key) as? String)?.trim().orEmpty()
                require(value.isNotBlank()) { "La IA no devolvió una clase completa." }
                return value.take(maximum)
            }
            val rawLesson = GeneratedLesson(
                topicId = topic.id,
                topicTitle = topic.title,
                lessonIndex = lessonIndex,
                lessonTitle = json.optString("lessonTitle", lessonTitle),
                evaluationType = evaluationType,
                approachUsed = approach.key,
                strategyUsed = primaryStrategy.key,
                contentFormatsUsed = formats,
                estimatedMinutes = json.optInt("estimatedMinutes", 5).coerceIn(3, 7),
                microIntroTitle = json.optString("microIntroTitle", lessonTitle),
                microIntroBody = requiredText("microIntroBody", 650),
                colombianExample = requiredText("colombianExample", 500),
                petEncouragement = json.optString("petEncouragement", "¡Vamos juntos con esta lección!"),
                activities = activities,
                learningObjective = requiredText("learningObjective", 240),
                reviewSummary = requiredText("reviewSummary", 420)
            )
            AiResponseValidator.validateLesson(rawLesson)
        }
        if (cacheKey != null) preparedLessons.put(cacheKey, lesson)
        return lesson
    }

    override suspend fun evaluateOpenAnswer(
        topicTitle: String,
        questionPrompt: String,
        expectedCriteria: String,
        studentAnswer: String,
        profile: StudentProfile
    ): OpenAnswerGrade {
        val safeNick = PrivacySanitizer.sanitizeNickname(profile.nickname)
        val safeAnswer = PrivacySanitizer.redactPersonalData(studentAnswer)
        val prompt = """
            Eres Mochi, el evaluador de Kiani. Distingue el razonamiento demostrado de la ortografía o la rapidez.
            Evalúa de manera justa y pedagógica la respuesta abierta de $safeNick (${profile.gradeLabel}, Colombia) en Kiani.
            Tema: "$topicTitle"
            Pregunta: "$questionPrompt"
            Criterios esperados: "$expectedCriteria"
            Respuesta del estudiante: "$safeAnswer"
            
            Califica en escala colombiana de 0.0 a 5.0 (umbral de aprobación: ${profile.passingGrade}) basándote únicamente en la comprensión conceptual y aplicación real demostrada.
            Da retroalimentación empática, explica cualquier error sin regañar y ofrece una analogía o ejemplo cotidiano alternativo si le faltó precisión.
        """.trimIndent()

        return AiModelFallbackPolicy.executeWithFallback(
            operationName = "open_answer",
            primaryModel = primaryModel(GeminiModelRegistry.PRIMARY_FLASH),
            fallbackModel = fallbackModel(GeminiModelRegistry.FAST_LITE),
            timeoutMs = AI_TIMEOUT_MS
        ) { modelName ->
            val response = generateText("open_answer", modelName, prompt) { openAnswerConfig }
            val json = JSONObject(response ?: error("Respuesta vacía del motor educativo"))
            val score = (json.opt("scoreOutOfFive") as? Number)?.toDouble() ?: Double.NaN
            val rawGrade = OpenAnswerGrade(
                understood = score >= profile.passingGrade,
                scoreOutOfFive = score,
                feedback = (json.opt("feedback") as? String).orEmpty(),
                improvementTip = json.optString("improvementTip", ""),
                alternativeExample = json.optString("alternativeExample", "")
            )
            AiResponseValidator.validateOpenAnswerGrade(rawGrade, profile.passingGrade)
        }
    }

    override suspend fun generateAdaptiveMinigame(
        profile: StudentProfile,
        pet: VirtualPet?,
        topic: LearningTopic
    ): AdaptiveMinigame {
        val safeNick = PrivacySanitizer.sanitizeNickname(profile.nickname)
        val subjectKey = SubjectCurriculumCatalog.normalizeSubject(topic.subject)
        val strategyForSubject = profile.subjectStrategyMap[subjectKey]?.let { PedagogicalStrategy.fromKey(it) }
            ?: PedagogicalStrategy.fromKey(profile.primaryApproach)
        val approach = strategyForSubject.mappedApproach
        val petName = pet?.name ?: "Kiani"

        val prompt = """
            Diseña un minijuego educativo corto y súper entretenido (4 rondas) para $safeNick (${profile.gradeLabel}, Colombia) en Kiani.
            Tema académico integrado: "${topic.title}" ($subjectKey).
            Estrategia pedagógica activa para esta materia: ${strategyForSubject.displayName} (${approach.minigameStyle}).
            Mascota mochi protagonista que acompaña al estudiante: $petName (etapa ${pet?.petStage?.label ?: "Bebé"}).
            
            Instrucciones:
            - Integra el tema académico directamente en la aventura, simulación, debate o acertijo del minijuego.
            - Cada ronda debe tener 3 o 4 opciones distintas y correctOption DEBE coincidir textualmente con una de las opciones.
        """.trimIndent()

        return AiModelFallbackPolicy.executeWithFallback(
            operationName = "adaptive_minigame",
            primaryModel = primaryModel(GeminiModelRegistry.PRIMARY_FLASH),
            fallbackModel = fallbackModel(GeminiModelRegistry.FAST_LITE),
            timeoutMs = AI_TIMEOUT_MS
        ) { modelName ->
            val response = generateText("adaptive_minigame", modelName, prompt) { minigameConfig }
            val json = JSONObject(response ?: error("Respuesta vacía del motor educativo"))
            val roundsArr = json.getJSONArray("rounds")
            val rounds = (0 until roundsArr.length()).map { i ->
                val r = roundsArr.getJSONObject(i)
                val opts = r.optJSONArray("options").toStringList()
                val correct = r.optString("correctOption", opts.firstOrNull().orEmpty())
                MinigameRound(
                    prompt = r.getString("prompt"),
                    petActionCue = r.optString("petActionCue", "$petName rebota con entusiasmo."),
                    options = opts,
                    correctOption = if (correct in opts) correct else opts.firstOrNull().orEmpty(),
                    feedbackWin = r.optString("feedbackWin", "¡Excelente jugada!"),
                    feedbackTryAgain = r.optString("feedbackTryAgain", "¡Casi! Revisa la pista y sigue adelante.")
                )
            }
            val rawGame = AdaptiveMinigame(
                title = json.optString("title", "Misión con $petName"),
                topicId = topic.id,
                topicTitle = topic.title,
                approachUsed = approach.key,
                gameModeLabel = json.optString("gameModeLabel", strategyForSubject.displayName),
                storyIntro = json.optString("storyIntro", "¡$petName necesita tu ayuda para superar este reto!"),
                rounds = rounds
            )
            AiResponseValidator.validateMinigame(rawGame)
        }
    }

    override suspend fun evaluateAdaptiveProfileEvolution(
        profile: StudentProfile,
        recentEvaluations: List<EvaluationRecord>
    ): ProfileEvolutionResult? {
        if (recentEvaluations.size < 2) return null
        val safeNick = PrivacySanitizer.sanitizeNickname(profile.nickname)
        val evalSummary = recentEvaluations.take(10).joinToString("\n") {
            "- Tema='${it.topicTitle}', Tipo=${it.evaluationType}, Enfoque=${it.approachUsed}, Estrategia=${it.strategyUsed}, Nota=${it.grade}/5.0, Aprobado=${it.passed}"
        }
        val prompt = """
            Evalúa si el perfil de aprendizaje de $safeNick debe evolucionar con base en su historial REAL de rendimiento.
            Enfoque predominante actual: ${profile.primaryApproach}
            Puntajes actuales: ${profile.approachScores}
            Historial de evaluaciones recientes:
            $evalSummary
            
            Reglas:
            - No asumas que responder rápido significa aprender mejor; evalúa comprensión real (notas y retención en repasos/exámenes).
            - Un estudiante puede tener múltiples enfoques fuertes al mismo tiempo.
            - Si detectas evidencia real de que destaca en otro enfoque o consolida una nueva fortaleza, pon evolved=true y redacta un noticeMessage motivador.
            - Si aún no hay cambio significativo, pon evolved=false y actualiza suavemente los puntajes reflejando el historial.
        """.trimIndent()

        return try {
            AiModelFallbackPolicy.executeWithFallback(
                operationName = "profile_evolution",
                primaryModel = primaryModel(GeminiModelRegistry.PRIMARY_FLASH),
                fallbackModel = fallbackModel(GeminiModelRegistry.FAST_LITE),
                timeoutMs = AI_TIMEOUT_MS
            ) { modelName ->
                val response = generateText("profile_evolution", modelName, prompt) { evolutionConfig }
                val json = JSONObject(response ?: error("Respuesta vacía del motor educativo"))
                val scoresMap = mutableMapOf<String, Long>()
                val arr = json.optJSONArray("scores") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    scoresMap[LearningApproach.fromKey(item.optString("approach")).key] =
                        item.optLong("score", 60L).coerceIn(15L, 99L)
                }
                ProfileEvolutionResult(
                    evolved = json.optBoolean("evolved", false),
                    newPrimaryApproach = LearningApproach.fromKey(json.optString("newPrimaryApproach", profile.primaryApproach)).key,
                    updatedScores = scoresMap,
                    noticeMessage = json.optString("noticeMessage", "")
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error evaluating adaptive evolution across primary and fallback models", e)
            null
        }
    }

    override suspend fun generatePetDialogue(
        profile: StudentProfile,
        pet: VirtualPet,
        topics: List<LearningTopic>,
        contextHint: String
    ): String {
        val safeNick = PrivacySanitizer.sanitizeNickname(profile.nickname)
        val topicsList = topics.take(4).joinToString(", ") { "${it.title} (${it.statusEnum.label})" }
            .ifBlank { "aún explorando primeros temas" }
        val memoriesText = pet.memories.takeLast(3).joinToString(" | ").ifBlank { "recién nacida" }
        val prompt = """
            Eres ${pet.name}, la tierna mascota virtual inspirada en un mochi (etapa: ${pet.petStage.label}, estado emocional: ${pet.emotionalState}) de $safeNick, estudiante de ${profile.gradeLabel} en Colombia dentro de Kiani.
            Saldo actual: ${profile.eduCoins} EduCoins. Nivel: ${profile.level}. Racha: ${profile.streakDays} días.
            Temas estudiados: $topicsList.
            Recuerdos recientes: $memoriesText.
            Situación actual: $contextHint.
            
            Responde con UNA sola frase corta (máximo 25 palabras), tierna, alegre y motivadora en español de Colombia.
            Regla clave: NUNCA hagas sentir culpable al estudiante por ausentarse ni por equivocarse.
        """.trimIndent()

        // Pet dialogue starts on fast/low-cost gemini-3.5-flash-lite and falls back to gemini-3.8-flash if needed
        return AiModelFallbackPolicy.executeWithFallback(
            operationName = "pet_dialogue",
            primaryModel = primaryModel(GeminiModelRegistry.FAST_LITE),
            fallbackModel = fallbackModel(GeminiModelRegistry.PRIMARY_FLASH),
            timeoutMs = AI_TIMEOUT_MS
        ) { modelName ->
            val response = generateText("pet_dialogue", modelName, prompt) { null }
            response?.trim()?.take(240)?.ifBlank { "¡Hoy es un gran día para aprender juntos!" }
                ?: "¡Hoy es un gran día para aprender juntos!"
        }
    }

    override fun streamTutorResponse(
        profile: StudentProfile,
        topics: List<LearningTopic>,
        evaluations: List<EvaluationRecord>,
        history: List<TutorMessage>,
        userQuestion: String,
        topicContext: String
    ): Flow<String> {
        val safeNick = PrivacySanitizer.sanitizeNickname(profile.nickname)
        val safeQuestion = PrivacySanitizer.redactPersonalData(userQuestion)
        val approach = LearningApproach.fromKey(profile.primaryApproach)
        val topicsSummary = topics.take(6).joinToString("; ") {
            "${it.title} (${it.subject}, ${it.statusEnum.label}, nota prom: ${it.averageGrade})"
        }.ifBlank { "Aún no ha creado temas" }
        val weakConcepts = evaluations.take(5).flatMap { it.weakConcepts }.distinct().take(6)
            .joinToString(", ").ifBlank { "Ninguna registrada" }
        val subjectStrategies = if (profile.subjectStrategyMap.isEmpty()) {
            approach.title
        } else {
            profile.subjectStrategyMap.entries.joinToString(", ") { "${it.key}: ${it.value}" }
        }

        val systemInstruction = """
            Eres Mochi, el Tutor IA de $safeNick (${profile.age} años, ${profile.gradeLabel} en Colombia) dentro de la app Kiani.
            Estrategias activas por materia: $subjectStrategies.
            Temas en su ruta: $topicsSummary.
            Conceptos por reforzar: $weakConcepts.
            Tema seleccionado ahora: ${topicContext.ifBlank { "Consulta general" }}.
            
            Reglas pedagógicas obligatorias:
            1. Aplica método socrático, andamiaje ZDP (Vygotsky), aprendizaje significativo (Ausubel) y carga cognitiva equilibrada.
            2. Guía paso a paso para que el estudiante razone en vez de dar solo la respuesta hecha.
            3. Cubre cualquier materia académica (Derecho, Literatura, Lengua Castellana, Matemáticas, Álgebra, Español, Inglés, Japonés, Ciencias Naturales, Sociales o temas libres).
            4. Jamás pidas datos personales, nunca penalices la lentitud ni juzgues errores.
        """.trimIndent()

        gateway?.let { alternate ->
            val messages = history.takeLast(8).map { msg ->
                LearningTextGateway.Message(
                    role = if (msg.sender == "model") "assistant" else "user",
                    text = PrivacySanitizer.redactPersonalData(msg.text)
                )
            }
            return alternate.tutor(systemInstruction, messages, safeQuestion)
        }

        val recentHistory = history.takeLast(8).map { msg ->
            content(role = if (msg.sender == "model") "model" else "user") {
                text(PrivacySanitizer.redactPersonalData(msg.text))
            }
        }

        return AiModelFallbackPolicy.streamWithFallback(
            operationName = "tutor_stream",
            primaryModel = primaryModel(GeminiModelRegistry.PRIMARY_FLASH),
            fallbackModel = fallbackModel(GeminiModelRegistry.FAST_LITE),
            timeoutMs = AI_TIMEOUT_MS
        ) { modelName ->
            val model = getOrCreateModel("tutor_chat", modelName, null)
            val chat = model.startChat(
                history = listOf(
                    content("user") { text(systemInstruction) },
                    content("model") { text("¡Entendido! Acompañaré a $safeNick con claridad, preguntas socráticas y ejemplos adaptados a cada materia.") }
                ) + recentHistory
            )
            chat.sendMessageStream(safeQuestion).mapNotNull { chunk ->
                chunk.text?.takeIf { it.isNotEmpty() }
            }
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx ->
            optString(idx)?.trim()?.takeIf { it.isNotBlank() }
        }
    }
}
