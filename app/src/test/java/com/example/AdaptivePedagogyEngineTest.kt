package com.example

import com.example.data.model.EvaluationRecord
import com.example.data.model.EvaluationType
import com.example.data.model.LearningTopic
import com.example.data.model.StudentProfile
import com.example.domain.pedagogy.AdaptivePedagogyEngine
import com.example.domain.pedagogy.ContinuousReevaluationEngine
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.SubjectCurriculumCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptivePedagogyEngineTest {

    private val pedagogyEngine = AdaptivePedagogyEngine()
    private val reevaluationEngine = ContinuousReevaluationEngine()

    @Test
    fun `pedagogy engine includes all 15 required pedagogical theories`() {
        assertEquals(15, PedagogicalStrategy.entries.size)
        val keys = PedagogicalStrategy.entries.map { it.key }.toSet()
        val expected = setOf(
            "constructivismo",
            "conductismo",
            "cognitivismo",
            "ausubel_significativo",
            "vygotsky_sociocultural",
            "kolb_experiencial",
            "metodo_socratico",
            "aprendizaje_problemas",
            "aprendizaje_proyectos",
            "gamificacion",
            "repeticion_espaciada",
            "recuperacion_activa",
            "metacognicion",
            "aprendizaje_dominio",
            "carga_cognitiva"
        )
        assertEquals(expected, keys)
    }

    @Test
    fun `subject catalog covers all requested academic disciplines and arbitrary custom topics`() {
        val requested = listOf(
            "Derecho",
            "Literatura",
            "Lengua Castellana",
            "Matemáticas",
            "Álgebra",
            "Español",
            "Inglés",
            "Japonés",
            "Ciencias Naturales",
            "Ciencias Sociales"
        )
        requested.forEach { subject ->
            val profile = SubjectCurriculumCatalog.profileFor(subject)
            assertTrue("Missing curriculum guidance for $subject", profile.curriculumGuidance.isNotBlank())
            assertTrue("Missing formats for $subject", profile.recommendedFormats.isNotEmpty())
        }

        // Arbitrary custom student topic must also be cleanly supported
        val custom = SubjectCurriculumCatalog.profileFor("Robótica y Diseño 3D")
        assertEquals("Robótica y Diseño 3D", custom.canonicalName)
        assertTrue(custom.defaultStrategies.isNotEmpty())
    }

    @Test
    fun `strategy evidence adapts per subject without locking student into one rigid style`() {
        val profile = StudentProfile(userId = "u1", nickname = "Sofía", passingGrade = 3.0)
        val derechoTopic = LearningTopic(id = "t_der", title = "Acción de tutela", subject = "Derecho")
        val mathTopic = LearningTopic(id = "t_mat", title = "Funciones cuadráticas", subject = "Matemáticas")
        val topicsById = mapOf(derechoTopic.id to derechoTopic, mathTopic.id to mathTopic)

        val evaluations = listOf(
            EvaluationRecord(
                topicId = "t_der",
                subject = "Derecho",
                strategyUsed = PedagogicalStrategy.METODO_SOCRATICO.key,
                evaluationType = EvaluationType.EXAMEN_TEMA.key,
                grade = 4.9,
                passed = true,
                correctCount = 5,
                totalCount = 5
            ),
            EvaluationRecord(
                topicId = "t_der",
                subject = "Derecho",
                strategyUsed = PedagogicalStrategy.CONDUCTISMO.key,
                evaluationType = EvaluationType.QUIZ_LECCION.key,
                grade = 2.6,
                passed = false,
                correctCount = 2,
                totalCount = 5
            ),
            EvaluationRecord(
                topicId = "t_mat",
                subject = "Matemáticas",
                strategyUsed = PedagogicalStrategy.APRENDIZAJE_PROBLEMAS.key,
                evaluationType = EvaluationType.EXAMEN_TEMA.key,
                grade = 4.8,
                passed = true,
                correctCount = 5,
                totalCount = 5
            )
        )

        val derechoPlan = pedagogyEngine.buildInstructionalPlan(
            profile, derechoTopic, EvaluationType.QUIZ_LECCION, evaluations, topicsById
        )
        val mathPlan = pedagogyEngine.buildInstructionalPlan(
            profile, mathTopic, EvaluationType.QUIZ_LECCION, evaluations, topicsById
        )

        assertEquals(PedagogicalStrategy.METODO_SOCRATICO, derechoPlan.primaryStrategy)
        assertEquals(PedagogicalStrategy.APRENDIZAJE_PROBLEMAS, mathPlan.primaryStrategy)
        assertTrue(derechoPlan.responseLatencyIgnoredForPenalty)
    }

    @Test
    fun `continuous reevaluation detects stagnation and pivots away from underperforming strategy`() {
        val profile = StudentProfile(userId = "u1", nickname = "Mateo", passingGrade = 3.0)
        val algebraTopic = LearningTopic(
            id = "t_alg",
            title = "Factorización",
            subject = "Álgebra",
            completedLessons = 2,
            difficultyLevel = 3
        )
        val topicsById = mapOf(algebraTopic.id to algebraTopic)

        val stagnantEvals = listOf(
            EvaluationRecord(
                topicId = "t_alg",
                subject = "Álgebra",
                strategyUsed = PedagogicalStrategy.CONDUCTISMO.key,
                grade = 2.4,
                passed = false,
                correctCount = 2,
                totalCount = 5,
                hintsUsed = 3,
                weakConcepts = listOf("Diferencia de cuadrados")
            ),
            EvaluationRecord(
                topicId = "t_alg",
                subject = "Álgebra",
                strategyUsed = PedagogicalStrategy.CONDUCTISMO.key,
                grade = 2.6,
                passed = false,
                correctCount = 2,
                totalCount = 5,
                hintsUsed = 3,
                weakConcepts = listOf("Diferencia de cuadrados")
            )
        )

        val report = reevaluationEngine.analyzeTopicTrajectory(profile, algebraTopic, stagnantEvals, topicsById)
        assertTrue(report.isStagnant)
        assertTrue(report.shouldLaunchAdaptiveMiniTest)
        assertTrue(report.recurringWeakConcepts.contains("diferencia de cuadrados"))
        assertTrue(report.underperformingStrategies.contains(PedagogicalStrategy.CONDUCTISMO))
        assertTrue(report.recommendedPivotStrategies.isNotEmpty())
        assertNotEquals(PedagogicalStrategy.CONDUCTISMO, report.recommendedPivotStrategies.first())

        val pivotPlan = pedagogyEngine.buildInstructionalPlan(
            profile, algebraTopic, EvaluationType.MINITEST_ADAPTATIVO, stagnantEvals, topicsById, report
        )
        assertTrue(pivotPlan.isStrategyPivotExperiment)
        assertEquals(3, pivotPlan.zpdScaffoldingLevel)
        assertEquals(50, pivotPlan.maxIntroWords) // Cognitive Load cap tightened
        assertEquals(2, pivotPlan.targetDifficulty) // Stepped down 1 notch safely
    }

    @Test
    fun `healthy progress does not trigger false stagnation mini-test`() {
        val profile = StudentProfile(userId = "u1", nickname = "Camila", passingGrade = 3.0)
        val japTopic = LearningTopic(id = "t_jp", title = "Partículas は y が", subject = "Japonés")
        val topicsById = mapOf(japTopic.id to japTopic)
        val goodEvals = listOf(
            EvaluationRecord(
                topicId = "t_jp",
                subject = "Japonés",
                strategyUsed = PedagogicalStrategy.AUSUBEL_SIGNIFICATIVO.key,
                grade = 4.5,
                passed = true,
                correctCount = 4,
                totalCount = 5
            ),
            EvaluationRecord(
                topicId = "t_jp",
                subject = "Japonés",
                strategyUsed = PedagogicalStrategy.AUSUBEL_SIGNIFICATIVO.key,
                grade = 4.2,
                passed = true,
                correctCount = 4,
                totalCount = 5
            )
        )

        val report = reevaluationEngine.analyzeTopicTrajectory(profile, japTopic, goodEvals, topicsById)
        assertFalse(report.isStagnant)
        assertFalse(report.shouldLaunchAdaptiveMiniTest)
    }

    @Test
    fun `single low attempt never falsely triggers stagnation`() {
        val profile = StudentProfile(userId = "u1", nickname = "Valeria", passingGrade = 3.0)
        val topic = LearningTopic(id = "t_fis", title = "Leyes de Newton", subject = "Ciencias Naturales")
        val singleEval = listOf(
            EvaluationRecord(
                topicId = "t_fis",
                subject = "Ciencias Naturales",
                strategyUsed = PedagogicalStrategy.COGNITIVISMO.key,
                grade = 2.0,
                passed = false,
                correctCount = 1,
                totalCount = 5,
                hintsUsed = 4,
                weakConcepts = listOf("Tercera ley")
            )
        )
        val report = reevaluationEngine.analyzeTopicTrajectory(profile, topic, singleEval, mapOf(topic.id to topic))
        assertFalse(report.isStagnant)
        assertFalse(report.shouldLaunchAdaptiveMiniTest)
    }

    @Test
    fun `retention drop and hint dependence trigger stagnation and findTopStagnationCandidate detects it`() {
        val profile = StudentProfile(userId = "u1", nickname = "Andrés", passingGrade = 3.0)
        val healthyTopic = LearningTopic(id = "t_lit", title = "Realismo mágico", subject = "Literatura", completedLessons = 3)
        val strugglingTopic = LearningTopic(id = "t_ing", title = "Present Perfect", subject = "Inglés", completedLessons = 3)
        val topics = listOf(healthyTopic, strugglingTopic)
        val evals = listOf(
            EvaluationRecord(
                topicId = "t_lit",
                subject = "Literatura",
                strategyUsed = PedagogicalStrategy.AUSUBEL_SIGNIFICATIVO.key,
                evaluationType = EvaluationType.QUIZ_LECCION.key,
                grade = 4.7,
                passed = true,
                correctCount = 5,
                totalCount = 5
            ),
            EvaluationRecord(
                topicId = "t_ing",
                subject = "Inglés",
                strategyUsed = PedagogicalStrategy.CONDUCTISMO.key,
                evaluationType = EvaluationType.REPASO_ESPACIADO.key,
                grade = 2.4,
                passed = false,
                correctCount = 2,
                totalCount = 5,
                hintsUsed = 3,
                weakConcepts = listOf("for vs since")
            ),
            EvaluationRecord(
                topicId = "t_ing",
                subject = "Inglés",
                strategyUsed = PedagogicalStrategy.CONDUCTISMO.key,
                evaluationType = EvaluationType.QUIZ_LECCION.key,
                grade = 3.4,
                passed = true,
                correctCount = 3,
                totalCount = 5,
                hintsUsed = 3,
                weakConcepts = listOf("for vs since")
            )
        )

        val candidate = reevaluationEngine.findTopStagnationCandidate(profile, topics, evals)
        assertTrue(candidate != null)
        assertEquals("t_ing", candidate!!.topicId)
        assertTrue(candidate.isStagnant)
        assertTrue(candidate.shouldLaunchAdaptiveMiniTest)
        assertTrue(candidate.retentionAverage != null && candidate.retentionAverage!! < 3.0)
    }

    @Test
    fun `back-to-back adaptive mini-test does not loop infinitely while still recommending strategy pivot`() {
        val profile = StudentProfile(userId = "u1", nickname = "Lucía", passingGrade = 3.0)
        val topic = LearningTopic(id = "t_alg2", title = "Logaritmos", subject = "Álgebra", completedLessons = 2)
        val evals = listOf(
            // Most recent evaluation WAS already an adaptive mini-test
            EvaluationRecord(
                topicId = "t_alg2",
                subject = "Álgebra",
                strategyUsed = PedagogicalStrategy.METODO_SOCRATICO.key,
                evaluationType = EvaluationType.MINITEST_ADAPTATIVO.key,
                grade = 2.7,
                passed = false,
                correctCount = 2,
                totalCount = 4,
                miniTestReevaluation = true,
                weakConcepts = listOf("Cambio de base")
            ),
            EvaluationRecord(
                topicId = "t_alg2",
                subject = "Álgebra",
                strategyUsed = PedagogicalStrategy.CONDUCTISMO.key,
                evaluationType = EvaluationType.QUIZ_LECCION.key,
                grade = 2.5,
                passed = false,
                correctCount = 2,
                totalCount = 5,
                weakConcepts = listOf("Cambio de base")
            )
        )

        val report = reevaluationEngine.analyzeTopicTrajectory(profile, topic, evals, mapOf(topic.id to topic))
        assertTrue(report.isStagnant)
        // Must NOT trigger another immediate mini-test loop
        assertFalse(report.shouldLaunchAdaptiveMiniTest)
        // Must STILL pivot away from both underperforming strategies
        assertTrue(report.recommendedPivotStrategies.isNotEmpty())
        assertFalse(report.recommendedPivotStrategies.first() in report.underperformingStrategies)
    }
}

