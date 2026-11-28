package com.example.data.ai

import com.example.data.preferences.GuestTutorTurn
import com.example.data.security.PrivacySanitizer
import kotlinx.coroutines.flow.single

/** No remote gateway dependency: exact local tools first, optional V4 inference only in private adult tests. */
internal class GuestTutorRouter(private val experimental: ExperimentalLocalTutor?) {
    suspend fun answer(age: Int?, history: List<GuestTutorTurn>, rawQuestion: String, preferredApproach: String? = null): String {
        val question = PrivacySanitizer.redactPersonalData(rawQuestion)
        require(question.isNotBlank() && question.length <= 512)
        LocalTutorAnswers.answer(question)?.let { return it }
        LocalTutorConversation.answer(question,history.map { it.question },preferredApproach)?.let { return it }
        if (age == null || age < 18 || experimental?.shouldUseLocal() != true) {
            return "Todavía no tengo una respuesta local para esta consulta. Prueba un concepto concreto o consulta la biblioteca. No se enviará a internet."
        }
        val model = requireNotNull(experimental)
        val context = history.takeLast(4).flatMap { turn ->
            listOf(
                LearningTextGateway.Message("user", PrivacySanitizer.redactPersonalData(turn.question)),
                LearningTextGateway.Message("assistant", PrivacySanitizer.redactPersonalData(turn.answer))
            )
        }
        val reply = PrivacySanitizer.redactPersonalData(model.answer(age.toLong(), null, context, question).single())
        require(reply.isNotBlank())
        return ("**IA local experimental · verifica la información.**\n\n" + reply).take(GuestTutorTurn.MAX_ANSWER)
    }
}
