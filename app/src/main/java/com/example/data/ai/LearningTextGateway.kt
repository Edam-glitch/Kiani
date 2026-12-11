package com.example.data.ai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** A transport does not own curriculum, validation, grades or account persistence. */
interface LearningTextGateway {
    data class Message(val role: String, val text: String)

    suspend fun complete(task: String, prompt: String, json: Boolean): String
    fun tutor(system: String, history: List<Message>, question: String): Flow<String>
}

/** Fail closed if no approved endpoint is configured. Local content remains independent. */
internal object UnavailableLearningGateway : LearningTextGateway {
    private const val MESSAGE = "La IA educativa aún no está habilitada. Puedes usar las actividades locales."
    override suspend fun complete(task: String, prompt: String, json: Boolean): String =
        throw IllegalStateException(MESSAGE)

    override fun tutor(system: String, history: List<LearningTextGateway.Message>, question: String): Flow<String> =
        flow { throw IllegalStateException(MESSAGE) }
}

/** A null transport is reserved for explicitly enabled private legacy testing. */
internal fun selectLearningGateway(
    endpoint: String,
    allowPrivateLegacy: Boolean,
    createGateway: (String) -> LearningTextGateway = ::KianiHttpsLearningGateway
): LearningTextGateway? = when {
    endpoint.isNotBlank() -> createGateway(endpoint)
    allowPrivateLegacy -> null
    else -> UnavailableLearningGateway
}
