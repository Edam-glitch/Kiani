package com.example.domain.pedagogy

import com.example.data.model.EvaluationRecord
import com.example.data.model.EvaluationType
import com.example.data.model.LearningApproach
import com.example.data.model.LearningTopic
import com.example.data.model.StudentProfile
import kotlin.math.roundToLong

/**
 * 15 evidence-based pedagogical theories and instructional strategies powering Kiani.
 * These are NEVER rigid personality labels — they are active teaching hypotheses
 * continuously ranked per subject based on real comprehension, retention, and application.
 */
enum class PedagogicalStrategy(
    val key: String,
    val displayName: String,
    val theoreticalBasis: String,
    val mappedApproach: LearningApproach,
    val preferredContentFormats: List<String>,
    val instructionDirective: String
) {
    CONSTRUCTIVISMO(
        key = "constructivismo",
        displayName = "Constructivismo",
        theoreticalBasis = "Construcción activa de significado a partir de esquemas previos.",
        mappedApproach = LearningApproach.ACTIVO,
        preferredContentFormats = listOf("ejercicios prácticos", "casos de estudio", "construcción guiada"),
        instructionDirective = "Guía al estudiante para que construya la regla o concepto a partir de una situación concreta antes de formalizarlo."
    ),
    CONDUCTISMO(
        key = "conductismo",
        displayName = "Conductismo (Refuerzo positivo)",
        theoreticalBasis = "Práctica estructurada en pasos breves con retroalimentación inmediata y refuerzo positivo.",
        mappedApproach = LearningApproach.ACTIVO,
        preferredContentFormats = listOf("ejercicios prácticos", "juegos", "micro-retos con feedback inmediato"),
        instructionDirective = "Divide la práctica en pasos cortos con verificación inmediata, refuerzo claro al acierto y corrección constructiva al error."
    ),
    COGNITIVISMO(
        key = "cognitivismo",
        displayName = "Cognitivismo",
        theoreticalBasis = "Organización mental, mapas conceptuales, patrones y codificación estructurada.",
        mappedApproach = LearningApproach.OBSERVACIONAL,
        preferredContentFormats = listOf("lecturas estructuradas", "analogías", "comparación de patrones"),
        instructionDirective = "Organiza el contenido en esquemas claros, jerarquías y relaciones causa-efecto fáciles de procesar."
    ),
    AUSUBEL_SIGNIFICATIVO(
        key = "ausubel_significativo",
        displayName = "Aprendizaje significativo (Ausubel)",
        theoreticalBasis = "Anclaje de conceptos nuevos con conocimientos previos y experiencias reales.",
        mappedApproach = LearningApproach.SIGNIFICATIVO,
        preferredContentFormats = listOf("ejemplos cotidianos", "analogías", "historias"),
        instructionDirective = "Conecta explícitamente el tema con algo que un estudiante colombiano de 10.° u 11.° ya vive o conoce antes de introducir términos técnicos."
    ),
    VYGOTSKY_SOCIOCULTURAL(
        key = "vygotsky_sociocultural",
        displayName = "Teoría sociocultural (Vygotsky / ZDP)",
        theoreticalBasis = "Andamiaje progresivo dentro de la Zona de Desarrollo Próximo y diálogo guiado.",
        mappedApproach = LearningApproach.OBSERVACIONAL,
        preferredContentFormats = listOf("debates", "ejemplos guiados paso a paso", "preguntas socráticas"),
        instructionDirective = "Usa andamiaje graduado: ofrece una pista estructural inicial y retira el apoyo progresivamente en las siguientes actividades."
    ),
    KOLB_EXPERIENCIAL(
        key = "kolb_experiencial",
        displayName = "Aprendizaje experiencial (Kolb)",
        theoreticalBasis = "Ciclo experiencia concreta -> observación reflexiva -> conceptualización -> aplicación activa.",
        mappedApproach = LearningApproach.EXPERIENCIAL,
        preferredContentFormats = listOf("simulaciones", "casos de estudio", "ejemplos cotidianos"),
        instructionDirective = "Inicia con una experiencia o simulación realista, invita a observar qué pasó y luego aplica el principio a un caso nuevo."
    ),
    METODO_SOCRATICO(
        key = "metodo_socratico",
        displayName = "Método socrático",
        theoreticalBasis = "Indagación crítica mediante preguntas encadenadas que revelan supuestos y fortalecen argumentos.",
        mappedApproach = LearningApproach.REFLEXIVO,
        preferredContentFormats = listOf("preguntas socráticas", "debates", "casos de estudio"),
        instructionDirective = "Formula preguntas que lleven al estudiante a justificar, contrastar posturas y descubrir contradicciones o principios por sí mismo."
    ),
    APRENDIZAJE_PROBLEMAS(
        key = "aprendizaje_problemas",
        displayName = "Aprendizaje basado en problemas (ABP)",
        theoreticalBasis = "Resolución de un problema auténtico y abierto como motor para adquirir conocimiento.",
        mappedApproach = LearningApproach.PROBLEMAS,
        preferredContentFormats = listOf("casos de estudio", "simulaciones", "ejercicios prácticos"),
        instructionDirective = "Plantea un problema auténtico sin solución trivial donde el estudiante deba diagnosticar datos y elegir o construir una solución."
    ),
    APRENDIZAJE_PROYECTOS(
        key = "aprendizaje_proyectos",
        displayName = "Aprendizaje por proyectos",
        theoreticalBasis = "Integración de habilidades mediante micro-entregables progresivos con propósito real.",
        mappedApproach = LearningApproach.DESCUBRIMIENTO,
        preferredContentFormats = listOf("historias", "casos de estudio", "ejercicios prácticos"),
        instructionDirective = "Enmarca las actividades como etapas de un mini-proyecto real (ej. redactar una tutela, diseñar un experimento o crear un diálogo en japonés)."
    ),
    GAMIFICACION(
        key = "gamificacion",
        displayName = "Gamificación",
        theoreticalBasis = "Desafíos progresivos, narrativa lúdica y misiones que sostienen la motivación intrínseca.",
        mappedApproach = LearningApproach.MULTISENSORIAL,
        preferredContentFormats = listOf("juegos", "simulaciones", "historias"),
        instructionDirective = "Transforma el concepto en una misión interactiva con retos claros y progresión sin sacrificar el rigor académico."
    ),
    REPETICION_ESPACIADA(
        key = "repeticion_espaciada",
        displayName = "Repetición espaciada",
        theoreticalBasis = "Revisión distribuida en intervalos crecientes para consolidar memoria a largo plazo.",
        mappedApproach = LearningApproach.SIGNIFICATIVO,
        preferredContentFormats = listOf("ejercicios prácticos", "casos de estudio", "analogías"),
        instructionDirective = "Retoma conceptos previos en contextos distintos para reactivar huellas de memoria antes de la curva del olvido."
    ),
    RECUPERACION_ACTIVA(
        key = "recuperacion_activa",
        displayName = "Recuperación activa",
        theoreticalBasis = "Evocar conocimiento desde la memoria sin releer pasivamente fortalece la retención.",
        mappedApproach = LearningApproach.DESCUBRIMIENTO,
        preferredContentFormats = listOf("preguntas socráticas", "ejercicios prácticos", "debates"),
        instructionDirective = "Prioriza preguntas donde el estudiante deba evocar, completar o explicar con sus palabras antes de ver la pista."
    ),
    METACOGNICION(
        key = "metacognicion",
        displayName = "Metacognición",
        theoreticalBasis = "Conciencia sobre cómo se razona, detección de errores propios y selección de estrategias.",
        mappedApproach = LearningApproach.REFLEXIVO,
        preferredContentFormats = listOf("preguntas socráticas", "lecturas", "debates"),
        instructionDirective = "Incluye una breve reflexión sobre por qué funcionó una estrategia o cómo detectar un error frecuente en el tema."
    ),
    APRENDIZAJE_DOMINIO(
        key = "aprendizaje_dominio",
        displayName = "Aprendizaje por dominio (Mastery)",
        theoreticalBasis = "Avanzar consolidando fundamentos clave antes de subir complejidad, sin castigar el ritmo.",
        mappedApproach = LearningApproach.PROBLEMAS,
        preferredContentFormats = listOf("ejercicios prácticos", "lecturas", "ejemplos cotidianos"),
        instructionDirective = "Asegura dominio real de cada subconcepto con práctica focalizada sobre los puntos débiles antes de escalar dificultad."
    ),
    CARGA_COGNITIVA(
        key = "carga_cognitiva",
        displayName = "Teoría de la carga cognitiva",
        theoreticalBasis = "Dosificación en micro-bloques claros reduciendo ruido irrelevante para proteger la memoria de trabajo.",
        mappedApproach = LearningApproach.MULTISENSORIAL,
        preferredContentFormats = listOf("lecturas", "analogías", "ejemplos cotidianos"),
        instructionDirective = "Presenta una sola idea clave por micro-bloque (<= 65 palabras), con ejemplos trabajados claros y sin sobrecarga textual."
    );

    companion object {
        fun fromKey(raw: String?): PedagogicalStrategy {
            val cleaned = raw?.trim().orEmpty()
            entries.firstOrNull { it.key.equals(cleaned, ignoreCase = true) }?.let { return it }
            // Fallback mapping from legacy 8 LearningApproach keys
            return when (LearningApproach.fromKey(cleaned)) {
                LearningApproach.EXPERIENCIAL -> KOLB_EXPERIENCIAL
                LearningApproach.SIGNIFICATIVO -> AUSUBEL_SIGNIFICATIVO
                LearningApproach.DESCUBRIMIENTO -> APRENDIZAJE_PROYECTOS
                LearningApproach.PROBLEMAS -> APRENDIZAJE_PROBLEMAS
                LearningApproach.OBSERVACIONAL -> COGNITIVISMO
                LearningApproach.REFLEXIVO -> METODO_SOCRATICO
                LearningApproach.ACTIVO -> CONSTRUCTIVISMO
                LearningApproach.MULTISENSORIAL -> CARGA_COGNITIVA
            }
        }
    }
}

/**
 * Evidence snapshot for a single strategy, grounded in real student outcomes.
 * Slowness (response time) is intentionally excluded from penalty calculations.
 */
data class StrategyEvidence(
    val strategy: PedagogicalStrategy,
    val evidenceScore: Double,        // 0.0..100.0
    val comprehensionAvg: Double,     // 0.0..5.0
    val retentionAvg: Double,         // 0.0..5.0 (from spaced reviews / surprise exams)
    val applicationAvg: Double,       // 0.0..5.0 (from exams / open-ended / minigames)
    val sampleCount: Int
)

/**
 * Complete instructional plan generated by the Permanent Adaptive Pedagogy Engine
 * before Gemini constructs any lesson, review, or adaptive mini-test.
 */
data class AdaptiveInstructionalPlan(
    val subject: String,
    val primaryStrategy: PedagogicalStrategy,
    val supportingStrategies: List<PedagogicalStrategy>,
    val contentFormats: List<String>,
    val zpdScaffoldingLevel: Int,        // 1 (minimal) to 3 (high Vygotsky scaffolding)
    val maxIntroWords: Int,              // Cognitive Load Theory cap
    val targetDifficulty: Int,           // 1..5
    val isStrategyPivotExperiment: Boolean,
    val rationale: String,
    val responseLatencyIgnoredForPenalty: Boolean = true
)

/**
 * Permanent Adaptive Pedagogy Engine.
 * Evaluates real comprehension, long-term retention, and practical application across
 * all 15 pedagogical theories without ever locking a student into a fixed learning style.
 */
class AdaptivePedagogyEngine {

    /**
     * Computes evidence-based effectiveness across all 15 strategies for either a specific
     * subject or globally, weighting comprehension (45%), retention (30%), and application (25%).
     */
    fun computeStrategyEvidence(
        profile: StudentProfile,
        evaluations: List<EvaluationRecord>,
        topicsById: Map<String, LearningTopic>,
        subjectFilter: String? = null
    ): List<StrategyEvidence> {
        val relevantEvals = if (subjectFilter.isNullOrBlank()) {
            evaluations
        } else {
            val normalizedSubject = SubjectCurriculumCatalog.normalizeSubject(subjectFilter)
            evaluations.filter { eval ->
                val evalSubject = eval.subject.ifBlank { topicsById[eval.topicId]?.subject.orEmpty() }
                SubjectCurriculumCatalog.normalizeSubject(evalSubject) == normalizedSubject
            }
        }

        return PedagogicalStrategy.entries.map { strategy ->
            val matching = relevantEvals.filter { eval ->
                val resolved = PedagogicalStrategy.fromKey(
                    eval.strategyUsed.ifBlank { eval.approachUsed }
                )
                resolved == strategy
            }

            // Prior from persisted evidence scores or mapped approach scores (soft prior, never rigid)
            val persistedPrior = profile.strategyEvidenceScores[strategy.key]?.toDouble()
                ?: profile.approachScores[strategy.mappedApproach.key]?.toDouble()
                ?: 52.0

            if (matching.isEmpty()) {
                StrategyEvidence(
                    strategy = strategy,
                    evidenceScore = persistedPrior.coerceIn(20.0, 95.0),
                    comprehensionAvg = 0.0,
                    retentionAvg = 0.0,
                    applicationAvg = 0.0,
                    sampleCount = 0
                )
            } else {
                val comprehensionEvals = matching
                val retentionEvals = matching.filter {
                    val type = EvaluationType.fromKey(it.evaluationType)
                    type == EvaluationType.REPASO_ESPACIADO || type == EvaluationType.EXAMEN_SORPRESA
                }
                val applicationEvals = matching.filter {
                    val type = EvaluationType.fromKey(it.evaluationType)
                    type == EvaluationType.EXAMEN_TEMA ||
                        type == EvaluationType.ACUMULATIVO ||
                        type == EvaluationType.MINIJUEGO ||
                        type == EvaluationType.QUIZ_LECCION
                }

                val compAvg = comprehensionEvals.map { it.grade }.average()
                val retAvg = if (retentionEvals.isNotEmpty()) retentionEvals.map { it.grade }.average() else compAvg
                val appAvg = if (applicationEvals.isNotEmpty()) applicationEvals.map { it.grade }.average() else compAvg

                // Subtle hint-need adjustment (guides scaffolding, never harsh punishment)
                val avgHints = matching.map { it.hintsUsed.toDouble() }.average()
                val independenceFactor = (1.0 - (avgHints * 0.04).coerceAtMost(0.16))

                // Weighted real evidence out of 100
                val rawEvidence = ((compAvg * 0.45 + retAvg * 0.30 + appAvg * 0.25) / 5.0) * 100.0 * independenceFactor

                // Bayesian-style smoothing: more real samples -> less reliance on initial prior
                val sampleWeight = (matching.size.toDouble() / (matching.size.toDouble() + 2.0))
                val blendedScore = (persistedPrior * (1.0 - sampleWeight) + rawEvidence * sampleWeight)
                    .coerceIn(15.0, 99.0)

                StrategyEvidence(
                    strategy = strategy,
                    evidenceScore = blendedScore,
                    comprehensionAvg = compAvg,
                    retentionAvg = retAvg,
                    applicationAvg = appAvg,
                    sampleCount = matching.size
                )
            }
        }.sortedByDescending { it.evidenceScore }
    }

    /**
     * Selects the optimal instructional plan for a topic & evaluation type, combining:
     * - Subject-specific evidence (profile can differ between Derecho, Matemáticas, Japonés, etc.)
     * - Stagnation pivot exploration (tests untried strategies if student is stuck)
     * - Vygotsky ZPD scaffolding (scales support with recurring errors/hints)
     * - Cognitive Load Theory chunking (reduces intro length under high difficulty or fatigue)
     */
    fun buildInstructionalPlan(
        profile: StudentProfile,
        topic: LearningTopic,
        evaluationType: EvaluationType,
        evaluations: List<EvaluationRecord>,
        topicsById: Map<String, LearningTopic>,
        stagnationReport: StagnationReport? = null
    ): AdaptiveInstructionalPlan {
        val normalizedSubject = SubjectCurriculumCatalog.normalizeSubject(topic.subject)
        val subjectEvidence = computeStrategyEvidence(profile, evaluations, topicsById, normalizedSubject)
        val globalEvidence = computeStrategyEvidence(profile, evaluations, topicsById, null)

        val subjectEvals = evaluations.filter { eval ->
            val evalSubject = eval.subject.ifBlank { topicsById[eval.topicId]?.subject.orEmpty() }
            SubjectCurriculumCatalog.normalizeSubject(evalSubject) == normalizedSubject
        }

        // Determine primary strategy:
        // 1. If stagnation detected, actively pivot to an untried/recommended alternative methodology
        // 2. If evaluationType is spaced review / surprise exam, lead with REPETICION_ESPACIADA / RECUPERACION_ACTIVA
        // 3. Otherwise choose highest evidence strategy for this subject (falling back to global + subject fit)
        val isPivot = stagnationReport?.isStagnant == true && stagnationReport.recommendedPivotStrategies.isNotEmpty()
        val primary = when {
            isPivot -> stagnationReport!!.recommendedPivotStrategies.first()
            evaluationType == EvaluationType.REPASO_ESPACIADO -> PedagogicalStrategy.REPETICION_ESPACIADA
            evaluationType == EvaluationType.EXAMEN_SORPRESA -> PedagogicalStrategy.RECUPERACION_ACTIVA
            evaluationType == EvaluationType.MINIJUEGO -> PedagogicalStrategy.GAMIFICACION
            subjectEvals.isNotEmpty() -> subjectEvidence.first().strategy
            else -> {
                val persistedForSubject = profile.subjectStrategyMap[normalizedSubject]
                if (!persistedForSubject.isNullOrBlank()) {
                    PedagogicalStrategy.fromKey(persistedForSubject)
                } else {
                    // Blend global top strategy with subject affinity
                    val subjectPreferred = SubjectCurriculumCatalog.profileFor(topic.subject).defaultStrategies
                    globalEvidence.firstOrNull { it.strategy in subjectPreferred }?.strategy
                        ?: globalEvidence.first().strategy
                }
            }
        }

        // Always pair primary strategy with 2 complementary pillars (e.g. Cognitive Load, Metacognition, ZPD, Mastery)
        val supporting = buildList {
            if (primary != PedagogicalStrategy.CARGA_COGNITIVA) add(PedagogicalStrategy.CARGA_COGNITIVA)
            if (stagnationReport?.isStagnant == true || topic.averageGrade in 0.1..profile.passingGrade) {
                if (primary != PedagogicalStrategy.VYGOTSKY_SOCIOCULTURAL) add(PedagogicalStrategy.VYGOTSKY_SOCIOCULTURAL)
                if (primary != PedagogicalStrategy.APRENDIZAJE_DOMINIO) add(PedagogicalStrategy.APRENDIZAJE_DOMINIO)
            } else {
                if (primary != PedagogicalStrategy.METACOGNICION) add(PedagogicalStrategy.METACOGNICION)
                if (primary != PedagogicalStrategy.RECUPERACION_ACTIVA) add(PedagogicalStrategy.RECUPERACION_ACTIVA)
            }
        }.distinct().take(3)

        // Vygotsky ZPD scaffolding: more guidance when weak concepts or hints are high
        val recentTopicEvals = evaluations.filter { it.topicId == topic.id }.take(3)
        val recentAvgHints = if (recentTopicEvals.isEmpty()) 0.0 else recentTopicEvals.map { it.hintsUsed }.average()
        val zpdLevel = when {
            isPivot || recentAvgHints >= 2.0 || (recentTopicEvals.isNotEmpty() && recentTopicEvals.first().grade < profile.passingGrade) -> 3
            recentAvgHints >= 1.0 || topic.attemptsCount == 0L -> 2
            else -> 1
        }

        // Cognitive Load Theory: cap intro density when scaffolding is high
        val maxWords = when (zpdLevel) {
            3 -> 50
            2 -> 60
            else -> 70
        }

        val targetDifficulty = when {
            isPivot -> (topic.difficultyLevel.toInt() - 1).coerceIn(1, 5)
            else -> topic.difficultyLevel.toInt().coerceIn(1, 5)
        }

        val formats = (primary.preferredContentFormats +
            SubjectCurriculumCatalog.profileFor(topic.subject).recommendedFormats)
            .distinct()
            .take(4)

        val rationale = if (isPivot) {
            "Cambio de estrategia por estancamiento detectado en $normalizedSubject: probando ${primary.displayName} con andamiaje ZDP nivel $zpdLevel."
        } else {
            "Estrategia óptima por evidencia real en $normalizedSubject: ${primary.displayName} apoyada en ${supporting.joinToString { it.displayName }}."
        }

        return AdaptiveInstructionalPlan(
            subject = normalizedSubject,
            primaryStrategy = primary,
            supportingStrategies = supporting,
            contentFormats = formats,
            zpdScaffoldingLevel = zpdLevel,
            maxIntroWords = maxWords,
            targetDifficulty = targetDifficulty,
            isStrategyPivotExperiment = isPivot,
            rationale = rationale,
            responseLatencyIgnoredForPenalty = true
        )
    }

    /**
     * Produces persisted strategy scores (0..100) and updated per-subject best strategy map
     * after any evaluation so the student profile evolves continuously per subject.
     */
    fun computeUpdatedStrategyMaps(
        profile: StudentProfile,
        evaluations: List<EvaluationRecord>,
        topicsById: Map<String, LearningTopic>,
        justEvaluatedSubject: String,
        justUsedStrategy: PedagogicalStrategy,
        justGrade: Double
    ): Pair<Map<String, Long>, Map<String, String>> {
        val globalEvidence = computeStrategyEvidence(profile, evaluations, topicsById, null)
        val updatedScores = globalEvidence.associate { it.strategy.key to it.evidenceScore.roundToLong().coerceIn(15L, 99L) }
            .toMutableMap()

        // Ensure the strategy just evaluated reflects the newest evidence smoothly
        val prev = updatedScores[justUsedStrategy.key] ?: 55L
        val latestSignal = ((justGrade / 5.0) * 100.0).roundToLong().coerceIn(20L, 99L)
        updatedScores[justUsedStrategy.key] = ((prev * 2L + latestSignal) / 3L).coerceIn(15L, 99L)

        val updatedSubjectMap = profile.subjectStrategyMap.toMutableMap()
        val normalizedSubject = SubjectCurriculumCatalog.normalizeSubject(justEvaluatedSubject)
        val subjectEvidence = computeStrategyEvidence(profile, evaluations, topicsById, normalizedSubject)
        val bestForSubject = subjectEvidence.firstOrNull { it.sampleCount > 0 }?.strategy ?: justUsedStrategy
        updatedSubjectMap[normalizedSubject] = bestForSubject.key

        return updatedScores.entries.take(15).associate { it.key to it.value } to
            updatedSubjectMap.entries.take(20).associate { it.key to it.value }
    }
}
