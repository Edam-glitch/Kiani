package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test

class LocalScienceTutorTest {
    @Test fun temperatureConversions() {
        assertTrue(LocalScienceTutor.answer("convierte 0 °C a °F")!!.contains("**32 °F**"))
        assertTrue(LocalScienceTutor.answer("100 C a K")!!.contains("**373,15 K**"))
        assertTrue(LocalScienceTutor.answer("32 F a C")!!.contains("**0 °C**"))
        assertTrue(LocalScienceTutor.answer("-40 F a C")!!.contains("**-40 °C**"))
        assertTrue(LocalScienceTutor.answer("0 K a F")!!.contains("**-459,67 °F**"))
        assertTrue(LocalScienceTutor.answer("33 F a C")!!.contains("≈"))
        assertTrue(LocalScienceTutor.answer("-274 C a K")!!.contains("cero absoluto"))
    }

    @Test fun scientificFormulasAndInvalidValues() {
        assertTrue(LocalScienceTutor.answer("velocidad: 72 km en 1 h")!!.contains("**20 m/s**"))
        assertTrue(LocalScienceTutor.answer("velocidad 30 m en 2 min")!!.contains("**0,25 m/s**"))
        assertTrue(LocalScienceTutor.answer("densidad: 2 kg en 1 l")!!.contains("**2 g/cm³**"))
        assertTrue(LocalScienceTutor.answer("densidad 2000 kg en 1 m³")!!.contains("**2 g/cm³**"))
        assertTrue(LocalScienceTutor.answer("velocidad 2 m en 0 s")!!.contains("mayor que cero"))
        assertTrue(LocalScienceTutor.answer("densidad -1 g en 2 ml")!!.contains("no negativa"))
        assertNull(LocalScienceTutor.answer("1.000 C a F"))
        assertNull(LocalScienceTutor.answer("velocidad 20 m en 5 s y explica"))
        assertNull(LocalScienceTutor.answer("densidad 5 g en 2 kg"))
    }

    @Test fun sharedTutorUsesScienceTool() {
        assertTrue(LocalTutorAnswers.answer("velocidad 72 km en 1 h")!!.contains("**20 m/s**"))
        assertTrue(LocalTutorAnswers.answer("convierte 0 °C a °F")!!.contains("**32 °F**"))
    }
}
