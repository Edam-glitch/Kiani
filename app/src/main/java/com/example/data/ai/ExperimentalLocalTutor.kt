package com.example.data.ai

import kotlinx.coroutines.flow.Flow

/** Optional debug-only local inference. Release builds supply no implementation. */
interface ExperimentalLocalTutor {
    fun shouldUseLocal(): Boolean
    fun answer(age: Long, subject: String?, history: List<LearningTextGateway.Message>, question: String): Flow<String>
    fun lesson(age: Long, subject: String, question: String): Flow<String> =
        answer(age, subject, emptyList(), question)
}

internal data class LocalInferenceRun(
    val modelId: String,
    val tokens: Int,
    val loadMs: Long,
    val prefillMs: Long,
    val decodeMs: Long,
    val contextTokens: Int,
    val batchSize: Int,
    val threads: Int
)
