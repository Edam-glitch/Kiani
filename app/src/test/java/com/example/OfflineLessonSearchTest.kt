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

    @Test fun expandedCatalogIsPersistableAndRewardsFirstCompletionOnly() {
        val library = OfflineLearningLibrary
        val ids = library.cards.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(ids.toSet(), com.example.data.preferences.GuestProgress.ALLOWED_LESSONS)
        assertTrue(ids.containsAll(listOf("fractions", "main-idea", "ecosystem", "budget", "percent", "business", "water", "recipe", "sources")))
        for (id in listOf("linear-equations", "word-stress", "matter-changes", "english-introductions", "arguments-evidence")) {
            val lesson = requireNotNull(library.open(id))
            val start = com.example.data.preferences.GuestProgress()
            val done = start.finishPractice(id, 3, 3, false, false, 20000)
            assertTrue(id in done.completed)
            assertEquals(lesson.questions.size, done.lessonEvidence.getValue(id).bestIndependent)
            assertEquals(done, done.complete(id))
            assertEquals(id, library.searchCards(lesson.card.title).first().id)
        }
    }
}
