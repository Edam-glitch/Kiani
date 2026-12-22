package com.example.ui.screens

/** Legacy positions are zero-based panels. Only the reading position is stored. */
internal data class ComicBookmark(val panel: Int, val question: Boolean) {
    companion object {
        const val CHALLENGE = -1

        fun restore(value: Any?, panelCount: Int): ComicBookmark {
            if (panelCount > 0 && value == CHALLENGE) return ComicBookmark(panelCount - 1, true)
            return ComicBookmark((value as? Int)?.takeIf { it in 0 until panelCount } ?: 0, false)
        }
    }
}
