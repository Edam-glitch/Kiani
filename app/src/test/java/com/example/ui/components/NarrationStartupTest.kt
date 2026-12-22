package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class NarrationStartupTest {
    private val timers = mutableListOf<Runnable>()
    private val events = mutableListOf<String>()
    private val startup = NarrationStartup(
        schedule = { timer, delay -> assertEquals(10_000L, delay); timers.add(timer) },
        remove = { timers.remove(it) }
    )
    private fun begin() = startup.begin({ events.add("timeout") }, { events.add("status:$it") })

    @Test fun pausedRequestCannotPlayOrExpireDuringRetry() {
        val old = begin()
        val stale = timers.single()
        startup.cancel()
        assertTrue(timers.isEmpty())
        val retry = begin()
        stale.run()
        old(0)
        assertTrue(events.isEmpty())
        retry(0)
        retry(-1)
        assertTrue(timers.isEmpty())
        assertEquals(listOf("status:0"), events)
    }

    @Test fun timeoutWinsAgainstLateSuccessOnlyOnce() {
        val callback = begin()
        val timeout = timers.removeAt(0)
        timeout.run()
        callback(0)
        timeout.run()
        assertEquals(listOf("timeout"), events)
    }

    @Test fun replacementDiscardsPreviousCallbackAndFailureCancelsTimer() {
        val old = begin()
        val current = begin()
        val timer = timers.single()
        old(0)
        current(-1)
        timer.run()
        assertTrue(timers.isEmpty())
        assertEquals(listOf("status:-1"), events)
    }
}
