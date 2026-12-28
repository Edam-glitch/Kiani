package com.example.domain.pedagogy

import com.example.data.model.StudentProfile
import com.example.domain.pedagogy.profile.JustifiedPractice
import com.example.domain.pedagogy.profile.LessonBrief
import com.example.domain.pedagogy.profile.LessonSource
import com.example.domain.pedagogy.profile.Signal
import com.example.domain.pedagogy.profile.Skill
import com.example.domain.pedagogy.profile.SkillEvidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KaleVerifiedPracticeTest {
    @Test fun exactReviewedTopicsRouteToExistingCatalog() {
        assertEquals(PracticeCourse.PERCENTAGE, KaleVerifiedPractice.courseForTopic(" PORCENTAJES ", "Matemáticas"))
        assertEquals(PracticeCourse.EQUATIONS, KaleVerifiedPractice.courseForTopic("Ecuaciones de primer grado", "Álgebra"))
        assertEquals(PracticeCourse.READING, KaleVerifiedPractice.courseForTopic("Comprensión lectora", "Español"))
        assertEquals(PracticeCourse.WATER, KaleVerifiedPractice.courseForTopic("Ciclo hidrológico", "Ciencias naturales"))
        val water = com.example.ui.components.OfflineLearningLibrary.cards.single { it.id == "water_cycle" }
        assertEquals(PracticeCourse.WATER, KaleVerifiedPractice.courseForTopic(water.title, water.area))
        assertNull(KaleVerifiedPractice.courseForTopic(water.title, "Derecho"))
        assertEquals(PracticeCourse.BUDGET, KaleVerifiedPractice.courseForTopic("Presupuesto personal", "Finanzas"))
        assertEquals(PracticeCourse.SAVINGS, KaleVerifiedPractice.courseForTopic("Plan de ahorro", "Finanzas para la vida"))
        assertEquals(PracticeCourse.DIGITAL_SAFETY, KaleVerifiedPractice.courseForTopic("Seguridad digital", "Tecnología"))
        assertEquals(PracticeCourse.CITIZENSHIP, KaleVerifiedPractice.courseForTopic("Derechos y deberes", "Ciencias sociales"))
        assertEquals(PracticeCourse.FIRST_AID, KaleVerifiedPractice.courseForTopic("Primeros auxilios", "Salud"))
        assertEquals(PracticeCourse.PROBLEM_SOLVING, KaleVerifiedPractice.courseForTopic("Solución de problemas", "Habilidades cotidianas"))
        assertNull(KaleVerifiedPractice.courseForTopic("Ecuaciones cuadráticas", "Matemáticas"))
        assertNull(KaleVerifiedPractice.courseForTopic("Ciclo del agua", "Derecho"))
        assertNull(KaleVerifiedPractice.courseForTopic("Porcentajes de probabilidad", "Matemáticas"))
        assertNull(KaleVerifiedPractice.courseForTopic("Presupuesto personal", "Ciencias naturales"))
        assertNull(KaleVerifiedPractice.courseForTopic("Plan de ahorro", "Matemáticas"))
        assertNull(KaleVerifiedPractice.courseForTopic("Seguridad digital", "Finanzas"))
        assertNull(KaleVerifiedPractice.courseForTopic("Derechos y deberes", "Matemáticas"))
        assertNull(KaleVerifiedPractice.courseForTopic("Primeros auxilios", "Finanzas"))
        assertNull(KaleVerifiedPractice.courseForTopic("Solución de problemas", "Matemáticas"))
    }

    @Test fun unconfirmedAndInvalidProfilesDoNotInventARecommendation() {
        val profile = StudentProfile(primaryApproach = "experiencial", subjectStrategyMap = mapOf("Matemáticas" to "gamificacion"))
        assertEquals(PedagogicalStrategy.CONSTRUCTIVISMO, KaleVerifiedPractice.recommendation(PracticeCourse.PERCENTAGE, profile))
        assertEquals(PedagogicalStrategy.GAMIFICACION, KaleVerifiedPractice.recommendation(PracticeCourse.PERCENTAGE, profile.copy(testCompleted = true)))
        assertEquals(PedagogicalStrategy.CONSTRUCTIVISMO, KaleVerifiedPractice.recommendation(PracticeCourse.PERCENTAGE, profile.copy(testCompleted = true,
            primaryApproach = "desconocido", subjectStrategyMap = emptyMap())))
        assertEquals(PedagogicalStrategy.RECUPERACION_ACTIVA, KaleVerifiedPractice.recommendation(PracticeCourse.EQUATIONS,
            profile.copy(testCompleted = true, subjectStrategyMap = mapOf("Álgebra" to "recuperacion_activa"))))
    }

    @Test fun invalidSubjectDoesNotHideValidDiagnosticForAlgebra() {
        val profile = StudentProfile(testCompleted = true, primaryApproach = "gamificacion",
            subjectStrategyMap = mapOf("Matemáticas" to "desconocido", "Álgebra" to "recuperacion_activa"))
        assertEquals(PedagogicalStrategy.RECUPERACION_ACTIVA,
            KaleVerifiedPractice.recommendation(PracticeCourse.EQUATIONS, profile))
        assertEquals(PedagogicalStrategy.GAMIFICACION,
            KaleVerifiedPractice.recommendation(PracticeCourse.PERCENTAGE, profile))
    }

    @Test fun everydayPlanningUsesSituationEvidenceBeforeTheFirstVerifiedAttempt() {
        val task = SkillEvidence(Skill.SITUATION, "comparación de costos", 3, false, 4)
        val strategy = PedagogicalStrategy.APRENDIZAJE_PROBLEMAS
        val activity = JustifiedPractice(setOf(strategy), "Compara dos planes", "Actividad 4", setOf(4))
        val brief = LessonBrief(LessonSource.PRELOADED, Skill.SITUATION, emptySet(), emptySet(),
            listOf(task), Signal.TRY_WITH_HELP, listOf(activity))
        val rules = brief.copy(focus = Skill.APPLICATION, observations = listOf(task.copy(skill = Skill.APPLICATION)))
        for (course in listOf(PracticeCourse.BUDGET, PracticeCourse.SAVINGS, PracticeCourse.PROBLEM_SOLVING)) {
            assertEquals(strategy, KaleVerifiedPractice.recommendation(course, brief))
            assertNull(KaleVerifiedPractice.recommendation(course, rules))
            assertEquals(PedagogicalStrategy.APRENDIZAJE_DOMINIO, KaleVerifiedPractice.recommendation(course,
                brief.copy(signal = Signal.REPEATED_DIFFICULTY, observations = listOf(task, task.copy(activity = 7)))))
        }
        assertNull(KaleVerifiedPractice.recommendation(PracticeCourse.DIGITAL_SAFETY, brief))
        assertEquals(strategy, KaleVerifiedPractice.recommendation(PracticeCourse.DIGITAL_SAFETY, rules))
    }

    @Test fun lessonBriefDoesNotUseUnrelatedOrUnseenEvidence() {
        val evidence = SkillEvidence(Skill.MATH, "porcentajes", 1, false, 2)
        val method = JustifiedPractice(setOf(PedagogicalStrategy.CARGA_COGNITIVA), "Ejemplo corto", "Actividad 2", setOf(2))
        val unrelated = method.copy(methods = setOf(PedagogicalStrategy.GAMIFICACION), sources = setOf(3))
        val brief = LessonBrief(LessonSource.PRELOADED, Skill.MATH, emptySet(), emptySet(), listOf(evidence), Signal.TRY_WITH_HELP, listOf(unrelated, method))
        assertEquals(PedagogicalStrategy.CARGA_COGNITIVA, KaleVerifiedPractice.recommendation(PracticeCourse.PERCENTAGE, brief))
        assertNull(KaleVerifiedPractice.recommendation(PracticeCourse.WATER, brief))
        assertNull(KaleVerifiedPractice.recommendation(PracticeCourse.PERCENTAGE, brief.copy(signal = Signal.UNSEEN, observations = emptyList())))
        assertEquals(PedagogicalStrategy.APRENDIZAJE_DOMINIO, KaleVerifiedPractice.recommendation(PracticeCourse.PERCENTAGE,
            brief.copy(signal = Signal.REPEATED_DIFFICULTY, observations = listOf(evidence, evidence.copy(activity = 4)))))
    }

    @Test fun newestVerifiedResultAdaptsNextPracticeWithoutUsingSpeedOrRewards() {
        val owner = "google-owner"
        fun evidence(correct: Long, total: Long, user: String = owner, topic: String = "verified_percent") =
            KaleVerifiedEvidenceSnapshot(user, topic, correct, total)
        fun decide(items: List<KaleVerifiedEvidenceSnapshot>) =
            KaleVerifiedPractice.recommendationFromVerifiedEvidence(
                PracticeCourse.PERCENTAGE, owner, items, PedagogicalStrategy.CONSTRUCTIVISMO
            )

        assertNull(decide(listOf(evidence(3, 2))).notice)
        assertEquals(1, decide(listOf(evidence(1, 2), evidence(1, 2, user = "other"))).attemptCount)
        for (count in 2..7) {
            val result = decide(List(count) { evidence(1, 2) })
            assertEquals(minOf(5, count), result.attemptCount)
            assertEquals(true, result.notice?.contains("últimos ${minOf(5, count)} resultados"))
        }
        assertEquals(PedagogicalStrategy.REPETICION_ESPACIADA, decide(listOf(evidence(2, 2))).strategy)
        assertEquals(PedagogicalStrategy.RECUPERACION_ACTIVA, decide(listOf(evidence(1, 2))).strategy)
        assertEquals(PedagogicalStrategy.APRENDIZAJE_DOMINIO, decide(listOf(evidence(0, 2))).strategy)
        assertEquals(PedagogicalStrategy.CONSTRUCTIVISMO, decide(listOf(evidence(2, 2, user = "other"))).strategy)
        assertEquals(PedagogicalStrategy.CONSTRUCTIVISMO, decide(listOf(evidence(2, 2, topic = "ordinary-topic"))).strategy)
        assertEquals(PedagogicalStrategy.RECUPERACION_ACTIVA, decide(listOf(evidence(1, 2), evidence(2, 2))).strategy)
    }

    @Test fun firstVerifiedAttemptChangesMethodAndPreservesVoice() {
        val course = PracticeCourse.PERCENTAGE
        val advice = KaleProfileAdvice(PedagogicalStrategy.APRENDIZAJE_DOMINIO, KaleMediaMode.VOICE)
        val first = KaleVerifiedPractice.forConfirmedProfile(course, "student", emptyList(), advice)
        val result = KaleVerifiedEvidenceSnapshot("student", "verified_percent", 3L, 3L)
        val next = KaleVerifiedPractice.forConfirmedProfile(course, "student", listOf(result), advice)
        assertEquals(PedagogicalStrategy.APRENDIZAJE_DOMINIO, first.strategy)
        assertEquals(PedagogicalStrategy.REPETICION_ESPACIADA, next.strategy)
        for (decision in listOf(first, next)) {
            val method = KaleMethod.fromStrategy(decision.strategy, course, false)
            assertEquals(KaleMediaMode.VOICE, KaleMediaPlanner.plan(course, method, false, decision.preferredMedia).primary)
        }
    }

    @Test fun recentVerifiedWindowRequiresSustainedMasteryAndIgnoresInvalidRecords() {
        val owner = "google-owner"
        fun evidence(correct: Long, total: Long, user: String = owner, topic: String = "verified_percent") =
            KaleVerifiedEvidenceSnapshot(user, topic, correct, total)
        fun strategy(items: List<KaleVerifiedEvidenceSnapshot>) =
            KaleVerifiedPractice.recommendationFromVerifiedEvidence(
                PracticeCourse.PERCENTAGE, owner, items, PedagogicalStrategy.CONSTRUCTIVISMO
            ).strategy

        // A perfect latest attempt does not hide substantial recent difficulty.
        assertEquals(PedagogicalStrategy.RECUPERACION_ACTIVA,
            strategy(listOf(evidence(3, 3), evidence(0, 3))))
        assertEquals(PedagogicalStrategy.REPETICION_ESPACIADA,
            strategy(listOf(evidence(3, 3), evidence(2, 3), evidence(3, 3))))
        assertEquals(PedagogicalStrategy.APRENDIZAJE_DOMINIO,
            strategy(listOf(evidence(1, 3), evidence(0, 3))))
        assertEquals(PedagogicalStrategy.REPETICION_ESPACIADA,
            strategy(listOf(evidence(3, 3), evidence(99, 3), evidence(3, 3, user = "other"))))
        // Only five newest valid records may influence the current route.
        assertEquals(PedagogicalStrategy.APRENDIZAJE_DOMINIO,
            strategy(List(5) { evidence(0, 3) } + evidence(3, 3)))
    }

    @Test fun repeatedDifficultyNeedsTwoDifferentValidActivities() {
        val first = SkillEvidence(Skill.MATH, "fracciones", 1, false, 1)
        val brief = LessonBrief(LessonSource.PRELOADED, Skill.MATH, emptySet(), emptySet(),
            listOf(first, first.copy(activity = 3)), Signal.REPEATED_DIFFICULTY, emptyList())
        fun suggest(second: SkillEvidence) = KaleVerifiedPractice.recommendation(
            PracticeCourse.PERCENTAGE, brief.copy(observations = listOf(first, second)))
        assertNull(suggest(first))
        assertNull(suggest(first.copy(resolved = true)))
        assertNull(suggest(first.copy(activity = 0)))
        assertNull(suggest(first.copy(skill = Skill.READING, activity = 2)))
        assertEquals(PedagogicalStrategy.APRENDIZAJE_DOMINIO, suggest(first.copy(activity = 3)))
    }
}
