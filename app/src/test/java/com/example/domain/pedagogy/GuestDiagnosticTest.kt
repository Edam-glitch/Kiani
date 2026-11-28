package com.example.domain.pedagogy

import com.example.data.preferences.GuestProgress
import com.example.data.preferences.GuestStudentProfile
import org.junit.Assert.*
import org.junit.Test

class GuestDiagnosticTest {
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
