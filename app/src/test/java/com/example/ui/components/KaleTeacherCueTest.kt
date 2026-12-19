package com.example.ui.components

import com.example.domain.pedagogy.MathAnswer
import com.example.ui.pedagogy.profile.Guide
import com.example.ui.pedagogy.profile.canAnimate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class KaleTeacherCueTest {
    @Test fun stageCuesAreDeterministicAndUseExistingGuideClips() {
        assertEquals(Guide.WELCOME, kaleTeacherCue(0, null, false).guide)
        assertEquals(Guide.THINKING, kaleTeacherCue(1, null, false).guide)
        assertEquals(Guide.THINKING, kaleTeacherCue(1, MathAnswer.INVALID, false).guide)
        assertEquals(Guide.SUPPORT, kaleTeacherCue(1, MathAnswer.INCORRECT, false).guide)
        assertEquals(Guide.CELEBRATE, kaleTeacherCue(2, MathAnswer.CORRECT, false).guide)
        assertEquals(KaleTeacherCue.PAUSED, kaleTeacherCue(2, MathAnswer.CORRECT, true))
        assertEquals(KaleTeacherCue.FINISHED, kaleTeacherCue(3, null, false))
        for (cue in KaleTeacherCue.entries) {
            assertFalse(cue.guide.canAnimate(reduced = true, lightweight = false, systemMotion = true))
            assertFalse(cue.guide.canAnimate(reduced = false, lightweight = true, systemMotion = true))
            assertFalse(cue.guide.canAnimate(reduced = false, lightweight = false, systemMotion = false))
        }
    }
}
