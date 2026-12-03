package com.example.data.ai

/** A transport does not own curriculum, validation, grades or account persistence. */
interface LearningTextGateway {
    suspend fun complete(task: String, prompt: String): String
}
