package com.example

import com.example.data.model.StudentProfile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BasicClassicEntryTest {
    @Test fun kianiRouteResumesLocalEvenDuringSubsequentWork() {
        org.junit.Assert.assertEquals("loading",resolveKianiAccessRoute("auto",false,true))
        org.junit.Assert.assertEquals("welcome",resolveKianiAccessRoute("auto",false,false))
        org.junit.Assert.assertEquals("local",resolveKianiAccessRoute("auto",true,false))
        org.junit.Assert.assertEquals("local",resolveKianiAccessRoute("auto",true,true))
        org.junit.Assert.assertEquals("welcome",resolveKianiAccessRoute("welcome",true,false))
        org.junit.Assert.assertEquals("recovery",resolveKianiAccessRoute("recovery",false,false))
    }

    @Test fun newAccountDoesNotForceRegistration() {
        assertFalse(shouldShowRegistration(null, false))
    }

    @Test fun newAccountCanRequestRegistration() {
        assertTrue(shouldShowRegistration(null, true))
    }

    @Test fun returningFromRegistrationRestoresClassicEntry() {
        assertTrue(shouldShowRegistration(null, true))
        assertFalse(shouldShowRegistration(null, false))
    }
}
