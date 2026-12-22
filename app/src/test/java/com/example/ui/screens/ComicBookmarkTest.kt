package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class ComicBookmarkTest {
    @Test fun oldPositionsAndChallengeRemainDistinct() {
        for (i in 0..2) assertEquals(ComicBookmark(i, false), ComicBookmark.restore(i, 3))
        assertEquals(ComicBookmark(2, true), ComicBookmark.restore(ComicBookmark.CHALLENGE, 3))
    }

    @Test fun stalePositionsCannotSkipTheStory() {
        for (value in listOf(null, false, "2", 3, -2, Long.MAX_VALUE)) {
            assertEquals(ComicBookmark(0, false), ComicBookmark.restore(value, 3))
        }
        assertEquals(ComicBookmark(0, false), ComicBookmark.restore(ComicBookmark.CHALLENGE, 0))
    }
}
