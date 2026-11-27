package com.example.data.resilience

import java.util.concurrent.ConcurrentHashMap

/**
 * Lock-free, thread-safe keyed gate preventing duplicate concurrent AI calls or Firestore mutations
 * (e.g., rapid double-taps on diagnostic answers, topic creation, purchases, or tutor sends).
 *
 * Uses [ConcurrentHashMap.newKeySet] rather than a suspending Mutex inside `finally`, so key
 * release is atomic, non-suspending, and guaranteed even when a coroutine is cancelled mid-flight.
 */
class RequestDeduplicator {
    private val inFlightKeys: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /**
     * Executes [block] only if [key] is not currently in flight.
     * Returns null if a duplicate request for the same [key] is already executing.
     * Always releases [key] in `finally` regardless of normal return, exception, or cancellation.
     */
    suspend fun <T> runExclusive(key: String, block: suspend () -> T): T? {
        if (!inFlightKeys.add(key)) return null
        return try {
            block()
        } finally {
            inFlightKeys.remove(key)
        }
    }

    fun isInFlight(key: String): Boolean = key in inFlightKeys

    fun activeKeyCount(): Int = inFlightKeys.size
}
