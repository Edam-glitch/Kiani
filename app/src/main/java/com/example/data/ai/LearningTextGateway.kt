package com.example.data.ai

import kotlinx.coroutines.flow.Flow

/** A transport does not own curriculum, validation, grades or account persistence. */
interface LearningTextGateway {
    data class Message(val role: String, val text: String)

    suspend fun complete(task: String, prompt: String, json: Boolean): String
    fun tutor(system: String, history: List<Message>, question: String): Flow<String>
}
