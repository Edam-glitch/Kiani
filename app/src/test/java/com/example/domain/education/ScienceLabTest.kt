package com.example.domain.education

import org.junit.Assert.*
import org.junit.Test

class ScienceLabTest {
    @Test fun conservesMechanicalEnergyAndStopsAtGround() {
        val inputs = listOf(12.0, 9.81, 2.0)
        val end = ScienceLab.MOTION.sample(inputs).last().value
        listOf(0.0, end / 3, end / 2, end, end * 2).forEach { t ->
            val measurements = ScienceLab.MOTION.sample(inputs, t)
            assertEquals(144.0, measurements[3].value + measurements[4].value, 1e-8)
        }
        assertEquals(0.0, ScienceLab.MOTION.sample(inputs, end * 2)[1].value, 1e-8)
    }

    @Test fun resistorTopologiesObeyOhmsAndKirchhoffsLaws() {
        val series = ScienceLab.CIRCUIT.sample(listOf(12.0, 4.0, 6.0, 0.0))
        val parallel = ScienceLab.CIRCUIT.sample(listOf(12.0, 4.0, 6.0, 1.0))
        assertEquals(10.0, series[0].value, 1e-8)
        assertEquals(2.4, parallel[0].value, 1e-8)
        assertEquals(parallel[1].value, parallel[2].value + parallel[3].value, 1e-8)
    }

    @Test fun waveRepeatsAfterOneWavelength() {
        val inputs = listOf(3.0, 6.0, 2.0)
        val wave = ScienceLab.WAVE
        assertEquals(wave.waveAt(inputs, .3, .16), wave.waveAt(inputs, 2.3, .16), 1e-8)
    }

    @Test fun snellAndTotalInternalReflection() {
        val optics = ScienceLab.OPTICS
        assertEquals(28.1255, optics.sample(listOf(45.0, 1.0, 1.5))[1].value, .01)
        assertEquals(1, optics.sample(listOf(45.0, 1.5, 1.0)).size)
    }

    @Test fun reactionConservesEveryAtom() {
        for (hydrogen in 0..12) for (oxygen in 0..8) {
            val result = ScienceLab.REACTION.sample(listOf(hydrogen.toDouble(), oxygen.toDouble()))
            assertEquals(2 * hydrogen.toDouble(), 2 * result[0].value + 2 * result[1].value, 1e-8)
            assertEquals(2 * oxygen.toDouble(), result[0].value + 2 * result[2].value, 1e-8)
        }
    }

    @Test fun changingSlopeLeavesInterceptAndMovingVertexLeavesArea() {
        assertEquals(2.0, ScienceLab.FUNCTION.sample(listOf(4.0, 2.0, 0.0))[1].value, 0.0)
        assertEquals(6.0, ScienceLab.GEOMETRY.sample(listOf(4.0, 3.0, 1.0)).first().value, 0.0)
        assertEquals(6.0, ScienceLab.GEOMETRY.sample(listOf(4.0, 3.0, 9.0)).first().value, 0.0)
    }

    @Test fun equivalenceAndValidationUseClosedDomain() {
        assertEquals(0.0, ScienceLab.FRACTION.sample(listOf(1.0, 2.0, 3.0, 6.0)).last().value, 0.0)
        val improper = ScienceLab.FRACTION.sample(listOf(4.0, 2.0, 6.0, 3.0))
        assertEquals(2.0, improper.first().value, 0.0)
        assertEquals(0.0, improper.last().value, 0.0)
        assertThrows(IllegalArgumentException::class.java) { ScienceLab.FRACTION.sample(listOf(1.0, 0.0, 3.0, 6.0)) }
    }
}
