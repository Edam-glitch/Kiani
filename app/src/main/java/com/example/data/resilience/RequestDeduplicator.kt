package com.example.data.resilience

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Thread-safe keyed gate preventing duplicate concurrent AI calls or Firestore mutations
 * (e.g., rapid double-taps on diagnostic answers, topic creation, purchases, or tutor sends).
 */
class RequestDeduplicator {
    private val mapMutex = Mutex()
    private val inFlightKeys = mutableSetOf<String>()

    /**
     * Executes [block] only if [key] is not currently in flight.
     * Returns null if a duplicate request for the same [key] is already executing.
     */
    suspend fun <T> runExclusive(key: String, block: suspend () -> T): T? {
        val acquired = mapMutex.withLock {
            inFlightKeys.add(key)
        }
        if (!acquired) return null
        return try {
            block()
        } finally {
            mapMutex.withLock {
                inFlightKeys.remove(key)
            }
        }
    }

    suspend fun isInFlight(key: String): Boolean = mapMutex.withLock { key in inFlightKeys }
}
