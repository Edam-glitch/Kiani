package com.example.data.sync

/** Keep exclusive access until the engine has finished flushing its saves. */
internal fun shutdownArcade(
    saveLock: AutoCloseable?,
    networkGuard: AutoCloseable?,
    destroyEngine: () -> Unit
) {
    saveLock.use {
        try {
            networkGuard?.close()
        } finally {
            destroyEngine()
        }
    }
}
