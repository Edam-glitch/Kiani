package com.example.data.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArcadeSaveBridgeTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun isolatesEverySupportedGameByProfile() {
        val directory = temporaryFolder.newFolder("arcade")
        val bridge = ArcadeSaveBridge(directory)
        val owner = "student-a"
        val otherOwner = "student-b"
        val saves = ArcadeSaveBridge.games.associateWith { game ->
            """{"game":"$game","progress":1}"""
        }

        bridge.materialize(owner, saves, emptyMap())

        assertEquals(ArcadeSaveBridge.games, bridge.read(owner).keys)
        assertEquals(saves, bridge.read(owner))
        assertTrue(bridge.read(otherOwner).isEmpty())
        assertTrue(directory.listFiles().orEmpty().none { otherOwner in it.name })
    }

    @Test
    fun rejectsDivergenceAndPreservesPreviousSaveOnExpectedUpdate() {
        val directory = temporaryFolder.newFolder("arcade")
        val bridge = ArcadeSaveBridge(directory)
        val owner = "student-a"
        val original = """{"progress":1}"""
        val updated = """{"progress":2}"""

        bridge.materialize(owner, mapOf("obby" to original), emptyMap())

        try {
            bridge.materialize(owner, mapOf("obby" to updated), emptyMap())
            fail("A divergent save must not be overwritten")
        } catch (_: SyncConflict) {
            assertEquals(original, bridge.read(owner).getValue("obby"))
        }

        bridge.materialize(
            owner,
            mapOf("obby" to updated),
            mapOf("obby" to original),
        )

        assertEquals(updated, bridge.read(owner).getValue("obby"))
        val backups = directory.listFiles().orEmpty().filter { it.name.endsWith(".backup") }
        assertEquals(1, backups.size)
        assertEquals(original, backups.single().readText())
    }

    @Test
    fun rejectsInvalidRecordsAndConcurrentWriters() {
        val directory = temporaryFolder.newFolder("arcade")
        val bridge = ArcadeSaveBridge(directory)

        try {
            ArcadeSaveBridge.validRecord("unknown", "{}")
            fail("Unknown games must be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
        try {
            ArcadeSaveBridge.validRecord("obby", "{broken")
            fail("Malformed JSON must be rejected")
        } catch (_: Exception) {
            // Expected.
        }

        val first = bridge.locked("student-a")
        try {
            try {
                bridge.locked("student-a").close()
                fail("A second writer for the same profile must be rejected")
            } catch (_: SyncConflict) {
                // Expected.
            }
        } finally {
            first.close()
        }

        bridge.locked("student-a").close()
    }
}
