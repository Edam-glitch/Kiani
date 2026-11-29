package com.example

import com.example.ui.components.OfflineLearningLibrary
import org.junit.Assert.*
import org.junit.Test

class OfflineLessonSearchTest {
    @Test fun accentInsensitiveAndTitleFirst() {
        val library = OfflineLearningLibrary
        assertEquals("fractions", library.searchCards("FRACCIONES equivalentes").first().id)
        assertEquals(library.searchCards("matemáticas"), library.searchCards("matematicas"))
        assertTrue(library.searchCards("energia ecosistema").any { it.id == "ecosystem" })
    }

    @Test fun respectsCandidateFilterAndNeverInventsLessons() {
        val library = OfflineLearningLibrary
        val candidates = library.cards.filterNot { it.id == "fractions" }
        assertTrue(library.searchCards("fracciones equivalentes", candidates).isEmpty())
        assertEquals(candidates, library.searchCards("  ", candidates))
        assertTrue(library.searchCards("zzzztema inexistente").isEmpty())
        assertTrue(library.searchCards("agua").all { it in library.cards })
    }
}
