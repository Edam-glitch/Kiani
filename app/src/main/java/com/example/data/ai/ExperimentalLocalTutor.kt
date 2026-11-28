package com.example.data.ai

import kotlinx.coroutines.flow.Flow

/** Optional debug-only local inference. Release builds supply no implementation. */
interface ExperimentalLocalTutor {
    fun shouldUseLocal(): Boolean
    fun answer(age: Long, subject: String?, history: List<LearningTextGateway.Message>, question: String): Flow<String>
}
