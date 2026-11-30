package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test

class LocalLessonFormatPolicyTest {
    private val all = setOf("concept","example","recall","simulation","reading","debate","visual","comic")
    @Test fun evidenceOverridesPreference() {
        assertEquals("recall",LocalLessonFormatPolicy.choose(all,"experiencial","multisensorial","recall"))
        assertEquals("example",LocalLessonFormatPolicy.choose(all,"reflexivo","activo","example"))
    }
    @Test fun strategiesRespectAvailableFormatsAndPrimaryOrder() {
        assertEquals("debate",LocalLessonFormatPolicy.choose(all,"reflexivo","activo",null))
        assertEquals("simulation",LocalLessonFormatPolicy.choose(all,"activo","reflexivo",null))
        assertEquals("visual",LocalLessonFormatPolicy.choose(all-"simulation","activo","observacional",null))
        assertEquals("example",LocalLessonFormatPolicy.choose(setOf("concept","example"),"experiencial",null,"recall"))
        assertEquals("concept",LocalLessonFormatPolicy.choose(setOf("concept"),null,null,null))
    }
    @Test fun exhaustiveAvailableSubsetsAlwaysReturnAnAvailableFormat() {
        val formats = (all-"concept").sorted()
        val strategies = listOf(null,"experiencial","significativo","descubrimiento","problemas","observacional","reflexivo","activo","multisensorial")
        for (mask in 0 until (1 shl formats.size)) {
            val available = setOf("concept") + formats.filterIndexed { i,_ -> mask and (1 shl i) != 0 }
            for (primary in strategies) for (secondary in strategies) {
                val result = LocalLessonFormatPolicy.choose(available,primary,secondary,"recall")
                assertTrue(result in available)
                if ("recall" in available) assertEquals("recall",result)
            }
        }
    }
}
