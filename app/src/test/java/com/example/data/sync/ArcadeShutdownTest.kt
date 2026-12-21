package com.example.data.sync

import java.io.RandomAccessFile
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ArcadeShutdownTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun profileCanReopenAfterNormalOrExceptionalShutdown() {
        val profile = folder.newFile("profile.lock")
        for (failure in listOf("none", "guard", "engine")) {
            RandomAccessFile(profile, "rw").use { file ->
                val lock = file.channel.lock()
                var destroyed = false
                val guard = AutoCloseable { if (failure == "guard") error("guard") }
                val result = runCatching {
                    shutdownArcade(lock, guard) {
                        assertTrue(lock.isValid)
                        destroyed = true
                        if (failure == "engine") error("engine")
                    }
                }
                assertTrue(destroyed)
                assertEquals(failure, result.exceptionOrNull()?.message ?: "none")
                assertFalse(lock.isValid)
                RandomAccessFile(profile, "rw").use { reopened ->
                    checkNotNull(reopened.channel.tryLock()).use { assertTrue(it.isValid) }
                }
            }
        }
    }
}
