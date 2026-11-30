package com.example.ui.screens

import com.example.data.preferences.GuestProgress
import com.example.data.preferences.GuestStudentProfile
import com.example.data.preferences.LocalMochiState
import com.example.domain.pedagogy.GuestDiagnostic
import org.junit.Assert.*
import org.junit.Test

class LocalEntrySetupTest {
    @Test fun missingFieldsNeverOpenTheHomeEvenWithAnExistingPet() {
        val initial = GuestProgress(active = true)
        assertEquals(LocalEntryPhase.PROFILE,localEntryPhase(initial))
        val partial = initial.updateStudent(GuestStudentProfile.fromInput("Luna",null,"secundaria"))
        assertEquals(LocalEntryPhase.PROFILE,localEntryPhase(partial))
        val profile = partial.updateStudent(GuestStudentProfile.fromInput("Luna",14,"secundaria"))
        assertEquals(LocalEntryPhase.DIAGNOSTIC,localEntryPhase(profile))
    }

    @Test fun profileThenDiagnosticThenHatchPreservingExistingProgress() {
        var progress = GuestProgress(active = true,mochi = LocalMochiState(hatched = false))
            .complete("fractions")
            .updateStudent(GuestStudentProfile.fromInput("Luna",14,"secundaria"))
        val coins = progress.koins
        assertEquals(LocalEntryPhase.DIAGNOSTIC,localEntryPhase(progress))
        repeat(40) {
            if (GuestDiagnostic.recommendation(progress.diagnosticAnswers) == null) {
                val q = requireNotNull(GuestDiagnostic.next(progress.student,progress.diagnosticAnswers))
                progress = progress.submitDiagnostic(q.stepIndex,q.options.first().id)
            }
        }
        assertNotNull(GuestDiagnostic.recommendation(progress.diagnosticAnswers))
        assertEquals(LocalEntryPhase.HATCH,localEntryPhase(progress))
        val existing = progress.copy(mochi = progress.mochi.copy(hatched = true))
        assertEquals(LocalEntryPhase.HOME,localEntryPhase(existing))
        assertEquals(setOf("fractions"),existing.completed)
        assertEquals(coins,existing.koins)
    }
}
