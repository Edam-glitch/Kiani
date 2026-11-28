package com.example.data.preferences

import com.example.ui.components.OfflineLearningLibrary

/** Shared recommendation for the class list, tutor and Mochi. No grades or model inference. */
internal object LocalStudyPlan {
    fun next(progress: GuestProgress, day: Int = LocalDailyKoins.today()): OfflineLearningLibrary.Card? {
        val cards = OfflineLearningLibrary.cards
        val due = cards.filter { card ->
            val count = OfflineLearningLibrary.open(card.id)?.questions?.size ?: 0
            card.id in progress.completed && (progress.lessonEvidence[card.id]?.needsReview(day,count) ?: true)
        }.sortedWith(compareBy<OfflineLearningLibrary.Card> { progress.lessonEvidence[it.id]?.lastDay ?: -1 }
            .thenBy { it.id })
        // Alternate with new material once a due lesson was already practiced today.
        return due.firstOrNull { progress.lessonEvidence[it.id]?.lastDay != day }
            ?: cards.firstOrNull { it.id !in progress.completed }
            ?: due.firstOrNull()
    }

    fun tutorAnswer(progress: GuestProgress, question: String): String? {
        val clean = java.text.Normalizer.normalize(question.lowercase(java.util.Locale.ROOT),java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"),"").replace(Regex("[^\\p{L}\\p{N}]+")," ").trim()
        if (clean !in setOf("que estudio hoy","que me recomiendas estudiar","que clase sigue","que debo repasar","recomiendame una clase")) return null
        val card = next(progress) ?: return "Por ahora no tienes repasos pendientes. Puedes explorar una ruta de la biblioteca o repetir una clase por interés."
        val review = card.id in progress.completed
        return "**${if (review) "Repaso recomendado" else "Siguiente clase"}: ${card.title}**\n\n${card.summary}\n\n" +
            (if (review) "Intenta recordar la idea y resolver los retos sin consultar la explicación primero." else "Lee el concepto, revisa el ejemplo y practica a tu ritmo.") +
            "\n\nAbre Aprender para encontrar esta clase. La recomendación usa únicamente tu progreso local."
    }
}
