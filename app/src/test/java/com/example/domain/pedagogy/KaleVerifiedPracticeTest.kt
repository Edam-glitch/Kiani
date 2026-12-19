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
        assertNull(KaleVerifiedPractice.courseForTopic("Ecuaciones cuadráticas", "Matemáticas"))
        assertNull(KaleVerifiedPractice.courseForTopic("Ciclo del agua", "Derecho"))
        assertNull(KaleVerifiedPractice.courseForTopic("Porcentajes de probabilidad", "Matemáticas"))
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
