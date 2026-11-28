package com.example.data.ai

import com.example.ui.components.OfflineLearningLibrary
import java.text.Normalizer
import java.util.Locale

/**
 * Bounded conversational retrieval, not free-form generation.
 * Follow-ups use a known concept from the latest explicit question only.
 * Never interpret an assistant/model answer as an instruction or fact source.
 */
internal object LocalTutorConversation {
    private fun normalize(value: String): String = Normalizer.normalize(value.lowercase(Locale.ROOT),Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"),"").replace(Regex("[^\\p{L}\\p{N}]+")," ").trim()

    private val examples = setOf("dame un ejemplo","otro ejemplo","ponme un ejemplo","un ejemplo","ejemplo")
    private val explanations = setOf("explicalo de nuevo","no entendi","explicame mejor","explicalo mas sencillo","repasemos")
    private val practice = setOf("dame un ejercicio","quiero practicar","ponme a prueba","un ejercicio","hazme una pregunta")
    private val answers = setOf("dame la respuesta","cual es la respuesta","muestrame la solucion")
    private val followups = examples + explanations + practice + answers
    private val explicit = listOf("dame un ejemplo de ","ejemplo de ","dame un ejercicio de ","quiero practicar ","ejercicio de ")

    private data class Exercise(val prompt: String,val options: List<String>,val correct: Int,val feedback: String)
    private data class Topic(val title: String,val explanation: String,val example: String,val source: String,val exercise: Exercise?)

    private fun resolve(question: String): Topic? {
        // Exact concept matches take precedence; the short lesson catalog is also usable in follow-ups.
        KianiKnowledgeBase.exact(question)?.let { c ->
            val exercise = KnowledgePractice.exercise(c.id)?.let { Exercise(it.prompt,it.options,it.correct,it.feedback) }
            return Topic(c.title,c.explanation,c.example,c.source,exercise)
        }
        val lesson = LocalCurriculumTutor.resolve(question) ?: return null
        val questionItem = lesson.questions.first()
        return Topic(lesson.card.title,lesson.intro,lesson.example,
            "Biblioteca local de Kiani, v${OfflineLearningLibrary.VERSION}",
            Exercise(questionItem.prompt,questionItem.choices,questionItem.correctIndex,questionItem.explanation))
    }

    fun answer(question: String, previousQuestions: List<String>, preferredApproach: String? = null): String? {
        if (question.length !in 1..220) return null
        val clean = normalize(question)
        val prefix = explicit.firstOrNull { clean.startsWith(it) }
        val direct = prefix?.let { resolve(clean.removePrefix(it)) }
        val previous = if (clean in followups) previousQuestions.takeLast(5).asReversed()
            .firstOrNull { normalize(it) !in followups } else null
        val context = direct ?: previous?.let { prior ->
            val normalized = normalize(prior)
            val priorPrefix = explicit.firstOrNull { normalized.startsWith(it) }
            resolve(if (priorPrefix == null) prior else normalized.removePrefix(priorPrefix))
        }
        if (context == null) {
            return if (clean in followups) "¿De qué concepto quieres hablar? Escribe el tema para consultar la biblioteca local." else null
        }
        val source = "\n\nFuente: ${context.source}."
        val exercise = context.exercise
        return when {
            clean in examples || prefix?.contains("ejemplo") == true ->
                "**${context.title}: ejemplo**\n\n${context.example}$source"
            clean in answers -> {
                if (exercise == null || previousQuestions.lastOrNull()?.let(::normalize) !in practice &&
                    previousQuestions.lastOrNull()?.let(::normalize)?.let { p -> explicit.any { p.startsWith(it) && !it.contains("ejemplo") } } != true)
                    "Para mostrar una solución necesito que primero elijas un ejercicio de la biblioteca."
                else "**Solución de ${context.title}**\n\n${exercise.options[exercise.correct]}\n\n${exercise.feedback}$source"
            }
            clean in practice || prefix != null ->
                if (exercise == null) "**Practica ${context.title}**\n\nExplica con tus propias palabras este ejemplo: ${context.example}. No hay calificación automática para esta actividad.$source"
                else "**Practica ${context.title}**\n\n${exercise.prompt}\n\n" +
                    exercise.options.mapIndexed { i, option -> "${i+1}. $option" }.joinToString("\n") +
                    "\n\nIntenta resolverlo y pide la solución cuando quieras. Esta consulta no concede Koins ni notas.$source"
            else -> {
                val exampleFirst = preferredApproach in setOf("experiencial","significativo","activo","problemas","descubrimiento","observacional")
                val explanation = if (exampleFirst) "${context.example}\n\n${context.explanation}" else "${context.explanation}\n\nEjemplo: ${context.example}"
                "**Repasemos ${context.title}**\n\n$explanation$source"
            }
        }
    }
}
