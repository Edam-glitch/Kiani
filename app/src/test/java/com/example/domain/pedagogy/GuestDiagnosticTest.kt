package com.example.domain.pedagogy

import com.example.data.preferences.GuestProgress
import com.example.data.preferences.GuestStudentProfile
import org.junit.Assert.*
import org.junit.Test

class GuestDiagnosticTest {
    @Test fun retakesRotateContextsAndKeepAllEightApproachesCovered() {
        val student = GuestStudentProfile.fromInput("Alumno", 17, "decimo")
        var progress = GuestProgress(student = student).complete("fractions")
        val initialCoins = progress.koins
        val initialClasses = progress.completed
        val firstQuestions = mutableSetOf<String>()
        repeat(3) {
            val opportunities = mutableMapOf<String, Int>()
            val seen = mutableSetOf<String>()
            while (true) {
                val q = GuestDiagnostic.next(student, progress.diagnosticAnswers, progress.diagnosticRound) ?: break
                if (q.stepIndex == 0) firstQuestions.add(q.questionText)
                assertTrue(seen.add(q.questionText))
                q.options.forEach { option ->
                    opportunities[option.approachTag] = (opportunities[option.approachTag] ?: 0) + 1
                }
                progress = progress.submitDiagnostic(q.stepIndex, q.options.first().id)
                assertTrue(GuestDiagnostic.valid(student, progress.diagnosticAnswers, progress.diagnosticRound))
            }
            assertEquals(8, opportunities.size)
            assertTrue(opportunities.values.all { count -> count >= 3 })
            assertTrue(progress.diagnosticAnswers.size in 8..12)
            assertNotNull(GuestDiagnostic.recommendation(progress.diagnosticAnswers))
            progress = progress.restartDiagnostic()
            assertEquals(initialCoins, progress.koins)
            assertEquals(initialClasses, progress.completed)
        }
        assertEquals(3, firstQuestions.size)
    }

    @Test fun onboardingIsPreferenceOnlyAndEveryOptionIsAccepted() {
        val student = GuestStudentProfile.fromInput("Alumno", 17, "decimo")
        for (choice in 0..3) {
            var progress = GuestProgress(student = student)
            while (true) {
                val q = GuestDiagnostic.next(student, progress.diagnosticAnswers) ?: break
                val step = progress.diagnosticAnswers.size
                assertEquals(step, q.stepIndex)
                assertEquals(12, q.totalSteps)
                assertEquals("Preferencia adaptativa", q.categoryLabel)
                assertEquals(4, q.options.size)
                assertEquals(4, q.options.map { it.approachTag }.distinct().size)
                assertTrue(q.options.all { it.correctForMiniTask })
                val next = progress.submitDiagnostic(q.stepIndex, q.options[choice].id)
                assertEquals(step + 1, next.diagnosticAnswers.size)
                assertTrue(GuestDiagnostic.valid(student, next.diagnosticAnswers))
                if (next.diagnosticAnswers.size < 8) assertNull(GuestDiagnostic.recommendation(next.diagnosticAnswers))
                progress = next
            }
            assertTrue(progress.diagnosticAnswers.size in 8..12)
            assertNotNull(GuestDiagnostic.recommendation(progress.diagnosticAnswers))
            assertEquals(0, progress.koins)
        }
    }

    @Test fun firstChoiceChangesFollowupAndUnchosenOptionsAreNotGrades() {
        val student = GuestStudentProfile.fromInput("Alumno", 17, "decimo")
        val p = GuestProgress(student = student)
        val q = requireNotNull(GuestDiagnostic.next(student, emptyList()))
        val nextQuestions = q.options.map { option ->
            val answered = p.submitDiagnostic(0, option.id)
            val next = requireNotNull(GuestDiagnostic.next(student, answered.diagnosticAnswers))
            assertTrue(next.options.any { it.approachTag == option.approachTag })
            assertNull(GuestDiagnostic.recommendation(answered.diagnosticAnswers))
            next.questionText
        }
        assertTrue(nextQuestions.distinct().size > 1)
    }

    @Test fun everyOpeningContextBranchesAndCanBeRetaken() {
        val student = GuestStudentProfile.fromInput("Alumno", 17, "decimo")
        val openings = mutableSetOf<String>()
        for (round in 0 until GuestDiagnostic.retakeCount) {
            val initial = GuestProgress(student = student, diagnosticRound = round)
            val first = requireNotNull(GuestDiagnostic.next(student, emptyList(), round))
            assertTrue(openings.add(first.questionText))
            val followups = first.options.map { option ->
                val after = initial.submitDiagnostic(0, option.id)
                assertTrue(GuestDiagnostic.valid(student, after.diagnosticAnswers, round))
                val followup = requireNotNull(GuestDiagnostic.next(student, after.diagnosticAnswers, round))
                assertTrue(followup.options.any { it.approachTag == option.approachTag })
                followup.questionText
            }
            assertTrue(followups.distinct().size > 1)
        }
        assertEquals(32, openings.size)
    }

    @Test fun legacyDiagnosticRemainsReadable() {
        val student = GuestStudentProfile.fromInput("Alumno", 17, "decimo")
        val controller = DynamicDiagnosticController()
        var answers = emptyList<com.example.data.model.DiagnosticAnswerRecord>()
        repeat(12) {
            val question = com.example.data.repository.LocalDiagnosticQuestions.select(
                17L, "decimo", controller.evaluateNextStep(answers), answers, emptyList()
            ) ?: return@repeat
            val option = question.options.first()
            answers = answers + com.example.data.model.DiagnosticAnswerRecord(
                stepIndex = question.stepIndex, categoryLabel = question.categoryLabel,
                questionText = question.questionText, selectedOptionText = option.text,
                approachTag = option.approachTag, solvedCorrectly = option.correctForMiniTask
            )
            assertTrue(GuestDiagnostic.valid(student, answers))
        }
        assertNotNull(GuestDiagnostic.recommendation(answers))
    }

    @Test fun completeLocalDiagnosticAndRejectStaleAnswers() {
        var p = GuestProgress(student = GuestStudentProfile.fromInput("Alumno", 17, "decimo"))
        for (i in 0 until 12) {
            val q = GuestDiagnostic.next(p.student, p.diagnosticAnswers) ?: break
            val id = q.options.first().id
            val next = p.submitDiagnostic(q.stepIndex, id)
            assertEquals(p.diagnosticAnswers.size + 1, next.diagnosticAnswers.size)
            assertEquals(next, next.submitDiagnostic(q.stepIndex, id))
            assertTrue(GuestDiagnostic.valid(next.student, next.diagnosticAnswers))
            p = next
        }
        assertNotNull(GuestDiagnostic.recommendation(p.diagnosticAnswers))
        assertNull(GuestDiagnostic.next(p.student, p.diagnosticAnswers))
        assertEquals(0, p.koins)
        assertTrue(p.updateStudent(p.student.copy(age = 18)).diagnosticAnswers.isEmpty())
        assertEquals(p.diagnosticAnswers, p.updateStudent(p.student.copy(nickname = "Otro")).diagnosticAnswers)
    }

    @Test fun rejectInvalidOptionAndForgedAnswer() {
        val p = GuestProgress()
        val q = requireNotNull(GuestDiagnostic.next(p.student, p.diagnosticAnswers))
        assertEquals(p, p.submitDiagnostic(q.stepIndex, "unknown"))
        val next = p.submitDiagnostic(q.stepIndex, q.options.first().id)
        val forged = next.diagnosticAnswers.single().copy(selectedOptionText = "inventada")
        assertFalse(GuestDiagnostic.valid(p.student, listOf(forged)))
    }
}
