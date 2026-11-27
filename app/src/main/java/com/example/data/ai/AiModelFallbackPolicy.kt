package com.example.data.ai

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiModelFallback"

/**
 * Verified Firebase AI Logic model identifiers (no Blaze billing required).
 * - PRIMARY: gemini-3.8-flash (frontier general-use reasoning & structured JSON)
 * - FALLBACK_LITE: gemini-3.5-flash-lite (ultra-fast high-volume workhorse & automatic fallback)
 */
object GeminiModelRegistry {
    const val PRIMARY_FLASH = "gemini-3.8-flash"
    const val FAST_LITE = "gemini-3.5-flash-lite"
}

/**
 * Executes Firebase AI Logic calls with automatic fallback to an alternate compatible Gemini model
 * on transient errors, unavailability (503/429), malformed responses, or timeouts,
 * while strictly preserving cooperative coroutine cancellation.
 */
object AiModelFallbackPolicy {

    suspend fun <T> executeWithFallback(
        operationName: String,
        primaryModel: String = GeminiModelRegistry.PRIMARY_FLASH,
        fallbackModel: String = GeminiModelRegistry.FAST_LITE,
        timeoutMs: Long = 60_000L,
        invoke: suspend (modelName: String) -> T
    ): T {
        val primaryError: Throwable = try {
            return withTimeout(timeoutMs) {
                invoke(primaryModel)
            }
        } catch (timeout: TimeoutCancellationException) {
            logFallbackWarning(operationName, primaryModel, fallbackModel, timeout)
            timeout
        } catch (cancelled: CancellationException) {
            // Genuine coroutine cancellation must NEVER be swallowed or retried
            throw cancelled
        } catch (err: Exception) {
            logFallbackWarning(operationName, primaryModel, fallbackModel, err)
            err
        }

        if (fallbackModel == primaryModel) {
            throw primaryError
        }

        return try {
            withTimeout(timeoutMs) {
                invoke(fallbackModel)
            }
        } catch (timeout: TimeoutCancellationException) {
            logFallbackFailure(operationName, fallbackModel, timeout)
            throw timeout
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (fallbackErr: Exception) {
            logFallbackFailure(operationName, fallbackModel, fallbackErr)
            throw fallbackErr
        }
    }

    /**
     * Streams tokens from [primaryModel] and transparently falls back to [fallbackModel]
     * if the primary stream fails BEFORE emitting any text chunks.
     */
    fun streamWithFallback(
        operationName: String,
        primaryModel: String = GeminiModelRegistry.PRIMARY_FLASH,
        fallbackModel: String = GeminiModelRegistry.FAST_LITE,
        timeoutMs: Long = 60_000L,
        openStream: (modelName: String) -> Flow<String>
    ): Flow<String> = flow {
        var emittedAny = false
        val primaryFailure: Throwable? = try {
            withTimeout(timeoutMs) {
                openStream(primaryModel).collect { chunk ->
                    if (chunk.isNotEmpty()) {
                        emittedAny = true
                        emit(chunk)
                    }
                }
            }
            null
        } catch (timeout: TimeoutCancellationException) {
            if (emittedAny) throw timeout
            logFallbackWarning(operationName, primaryModel, fallbackModel, timeout)
            timeout
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (err: Exception) {
            if (emittedAny) throw err
            logFallbackWarning(operationName, primaryModel, fallbackModel, err)
            err
        }

        if (primaryFailure != null) {
            if (fallbackModel == primaryModel) throw primaryFailure
            withTimeout(timeoutMs) {
                openStream(fallbackModel).collect { chunk ->
                    if (chunk.isNotEmpty()) {
                        emit(chunk)
                    }
                }
            }
        }
    }

    private fun logFallbackWarning(op: String, primary: String, fallback: String, err: Throwable) {
        runCatching {
            Log.w(TAG, "[$op] Primary model '$primary' failed (${err.javaClass.simpleName}); retrying with fallback '$fallback'", err)
        }
    }

    private fun logFallbackFailure(op: String, fallback: String, err: Throwable) {
        runCatching {
            Log.e(TAG, "[$op] Fallback model '$fallback' also failed", err)
        }
    }
}
