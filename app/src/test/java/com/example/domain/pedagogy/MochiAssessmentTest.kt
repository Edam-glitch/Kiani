package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MochiAssessmentTest {
    @Test fun savingsCheckDistinguishesEachFinalDepositFromTheTotal() {
        val amounts = listOf(10, 15, 20, 25)
        for (a in amounts) for (b in amounts) for (c in amounts) {
            val check = MochiAssessment.SavingsCheck(a, b, c)
            assertEquals(3, check.choices.distinct().size)
            for (answer in check.choices) {
                assertEquals(answer == c, check.feedback(answer, false).startsWith("Correcto"))
                assertEquals(answer == a + b + c, check.feedback(answer, true).startsWith("Correcto"))
            }
        }
    }

    @Test fun budgetFeedbackSeparatesIncomeAndBothBalances() {
        for (income in listOf(50, 70, 90)) for (expenses in 30..70 step 10)
            for (saving in listOf(10, 15, 20, 25)) {
                val check = MochiAssessment.BudgetCheck(income, expenses, saving)
                assertEquals(3, check.choices.distinct().size)
                for (answer in check.choices) {
                    assertEquals(answer == income - expenses, check.feedback(answer, false).startsWith("Correcto"))
                    assertEquals(answer == income - expenses - saving, check.feedback(answer, true).startsWith("Correcto"))
                }
            }
    }

    @Test fun resultAnnouncesSpanishReviewDateBeforeTheCaseWithoutGivingAwayItsSolution() {
        val result = MochiAssessment.summarize(1, 2, KaleMethod.DOMINIO)
        val notice = requireNotNull(PracticeSchedule.spokenNotice(20001L, 20000L))
        assertTrue(notice.contains("mañana"))
        assertTrue(notice.contains("5 de octubre de 2024"))
        assertFalse(requireNotNull(PracticeSchedule.spokenNotice(20007L, 20000L)).contains("mañana"))
        assertEquals("Tu repaso está disponible.", PracticeSchedule.spokenNotice(20000L, 20000L))
        assertEquals(null, PracticeSchedule.spokenNotice(0L, 20000L))
        for (course in PracticeCourse.entries) {
            val speech = result.resultNarration(course, AssessmentView.SUMMARY, reviewNotice = notice).text
            assertTrue(speech.contains(notice))
            val scenario = course.everydayCase() ?: continue
            assertTrue(speech.indexOf(notice) < speech.indexOf(scenario.question.forPracticeSpeech()))
            assertFalse(speech.contains(scenario.explanation.forPracticeSpeech()))
            assertEquals(result.resultNarration(course, AssessmentView.APPLICATION),
                result.resultNarration(course, AssessmentView.APPLICATION, reviewNotice = notice))
        }
    }

    @Test fun retrySpeechKeepsEachMethodsOwnDenominatorAndLeavesSolutionsSeparate() {
        val brief = MochiAssessment.summarize(1, 2, KaleMethod.MICROAPRENDIZAJE)
        val full = MochiAssessment.summarize(2, 3, KaleMethod.DOMINIO)
        for (course in PracticeCourse.entries) {
            val previous = brief.retrySummary(KaleMethod.MICROAPRENDIZAJE)
            val voice = full.resultNarration(course, AssessmentView.SUMMARY, previous, KaleMethod.DOMINIO)
            assertTrue(voice.text.contains("1 de 2 (50 por ciento)"))
            assertTrue(voice.text.contains("Acertaste 2 de 3. 67 por ciento"))
            assertTrue(voice.text.contains(KaleMethod.MICROAPRENDIZAJE.label))
            assertTrue(voice.text.contains(KaleMethod.DOMINIO.label))
            val reverse = brief.resultNarration(course, AssessmentView.SUMMARY,
                full.retrySummary(KaleMethod.DOMINIO), KaleMethod.MICROAPRENDIZAJE)
            assertTrue(reverse.text.contains("2 de 3 (67 por ciento)"))
            assertTrue(reverse.text.contains("Acertaste 1 de 2. 50 por ciento"))
            if (course.everydayCase() != null) {
                assertEquals(full.resultNarration(course, AssessmentView.APPLICATION),
                    full.resultNarration(course, AssessmentView.APPLICATION, previous, KaleMethod.DOMINIO))
            }
        }
    }

    @Test fun onlyFinanceCasesLinkToEachOther() {
        val linked = PracticeCourse.entries.filter { it.relatedFinancePractice() != null }
        assertEquals(setOf(PracticeCourse.BUDGET, PracticeCourse.SAVINGS), linked.toSet())
        for (course in linked) {
            val target = requireNotNull(course.relatedFinancePractice())
            assertTrue(target != course && target.everydayCase() != null)
            assertEquals(course, target.relatedFinancePractice())
        }
    }

    @Test fun solutionPlaybackRequiresAnOpenCaseAndDoesNotRepeatTheScore() {
        for (course in PracticeCourse.entries) for (score in 0..3) {
            val summary = MochiAssessment.summarize(score, 3, KaleMethod.DOMINIO)
            val initial = summary.resultNarration(course, AssessmentView.SUMMARY)
            val opened = summary.resultNarration(course, AssessmentView.APPLICATION)
            val scenario = course.everydayCase()
            if (scenario == null) {
                assertEquals(initial, opened)
                continue
            }
            assertTrue(initial.text.contains(scenario.question.forPracticeSpeech()))
            assertFalse(initial.text.contains(scenario.explanation.forPracticeSpeech()))
            assertTrue(opened.text.endsWith(scenario.explanation.forPracticeSpeech()))
            assertFalse(opened.text.contains("Acertaste"))
            assertEquals(initial, summary.resultNarration(course,
                AssessmentView.APPLICATION.toggle(AssessmentView.APPLICATION)))
        }
    }

    @Test fun everydayCasesAreDistinctAndSolutionsCanBeHiddenAgain() {
        val cases = PracticeCourse.entries.mapNotNull { it.everydayCase() }
        assertEquals(6, cases.map { it.question }.distinct().size)
        assertTrue(cases.all { it.explanation.isNotBlank() && !it.question.contains(it.explanation) })
        val opened = AssessmentView.CORRECTIONS.toggle(AssessmentView.APPLICATION)
        assertEquals(AssessmentView.APPLICATION, opened)
        assertEquals(AssessmentView.SUMMARY, opened.toggle(AssessmentView.APPLICATION))
    }

    @Test fun reviewPanelsSwitchDirectlyAndCloseToSummary() {
        val corrections = AssessmentView.SUMMARY.toggle(AssessmentView.CORRECTIONS)
        assertEquals(AssessmentView.CORRECTIONS, corrections)
        assertEquals(AssessmentView.SUMMARY, corrections.toggle(AssessmentView.CORRECTIONS))
        val example = corrections.toggle(AssessmentView.EXAMPLE)
        assertEquals(AssessmentView.EXAMPLE, example)
        assertEquals(corrections, example.toggle(AssessmentView.CORRECTIONS))
        assertEquals(AssessmentView.SUMMARY, example.toggle(AssessmentView.EXAMPLE))
    }

    @Test fun reviewPromptIsSpokenOnceBeforeTheMatchingCorrectionOnly() {
        val summary = MochiAssessment.summarize(1, 3, KaleMethod.DOMINIO)
        val results = listOf(false, true, false)
        fun speech(vararg reviewed: Int) = summary.spokenCorrections(results, reviewed.toList()) {
            LinearEquationExercise(3, 5, -7)
        }
        val original = speech()
        assertEquals(original, speech(2, 4))
        val guided = speech(2, 3, 3)
        val prompt = summary.reviewPrompt
        assertTrue(guided.indexOf(prompt) > guided.indexOf("Reto 3."))
        assertTrue(guided.contains("$prompt Corrección."))
        assertEquals(original, guided.replaceFirst("$prompt ", ""))
    }

    @Test fun correctionSpeechReadsOnlyMissedExercisesInOrder() {
        val summary = MochiAssessment.summarize(1, 3, KaleMethod.DOMINIO)
        val visited = mutableListOf<Int>()
        val speech = summary.spokenCorrections(listOf(false, true, false)) { number ->
            visited.add(number)
            LinearEquationExercise(3, 5, -7)
        }
        assertEquals(listOf(1, 3), visited)
        assertTrue(speech.startsWith("Reto 1. ¿Cuánto vale equis"))
        assertTrue(speech.contains("Corrección. Resta 5"))
        assertTrue(speech.contains("Reto 3."))
        assertTrue(MochiAssessment.summarize(2, 2, KaleMethod.DOMINIO)
            .spokenCorrections(listOf(true, true)) { error("No hay errores") }.isEmpty())
    }

    @Test fun correctionsKeepOriginalNumbersAndSkipUnplayedStages() {
        for (total in 2..3) for (mask in 0 until (1 shl total)) {
            val results = List(total) { mask and (1 shl it) != 0 }
            val summary = MochiAssessment.summarize(mask.countOneBits(), total, KaleMethod.DOMINIO)
            assertEquals((1..total).filter { !results[it - 1] }, summary.missedStages(results))
        }
    }

    @Test fun speechIncludesScoreAndCourseGuidanceForBothSessionLengths() {
        for (course in PracticeCourse.entries) for (total in 2..3) for (score in 0..total) {
            val summary = MochiAssessment.summarize(score, total, KaleMethod.DOMINIO)
            val speech = summary.spokenSummary(course)
            assertTrue(speech.startsWith("Acertaste $score de $total. ${summary.percent} por ciento."))
            assertTrue(speech.contains(summary.traditionalBand.label))
            assertTrue(speech.contains(summary.decision.message))
            assertTrue(speech.endsWith(summary.guidanceFor(course).replace(" · ", ". ")))
            assertFalse(speech.contains(" · "))
        }
    }

    @Test fun everyCourseUsesItsOwnMaterialForTheNextStep() {
        for (course in PracticeCourse.entries) {
            val targets = listOf(0 to course.reinforcement, 2 to course.openResponse().prompt, 3 to course.objective)
            for ((score, target) in targets) {
                val summary = MochiAssessment.summarize(score, 3, KaleMethod.EXPERIENCIAL)
                val guidance = summary.guidanceFor(course)
                assertTrue(guidance.startsWith(course.title))
                assertTrue(guidance.contains(summary.nextClass))
                assertTrue(guidance.contains(target))
            }
        }
    }

    @Test fun partialMasteryKeepsGuidedPracticeInBothMessages() {
        val summary = MochiAssessment.summarize(2, 3, KaleMethod.DOMINIO)
        assertEquals(KaleTraditionalBand.DEVELOPING, summary.traditionalBand)
        assertEquals(KaleMethod.DOMINIO, summary.decision.recommendedMethod)
        assertTrue(summary.nextClass.contains("aprendizaje por dominio"))
        assertTrue(summary.decision.message.contains("paso a paso"))
        assertFalse(summary.nextClass.contains("recuperación activa"))
    }

    @Test fun everyMethodKeepsThePromisedRouteForEveryValidScore() {
        for (method in KaleMethod.entries) for (total in 1..20) for (correct in 0..total) {
            val summary = MochiAssessment.summarize(correct, total, method)
            val expected = when {
                correct == total -> KaleMethod.ESPACIADA
                correct * 2 < total || method == KaleMethod.DOMINIO -> KaleMethod.DOMINIO
                else -> KaleMethod.RECUPERACION
            }
            assertEquals(expected, summary.decision.recommendedMethod)
            val hint = when (expected) {
                KaleMethod.ESPACIADA -> "repaso espaciado"
                KaleMethod.DOMINIO -> "aprendizaje por dominio"
                else -> "recuperación activa"
            }
            assertTrue(summary.nextClass.contains(hint))
            assertFalse(summary.grantsReward)
        }
    }

    @Test fun perfectTraditionalResultAdvancesToSpacedReview() {
        val summary = MochiAssessment.summarize(3, 3, KaleMethod.EXPERIENCIAL)
        assertEquals(100, summary.percent)
        assertEquals(KaleTraditionalBand.MASTERED, summary.traditionalBand)
        assertEquals(KaleNextAction.ADVANCE, summary.decision.action)
        assertEquals(KaleMethod.ESPACIADA, summary.decision.recommendedMethod)
        assertTrue(summary.nextClass.contains("siguiente objetivo"))
        assertFalse(summary.grantsReward)
    }

    @Test fun partialTraditionalResultKeepsTheSkillAndAdaptsTheNextClass() {
        val summary = MochiAssessment.summarize(2, 3, KaleMethod.AUDITIVO)
        assertEquals(67, summary.percent)
        assertEquals(KaleTraditionalBand.DEVELOPING, summary.traditionalBand)
        assertEquals(KaleNextAction.PRACTICE, summary.decision.action)
        assertEquals(KaleMethod.RECUPERACION, summary.decision.recommendedMethod)
        assertTrue(summary.nextClass.contains("misma habilidad"))
    }

    @Test fun lowResultReinforcesWithoutAwardOrSpeedPenalty() {
        val summary = MochiAssessment.summarize(0, 2, KaleMethod.DOMINIO)
        assertEquals(0, summary.percent)
        assertEquals(KaleTraditionalBand.REINFORCEMENT, summary.traditionalBand)
        assertEquals(KaleNextAction.REINFORCE, summary.decision.action)
        assertEquals(KaleMethod.DOMINIO, summary.decision.recommendedMethod)
        assertFalse(summary.grantsReward)
        assertFalse(summary.nextClass.contains("rápido", ignoreCase = true))
        assertFalse(summary.nextClass.contains("lento", ignoreCase = true))
    }

    @Test fun invalidTraditionalCountsAreRejectedBeforeCreatingARoute() {
        listOf(-1 to 2, 3 to 2, 0 to 0).forEach { (correct, total) ->
            assertTrue(runCatching {
                MochiAssessment.summarize(correct, total, KaleMethod.DOMINIO)
            }.isFailure)
        }
    }
}
