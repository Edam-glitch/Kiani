package com.example.data.repository

import android.util.Log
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
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiAiRepository"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 60_000L

class GeminiAiRepository {

    private val approachesLegend = LearningApproach.entries.joinToString(", ") { "${it.key} (${it.title})" }

    // 1. Dynamic Viral Learning Test Question Model
    private val diagnosticQuestionModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "categoryLabel" to Schema.string("Tipo de reto breve: Situación cotidiana, Reto práctico, Razonamiento, Memoria o Comprensión"),
                "questionText" to Schema.string("Pregunta fresca, juvenil y directa en español de Colombia"),
                "scenarioContext" to Schema.string("Mini escenario o ejercicio práctico concreto (1 a 3 frases)"),
                "liveInsightBanner" to Schema.string("Mensaje animado y real basado exclusivamente en respuestas previas (sin inventar datos)"),
                "options" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "id" to Schema.string(),
                            "text" to Schema.string("Opción corta y clara"),
                            "approachTag" to Schema.enumeration(LearningApproach.entries.map { it.key }),
                            "correctForMiniTask" to Schema.boolean("true si resuelve correctamente el mini reto cognitivo o siempre true si es de preferencia práctica")
                        )
                    )
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    // 2. Learning Profile Analysis Model
    private val profileAnalysisModel by lazy {
        val schema = Schema.obj(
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
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    // 3. Multi-topic Organizer Model
    private val topicOrganizerModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "topics" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string("Título claro y atractivo del tema"),
                            "subject" to Schema.string("Área académica colombiana: Constitución y Civismo, Lengua Castellana, Matemáticas, Ciencias Sociales, Ciencias Naturales, Filosofía, Inglés, etc."),
                            "summary" to Schema.string("Resumen motivador de 1-2 frases"),
                            "recommendedApproach" to Schema.enumeration(LearningApproach.entries.map { it.key }),
                            "lessonTitles" to Schema.array(Schema.string("Título de micro-lección de 3-7 min (exactamente 4 lecciones progresivas)"))
                        )
                    )
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    // 4. Adaptive Interactive Lesson & Assessment Generator
    private val lessonModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "lessonTitle" to Schema.string(),
                "estimatedMinutes" to Schema.integer("Duración entre 3 y 7 minutos"),
                "microIntroTitle" to Schema.string("Título corto del concepto clave"),
                "microIntroBody" to Schema.string("Explicación clara y concisa (máximo 70 palabras, sin bloques largos)"),
                "colombianExample" to Schema.string("Ejemplo real y cercano al contexto colombiano"),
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
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    // 5. Open Answer Evaluator
    private val openAnswerModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "understood" to Schema.boolean(),
                "scoreOutOfFive" to Schema.double("Nota justa entre 0.0 y 5.0 según comprensión real"),
                "feedback" to Schema.string("Retroalimentación empática, precisa y constructiva"),
                "improvementTip" to Schema.string("Consejo puntual para afianzar el concepto"),
                "alternativeExample" to Schema.string("Nuevo ejemplo cotidiano colombiano para reforzar")
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    // 6. Adaptive Minigame Generator
    private val minigameModel by lazy {
        val schema = Schema.obj(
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
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    // 7. Adaptive Evolution Evaluator
    private val evolutionModel by lazy {
        val schema = Schema.obj(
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
                "noticeMessage" to Schema.string("Notificación motivadora solo si evolved=true, ej: '¡Tu perfil está evolucionando! Hemos descubierto que también aprendes muy bien resolviendo problemas.'")
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    // 8. Conversational Tutor & Pet Dialogue Model
    private val tutorModel by lazy {
        Firebase.ai.generativeModel(modelName = MODEL_NAME)
    }

    // --- METHODS ---

    suspend fun generateNextDiagnosticQuestion(
        nickname: String,
        age: Long,
        grade: String,
        stepIndex: Int,
        totalSteps: Int,
        previousAnswers: List<DiagnosticAnswerRecord>
    ): DiagnosticQuestion {
        val historySummary = if (previousAnswers.isEmpty()) {
            "Aún no hay respuestas previas (esta es la pregunta 1)."
        } else {
            previousAnswers.joinToString("\n") {
                "- Paso ${it.stepIndex + 1} (${it.categoryLabel}): eligió '${it.selectedOptionText}' [enfoque=${it.approachTag}, resolvióBien=${it.solvedCorrectly}]"
            }
        }

        val stepFocus = when (stepIndex) {
            0 -> "Situación cotidiana en un colegio colombiano (preferencia experiencial vs observacional vs reflexivo vs activo)"
            1 -> "Mini reto práctico de comprensión y deducción (por ejemplo un breve caso de derechos en Colombia o lógica cotidiana donde deba aplicar razonamiento, no solo autopercepción)"
            2 -> "Mini reto de memoria y asociación significativa (conectar un concepto de 10.°/11.° con un ejemplo de la vida diaria)"
            3 -> "Mini problema práctico de razonamiento o patrón matemático/científico sencillo"
            4 -> "Situación de descubrimiento y creatividad con recursos visuales, auditivos o prácticos"
            else -> "Desafío integrador de toma de decisiones reflexiva frente a un problema real"
        }

        val prompt = """
            Eres el diseñador pedagógico de Menti, una app educativa juvenil para estudiantes de Colombia (grados 10.° y 11.°).
            Estudiante: $nickname, $age años, grado $grade.
            Genera la pregunta ${stepIndex + 1} de $totalSteps del test interactivo estilo viral (ágil, entretenido, moderno) para descubrir cómo aprende mejor.
            Enfoque pedagógico de este paso: $stepFocus.
            Enfoques válidos: $approachesLegend.
            
            Historial real hasta ahora:
            $historySummary
            
            Reglas CRÍTICAS:
            - NO uses solo autopercepción; incluye un mini reto real, caso cotidiano o actividad de comprensión/razonamiento.
            - Exactamente 4 opciones, cada una con un approachTag distinto de la lista válida.
            - liveInsightBanner DEBE basarse en el historial real:
              - Si es paso 1: usa un saludo emocionante como "¡Wow! Vamos a descubrir cómo aprende tu cerebro."
              - Si hay respuestas previas, comenta una tendencia REAL observada en el historial (ej: "¡Genial! Cada respuesta nos ayuda a conocerte mejor", "Parece que disfrutas resolver casos prácticos", "¡Ya casi tenemos tu perfil!"). Nunca inventes datos que no estén en el historial.
            - No presentes esto como diagnóstico psicológico ni categoría rígida.
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                diagnosticQuestionModel.generateContent(prompt)
            }
            val json = JSONObject(response.text ?: error("Respuesta vacía de Gemini"))
            val optionsArr = json.getJSONArray("options")
            val options = (0 until optionsArr.length()).map { i ->
                val o = optionsArr.getJSONObject(i)
                DiagnosticOption(
                    id = o.optString("id", "opt_$i"),
                    text = o.getString("text"),
                    approachTag = LearningApproach.fromKey(o.optString("approachTag")).key,
                    correctForMiniTask = o.optBoolean("correctForMiniTask", true)
                )
            }
            DiagnosticQuestion(
                stepIndex = stepIndex,
                totalSteps = totalSteps,
                categoryLabel = json.optString("categoryLabel", "Reto interactivo"),
                questionText = json.getString("questionText"),
                scenarioContext = json.optString("scenarioContext", ""),
                liveInsightBanner = json.optString("liveInsightBanner", "¡Genial! Cada respuesta nos ayuda a conocerte mejor."),
                options = options
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error generating diagnostic question", e)
            throw e
        }
    }

    suspend fun analyzeLearningProfile(
        nickname: String,
        age: Long,
        grade: String,
        answers: List<DiagnosticAnswerRecord>
    ): LearningProfileAnalysis {
        val summary = answers.joinToString("\n") {
            "Paso ${it.stepIndex + 1} (${it.categoryLabel}): Pregunta='${it.questionText}' | Respuesta='${it.selectedOptionText}' | Enfoque='${it.approachTag}' | AciertosMiniReto=${it.solvedCorrectly}"
        }
        val prompt = """
            Analiza las respuestas REALES del test de aprendizaje de $nickname ($age años, grado $grade en Colombia).
            Respuestas registradas:
            $summary
            
            Enfoques educativos a considerar: $approachesLegend.
            
            Instrucciones:
            - Identifica el enfoque predominante actual y 2 o 3 enfoques complementarios respaldados por las respuestas reales.
            - Entrega puntajes (20..96) para al menos 6 enfoques reflejando las respuestas.
            - Incluye 3 fortalezas identificadas y 3 estrategias concretas recomendadas para estudiar en 10.°/11.° (contexto colombiano).
            - Redacta explanation de forma sencilla, cercana y aclarando que este perfil es flexible, evoluciona con la práctica y nunca limita sus capacidades.
            - NO uses lenguaje de diagnóstico clínico ni categorías rígidas.
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                profileAnalysisModel.generateContent(prompt)
            }
            val json = JSONObject(response.text ?: error("Respuesta vacía de Gemini"))
            val scoresMap = mutableMapOf<String, Long>()
            val scoresArr = json.optJSONArray("scores") ?: JSONArray()
            for (i in 0 until scoresArr.length()) {
                val item = scoresArr.getJSONObject(i)
                val key = LearningApproach.fromKey(item.optString("approach")).key
                scoresMap[key] = item.optLong("score", 55L).coerceIn(15L, 98L)
            }
            LearningProfileAnalysis(
                primaryApproach = LearningApproach.fromKey(json.getString("primaryApproach")).key,
                secondaryApproaches = json.optJSONArray("secondaryApproaches").toStringList()
                    .map { LearningApproach.fromKey(it).key },
                approachScores = scoresMap,
                strengths = json.optJSONArray("strengths").toStringList(),
                strategies = json.optJSONArray("strategies").toStringList(),
                explanation = json.getString("explanation"),
                confidencePercent = json.optLong("confidencePercent", 82L).coerceIn(60L, 96L)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing learning profile", e)
            throw e
        }
    }

    suspend fun organizeTopicsIntoPaths(
        rawTopicsInput: String,
        profile: StudentProfile
    ): List<OrganizedTopicDraft> {
        val prompt = """
            El estudiante ${profile.nickname} (grado ${profile.gradeLabel} en Colombia, enfoque predominante: ${LearningApproach.fromKey(profile.primaryApproach).title}) quiere aprender los siguientes temas hoy:
            "$rawTopicsInput"
            
            Organiza automáticamente estos temas (pueden venir separados por comas, saltos de línea o en una frase) en una ruta de aprendizaje clara y apropiada para bachillerato colombiano (10.° y 11.°).
            Reglas:
            - Si algún texto no es académico o apropiado para menores, ignóralo o redirígelo a un tema escolar relacionado.
            - Máximo 5 temas por solicitud.
            - Cada tema debe tener exactamente 4 micro-lecciones progresivas de 3 a 7 minutos (títulos cortos y atractivos).
            - Verifica la precisión académica del currículo colombiano (ej. Constitución de 1991, ortografía RAE, álgebra/cálculo, historia universal y de Colombia).
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                topicOrganizerModel.generateContent(prompt)
            }
            val json = JSONObject(response.text ?: error("Respuesta vacía de Gemini"))
            val arr = json.getJSONArray("topics")
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                OrganizedTopicDraft(
                    title = obj.getString("title"),
                    subject = obj.optString("subject", "General"),
                    summary = obj.optString("summary", ""),
                    recommendedApproach = LearningApproach.fromKey(obj.optString("recommendedApproach")).key,
                    lessonTitles = obj.optJSONArray("lessonTitles").toStringList()
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error organizing topics", e)
            throw e
        }
    }

    suspend fun generateAdaptiveLesson(
        profile: StudentProfile,
        pet: VirtualPet?,
        topic: LearningTopic,
        lessonIndex: Int,
        evaluationType: EvaluationType,
        recentWeakConcepts: List<String>
    ): GeneratedLesson {
        val approach = LearningApproach.fromKey(profile.primaryApproach)
        val lessonTitle = topic.lessonTitles.getOrNull(lessonIndex) ?: "Lección ${lessonIndex + 1}: ${topic.title}"
        val petName = pet?.name ?: "tu mascota"
        val weakText = if (recentWeakConcepts.isEmpty()) "Ninguna registrada aún" else recentWeakConcepts.joinToString(", ")

        val modeInstruction = when (evaluationType) {
            EvaluationType.QUIZ_LECCION ->
                "Micro-lección interactiva de 3 a 7 minutos que combina una explicación súper breve + 5 actividades variadas (incluye al menos 1 case_scenario o multiple_choice, 1 fill_blank, 1 true_false, 1 order_steps o match_pairs, y 1 open_ended evaluada por IA)."
            EvaluationType.EXAMEN_TEMA ->
                "Examen riguroso del tema (5 preguntas exigentes con situaciones nuevas, casos prácticos y 1 pregunta abierta para verificar comprensión real en escala colombiana 0.0-5.0)."
            EvaluationType.REPASO_ESPACIADO ->
                "Sesión de recuperación activa y repetición espaciada: PROHIBIDO repetir preguntas típicas de memoria. Reformula el concepto con situaciones completamente nuevas y casos aplicados."
            EvaluationType.EXAMEN_SORPRESA ->
                "Desafío sorpresa breve (4 preguntas rápidas y aplicadas) anunciado por la mascota $petName para comprobar retención real sin presión."
            else ->
                "Evaluación integradora con 5 actividades variadas y aplicadas."
        }

        val prompt = """
            Crea una experiencia educativa real y precisa en español de Colombia para ${profile.nickname} (${profile.age} años, ${profile.gradeLabel}).
            Tema: "${topic.title}" (Área: ${topic.subject}).
            Subtema/Lección: "$lessonTitle".
            Nivel de dificultad actual: ${topic.difficultyLevel}/5.
            Enfoque predominante actual del estudiante: ${approach.title} (${approach.description}).
            Enfoques complementarios: ${profile.secondaryApproaches.joinToString(", ")}.
            Dificultades previas a reforzar: $weakText.
            Mascota acompañante: $petName.
            
            Tipo de sesión: $modeInstruction
            
            Reglas de diseño estrictas:
            - Evita bloques largos de texto: microIntroBody <= 65 palabras.
            - Contexto colombiano real y riguroso (ej: si es acción de tutela, usa el Art. 86 de la Constitución de 1991 y un caso real de derecho a la salud o educación; si son palabras esdrújulas, ejercicios reales de sílaba tónica, tilde y aplicación).
            - Adapta el estilo de las actividades al enfoque ${approach.title}.
            - Para cada actividad:
              * multiple_choice / case_scenario: 4 opciones claras en options; correctAnswer debe coincidir EXACTAMENTE con una opción.
              * true_false: options = ["Verdadero", "Falso"]; correctAnswer = "Verdadero" o "Falso".
              * fill_blank: contextCard contiene la oración con "____"; options vacío o 3 palabras sugeridas; correctAnswer es la palabra/expresión exacta.
              * order_steps: options contiene 3 o 4 pasos en orden DESORDENADO; correctAnswer contiene esos mismos pasos en el ORDEN CORRECTO unidos por "|".
              * match_pairs: matchPairs contiene 3 pares {left, right}; options vacío; correctAnswer = "match".
              * open_ended: pregunta de aplicación real; options vacío; correctAnswer resume los criterios clave esperados.
            - Incluye SIEMPRE hint, explanation y alternativeExample útiles.
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                lessonModel.generateContent(prompt)
            }
            val json = JSONObject(response.text ?: error("Respuesta vacía de Gemini"))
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

            GeneratedLesson(
                topicId = topic.id,
                topicTitle = topic.title,
                lessonIndex = lessonIndex,
                lessonTitle = json.optString("lessonTitle", lessonTitle),
                evaluationType = evaluationType,
                approachUsed = approach.key,
                estimatedMinutes = json.optInt("estimatedMinutes", 5).coerceIn(3, 7),
                microIntroTitle = json.optString("microIntroTitle", lessonTitle),
                microIntroBody = json.optString("microIntroBody", topic.summary),
                colombianExample = json.optString("colombianExample", ""),
                petEncouragement = json.optString("petEncouragement", "¡Vamos juntos con esta lección!"),
                activities = activities
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error generating adaptive lesson", e)
            throw e
        }
    }

    suspend fun evaluateOpenAnswer(
        topicTitle: String,
        questionPrompt: String,
        expectedCriteria: String,
        studentAnswer: String,
        profile: StudentProfile
    ): OpenAnswerGrade {
        val prompt = """
            Evalúa de manera justa y pedagógica la respuesta abierta de ${profile.nickname} (${profile.gradeLabel}, Colombia).
            Tema: "$topicTitle"
            Pregunta: "$questionPrompt"
            Criterios esperados: "$expectedCriteria"
            Respuesta del estudiante: "$studentAnswer"
            
            Califica en escala colombiana de 0.0 a 5.0 (umbral de aprobación: ${profile.passingGrade}) basándote únicamente en la comprensión real demostrada.
            Da retroalimentación clara, explica cualquier error sin regañar y ofrece un ejemplo cotidiano alternativo si le faltó precisión.
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                openAnswerModel.generateContent(prompt)
            }
            val json = JSONObject(response.text ?: error("Respuesta vacía de Gemini"))
            val score = json.optDouble("scoreOutOfFive", 3.0).coerceIn(0.0, 5.0)
            OpenAnswerGrade(
                understood = json.optBoolean("understood", score >= profile.passingGrade),
                scoreOutOfFive = score,
                feedback = json.optString("feedback", "Buen trabajo reflexionando sobre el concepto."),
                improvementTip = json.optString("improvementTip", ""),
                alternativeExample = json.optString("alternativeExample", "")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error evaluating open answer", e)
            throw e
        }
    }

    suspend fun generateAdaptiveMinigame(
        profile: StudentProfile,
        pet: VirtualPet?,
        topic: LearningTopic
    ): AdaptiveMinigame {
        val approach = LearningApproach.fromKey(profile.primaryApproach)
        val petName = pet?.name ?: "Tu mascota"
        val prompt = """
            Diseña un minijuego educativo corto y súper entretenido (4 rondas) para ${profile.nickname} (${profile.gradeLabel}, Colombia).
            Tema académico integrado: "${topic.title}" (${topic.subject}).
            Enfoque de aprendizaje del estudiante: ${approach.title} -> Modalidad sugerida: ${approach.minigameStyle}.
            Mascota protagonista que acompaña al estudiante: $petName (etapa ${pet?.petStage?.label ?: "Bebé"}).
            
            Instrucciones:
            - Integra el tema académico directamente en la aventura/acertijo/patrón/decisión del minijuego.
            - Ejemplo: si estudia derechos fundamentales, crea una aventura donde $petName ayude a un ciudadano a proteger un derecho; si estudia matemáticas, integra desafíos numéricos en la misión.
            - Cada ronda debe tener 3 o 4 opciones y correctOption DEBE coincidir textualmente con una de las opciones.
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                minigameModel.generateContent(prompt)
            }
            val json = JSONObject(response.text ?: error("Respuesta vacía de Gemini"))
            val roundsArr = json.getJSONArray("rounds")
            val rounds = (0 until roundsArr.length()).map { i ->
                val r = roundsArr.getJSONObject(i)
                val opts = r.optJSONArray("options").toStringList()
                val correct = r.optString("correctOption", opts.firstOrNull().orEmpty())
                MinigameRound(
                    prompt = r.getString("prompt"),
                    petActionCue = r.optString("petActionCue", "$petName te observa con entusiasmo."),
                    options = opts,
                    correctOption = if (correct in opts) correct else opts.firstOrNull().orEmpty(),
                    feedbackWin = r.optString("feedbackWin", "¡Excelente jugada!"),
                    feedbackTryAgain = r.optString("feedbackTryAgain", "¡Casi! Revisa la pista y sigue adelante.")
                )
            }
            AdaptiveMinigame(
                title = json.optString("title", "Misión con $petName"),
                topicId = topic.id,
                topicTitle = topic.title,
                approachUsed = approach.key,
                gameModeLabel = json.optString("gameModeLabel", approach.minigameStyle),
                storyIntro = json.optString("storyIntro", "¡$petName necesita tu ayuda para superar este reto!"),
                rounds = rounds
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error generating adaptive minigame", e)
            throw e
        }
    }

    suspend fun evaluateAdaptiveProfileEvolution(
        profile: StudentProfile,
        recentEvaluations: List<EvaluationRecord>
    ): ProfileEvolutionResult? {
        if (recentEvaluations.size < 2) return null
        val evalSummary = recentEvaluations.take(10).joinToString("\n") {
            "- Tema='${it.topicTitle}', Tipo=${it.evaluationType}, Enfoque=${it.approachUsed}, Nota=${it.grade}/5.0, Aprobado=${it.passed}"
        }
        val prompt = """
            Evalúa si el perfil de aprendizaje de ${profile.nickname} debe evolucionar con base en su historial REAL de rendimiento.
            Enfoque predominante actual: ${profile.primaryApproach}
            Puntajes actuales: ${profile.approachScores}
            Historial de evaluaciones recientes:
            $evalSummary
            
            Reglas:
            - No asumas que responder rápido significa aprender mejor; evalúa comprensión real (notas y retención en repasos/exámenes).
            - Un estudiante puede tener múltiples enfoques fuertes al mismo tiempo.
            - Si detectas evidencia real de que destaca en otro enfoque o consolida una nueva fortaleza, pon evolved=true y redacta un noticeMessage motivador (ej: "¡Tu perfil está evolucionando! Hemos descubierto que también aprendes muy bien resolviendo problemas.").
            - Si aún no hay cambio significativo, pon evolved=false y actualiza suavemente los puntajes reflejando el historial.
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                evolutionModel.generateContent(prompt)
            }
            val json = JSONObject(response.text ?: error("Respuesta vacía de Gemini"))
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
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error evaluating adaptive evolution", e)
            null
        }
    }

    suspend fun generatePetDialogue(
        profile: StudentProfile,
        pet: VirtualPet,
        topics: List<LearningTopic>,
        contextHint: String
    ): String {
        val topicsList = topics.take(4).joinToString(", ") { "${it.title} (${it.statusEnum.label})" }
            .ifBlank { "aún explorando primeros temas" }
        val memoriesText = pet.memories.takeLast(3).joinToString(" | ").ifBlank { "recién nacida" }
        val prompt = """
            Eres ${pet.name}, la mascota virtual (etapa: ${pet.petStage.label}) de ${profile.nickname}, estudiante de ${profile.gradeLabel} en Colombia.
            Saldo actual: ${profile.eduCoins} EduCoins. Nivel: ${profile.level}. Racha: ${profile.streakDays} días.
            Temas estudiados: $topicsList.
            Recuerdos recientes: $memoriesText.
            Situación actual: $contextHint.
            
            Responde con UNA sola frase corta (máximo 25 palabras), tierna, alegre y motivadora en español de Colombia.
            Regla clave: NUNCA hagas sentir culpable al estudiante por ausentarse ni por equivocarse.
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                tutorModel.generateContent(prompt)
            }
            response.text?.trim()?.take(240)?.ifBlank { "¡Hoy es un gran día para aprender juntos!" }
                ?: "¡Hoy es un gran día para aprender juntos!"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error generating pet dialogue", e)
            throw e
        }
    }

    fun streamTutorResponse(
        profile: StudentProfile,
        topics: List<LearningTopic>,
        evaluations: List<EvaluationRecord>,
        history: List<TutorMessage>,
        userQuestion: String,
        topicContext: String
    ): Flow<String> = flow {
        val approach = LearningApproach.fromKey(profile.primaryApproach)
        val topicsSummary = topics.take(6).joinToString("; ") {
            "${it.title} (${it.statusEnum.label}, nota prom: ${it.averageGrade})"
        }.ifBlank { "Aún no ha creado temas" }
        val weakConcepts = evaluations.take(5).flatMap { it.weakConcepts }.distinct().take(6)
            .joinToString(", ").ifBlank { "Ninguna registrada" }

        val systemInstruction = """
            Eres el Tutor IA personal de ${profile.nickname} (${profile.age} años, ${profile.gradeLabel} en Colombia) dentro de la app Menti.
            Perfil de aprendizaje actual: ${approach.title} (${approach.description}).
            Enfoques complementarios: ${profile.secondaryApproaches.joinToString(", ")}.
            Temas en su ruta: $topicsSummary.
            Conceptos por reforzar: $weakConcepts.
            Tema seleccionado ahora: ${topicContext.ifBlank { "Consulta general" }}.
            
            Reglas pedagógicas obligatorias:
            1. Usa el método socrático: orienta al estudiante paso a paso para que piense y resuelva por sí mismo en lugar de entregar solo la respuesta hecha.
            2. Adapta tus explicaciones a su perfil (${approach.shortTitle}) y usa ejemplos cercanos a Colombia y al currículo de 10.° y 11.° (incluyendo rigor académico e ICFES cuando aplique).
            3. Sé claro, breve, estructurado y empático. Si no entiende, reformula con una analogía diferente.
            4. Jamás pidas datos personales ni juzgues errores.
        """.trimIndent()

        val recentHistory = history.takeLast(8).map { msg ->
            content(role = if (msg.sender == "model") "model" else "user") {
                text(msg.text)
            }
        }

        val chat = tutorModel.startChat(
            history = listOf(
                content("user") { text(systemInstruction) },
                content("model") { text("¡Entendido! Acompañaré a ${profile.nickname} con claridad, ejemplos de Colombia y preguntas guía adaptadas a su estilo.") }
            ) + recentHistory
        )

        withTimeout(AI_TIMEOUT_MS) {
            chat.sendMessageStream(userQuestion).collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    emit(text)
                }
            }
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx ->
            optString(idx)?.takeIf { it.isNotBlank() }
        }
    }
}
