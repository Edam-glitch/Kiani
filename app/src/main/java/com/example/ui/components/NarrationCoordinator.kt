package com.example.ui.components

/** All requests and engine callbacks are serialized on Android's main thread. */
internal class NarrationCoordinator {
    private var active: (() -> Unit)? = null

    fun acquire(stop: () -> Unit) {
        val previous = active
        if (previous === stop) return
        active = stop
        previous?.invoke()
    }

    fun release(stop: () -> Unit) {
        if (active === stop) active = null
    }
}
