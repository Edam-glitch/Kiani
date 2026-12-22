package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class NarrationCoordinatorTest {
    private val coordinator = NarrationCoordinator()

    @Test fun previousControlStopsBeforeNextOnePlaysAndCannotReleaseItsSuccessor() {
        val events = mutableListOf<String>()
        fun control(name: String): () -> Unit {
            lateinit var stop: () -> Unit
            stop = {
                events.add("stop $name")
                coordinator.release(stop)
            }
            return stop
        }
        val first = control("first")
        val second = control("second")
        coordinator.acquire(first)
        coordinator.acquire(second)
        events.add("play second")
        coordinator.release(first)
        coordinator.acquire(second)
        coordinator.acquire(control("third"))
        assertEquals(listOf("stop first", "play second", "stop second"), events)
    }

    @Test fun completedControlIsNotStoppedAgain() {
        val finished: () -> Unit = { fail("Completed narration was interrupted") }
        coordinator.acquire(finished)
        coordinator.release(finished)
        coordinator.acquire {}
    }

    @Test fun switchingDuringInitializationRejectsLateVoiceAndTimeout() {
        lateinit var timeout: Runnable
        val startup = NarrationStartup({ task, _ -> timeout = task }, {})
        coordinator.acquire(startup::cancel)
        val callback = startup.begin({ fail("stale timeout") }, { fail("stale voice") })
        var playing = true
        coordinator.acquire { playing = false }
        callback(0)
        timeout.run()
        assertTrue(playing)
    }
}
