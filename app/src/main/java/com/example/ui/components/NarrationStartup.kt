package com.example.ui.components

/** Only the current initialization may complete, even after cancellation and retry. */
internal class NarrationStartup(
    private val schedule: (Runnable, Long) -> Unit,
    private val remove: (Runnable) -> Unit
) {
    private var pending: Runnable? = null

    fun begin(onTimeout: () -> Unit, complete: (Int) -> Unit): (Int) -> Unit {
        cancel()
        val timer = object : Runnable {
            override fun run() {
                if (pending !== this) return
                pending = null
                onTimeout()
            }
        }
        pending = timer
        schedule(timer, 10_000L)
        return { status ->
            if (pending === timer) {
                cancel()
                complete(status)
            }
        }
    }

    fun cancel() {
        val timer = pending ?: return
        pending = null
        remove(timer)
    }
}
