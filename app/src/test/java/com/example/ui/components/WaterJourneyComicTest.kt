package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class WaterJourneyComicTest {
    @Test fun episodeHasThreeOrderedIllustratedPanelsAndOneValidAnswer() {
        val episode = WaterJourneyComic.content
        assertEquals(MangaPhase.LEARN_THEN_QUESTION, episode.phase)
        assertEquals(listOf(1,2,3), episode.panels.map { it.number })
        assertEquals(3, episode.panels.map { it.imageKey }.filterNotNull().distinct().size)
        assertTrue(episode.panels.all { it.sceneDescription.isNotBlank() && it.dialogues.isNotEmpty() })
        assertEquals(1, episode.options.count { it.id == WaterJourneyComic.correctId })
        assertFalse(episode.isPreference)
    }
}
