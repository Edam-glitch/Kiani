package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class H5pSingleChoiceImportTest {
    private val question = """{"question":"<p>¿Cuánto es 3 + 2?</p>","answers":[{"text":"4","correct":false},{"text":"<strong>5</strong>","correct":true}],"behaviour":{"type":"single","randomAnswers":false}}"""

    @Test fun parsesSupportedH5pContent() {
        val result = H5pSingleChoiceImport.parse("H5P.MultiChoice 1.16", question)
        assertEquals("¿Cuánto es 3 + 2?", result.prompt)
        assertEquals(listOf("4","5"), result.options)
        assertEquals("5", result.correctAnswer)
        assertFalse(result.randomize)
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesMultiAnswer() {
        H5pSingleChoiceImport.parse("H5P.MultiChoice 1.16", question.replace("false}", "true}"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesActiveHtml() {
        H5pSingleChoiceImport.parse("H5P.MultiChoice 1.16", question.replace("<p>", "<script>"))
    }
}
