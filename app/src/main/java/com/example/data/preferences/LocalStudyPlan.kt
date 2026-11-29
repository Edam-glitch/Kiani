package com.example.data.preferences

import com.example.ui.components.OfflineLearningLibrary

/** Shared recommendation for the class list, tutor and Mochi. No grades or model inference. */
internal object LocalStudyPlan {
    enum class ReviewKind { NEW, NO_EVIDENCE, GUIDED, INCOMPLETE, SPACED, CURRENT }

    fun status(progress: GuestProgress, card: OfflineLearningLibrary.Card, day: Int): ReviewKind {
        if (card.id !in progress.completed) return ReviewKind.NEW
        val evidence = progress.lessonEvidence[card.id] ?: return ReviewKind.NO_EVIDENCE
        val count = OfflineLearningLibrary.open(card.id)?.questions?.size ?: return ReviewKind.NO_EVIDENCE
        return when {
            evidence.lastCorrect < evidence.lastTotal -> ReviewKind.INCOMPLETE
            evidence.lastAssisted -> ReviewKind.GUIDED
            evidence.bestIndependent < count -> ReviewKind.INCOMPLETE
            evidence.needsReview(day, count) -> ReviewKind.SPACED
            else -> ReviewKind.CURRENT
        }
    }

    private fun priority(kind: ReviewKind): Int = when (kind) {
        ReviewKind.INCOMPLETE -> 0
        ReviewKind.GUIDED -> 1
        ReviewKind.NO_EVIDENCE -> 2
        ReviewKind.SPACED -> 3
        else -> 4
    }

    fun due(progress: GuestProgress, day: Int): List<OfflineLearningLibrary.Card> =
        OfflineLearningLibrary.cards.filter { status(progress, it, day) !in setOf(ReviewKind.NEW, ReviewKind.CURRENT) }
            .sortedWith(compareBy<OfflineLearningLibrary.Card> { priority(status(progress, it, day)) }
                .thenBy { progress.lessonEvidence[it.id]?.lastDay ?: -1 }
                .thenBy { it.id })

    fun nextReview(progress: GuestProgress, day: Int): OfflineLearningLibrary.Card? {
        val pending = due(progress, day)
        return pending.firstOrNull { progress.lessonEvidence[it.id]?.lastDay != day } ?: pending.firstOrNull()
    }

    fun reason(progress: GuestProgress, card: OfflineLearningLibrary.Card, day: Int): String =
        when (status(progress, card, day)) {
            ReviewKind.NEW -> card.summary
            ReviewKind.NO_EVIDENCE -> "Ya viste esta clase. Practica para registrar cómo vas."
            ReviewKind.GUIDED -> "Ya practicaste con apoyo. Intenta un reto independiente cuando quieras."
            ReviewKind.INCOMPLETE -> "Repasa el ejemplo y vuelve a intentar las preguntas que te costaron."
            ReviewKind.SPACED -> "Han pasado varios días. Intenta recuperar lo aprendido antes de leer."
            ReviewKind.CURRENT -> "Práctica reciente sin apoyo. Puedes repetirla si te interesa."
        }

    fun suggestedFormat(progress: GuestProgress, id: String, day: Int): String? {
        val card = OfflineLearningLibrary.cards.firstOrNull { it.id == id } ?: return null
        return when (status(progress, card, day)) {
            ReviewKind.NO_EVIDENCE, ReviewKind.SPACED -> "recall"
            ReviewKind.GUIDED, ReviewKind.INCOMPLETE -> "example"
            else -> null
        }
    }

    fun next(progress: GuestProgress, day: Int = LocalDailyKoins.today()): OfflineLearningLibrary.Card? {
        val due = due(progress, day)
        // Alternate with new material once a due lesson was already practiced today.
        return due.firstOrNull { progress.lessonEvidence[it.id]?.lastDay != day }
            ?: OfflineLearningLibrary.cards.firstOrNull { it.id !in progress.completed }
            ?: due.firstOrNull()
    }

    fun tutorAnswer(progress: GuestProgress, question: String, day: Int = LocalDailyKoins.today()): String? {
        val clean = java.text.Normalizer.normalize(question.lowercase(java.util.Locale.ROOT),java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"),"").replace(Regex("[^\\p{L}\\p{N}]+")," ").trim()
        if (clean !in setOf("que estudio hoy","que me recomiendas estudiar","que clase sigue","que debo repasar","recomiendame una clase")) return null
        val reviewOnly = clean == "que debo repasar"
        val card = (if (reviewOnly) nextReview(progress, day) else next(progress, day))
            ?: return "Por ahora no tienes repasos pendientes. Puedes explorar una ruta de la biblioteca o repetir una clase por interés."
        val review = card.id in progress.completed
        return "**${if (review) "Repaso recomendado" else "Siguiente clase"}: ${card.title}**\n\n${card.summary}\n\n" +
            reason(progress, card, day) +
            "\n\nAbre Aprender para encontrar esta clase. La recomendación usa únicamente tu progreso local."
    }
}
