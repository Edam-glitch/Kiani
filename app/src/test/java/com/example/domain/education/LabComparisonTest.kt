package com.example.domain.education

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LabComparisonTest {
    @Test fun acceptsOnlyTwoPlansChangingOneValidVariable() {
        assertEquals(LabComparison(listOf(1, 2, 2), listOf(1, 2, 3)),
            parse("""{"version":1,"model":"MOTION","a":[1,2,2],"b":[1,2,3]}"""))
    }

    @Test fun rejectsUntrustedFieldsAndNonIntegralIndices() {
        val malformed = listOf(
            """{"version":1,"version":1,"model":"MOTION","a":[1,2,1],"b":[1,2,2]}""",
            """{"version":1,"model":"MOTION","a":[1,2,1],"b":[1,2,1],"score":9}""",
            """{"version":1,"model":"MOTION","a":[1,2,1],"b":[1,2,4]}""",
            """{"version":1,"model":"MOTION","a":[1,2,1],"b":[2,2,2]}""",
            """{"version":1,"model":"MOTION","a":[1,2,1],"b":[1,2,2.0]}""",
            """{"version":1,"model":"WAVE","a":[1,2,1],"b":[1,2,2]}""",
            """{"version":1,"model":"MOTION","a":[1,2,1],"b":[1,2,2]} {}"""
        )
        malformed.forEach { assertNull(it, parse(it)) }
    }

    private fun parse(text: String) = LabComparison.parse(text, ScienceLab.MOTION)
}
