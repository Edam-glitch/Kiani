package com.example.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MochiSampleAudioCacheTest {
    @Test
    fun acceptsOggCapturePattern() {
        assertTrue(MochiSampleAudio.hasOggHeader(byteArrayOf(0x4f, 0x67, 0x67, 0x53, 0, 2).inputStream()))
    }

    @Test
    fun rejectsEmptyTruncatedAndNonOggFiles() {
        assertFalse(MochiSampleAudio.hasOggHeader(byteArrayOf().inputStream()))
        assertFalse(MochiSampleAudio.hasOggHeader(byteArrayOf(0x4f, 0x67, 0x67).inputStream()))
        assertFalse(MochiSampleAudio.hasOggHeader("<html>".byteInputStream()))
        assertFalse(MochiSampleAudio.hasOggHeader("oggS".byteInputStream()))
    }
}
