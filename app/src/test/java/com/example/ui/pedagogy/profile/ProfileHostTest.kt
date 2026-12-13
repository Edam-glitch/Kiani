package com.example.ui.pedagogy.profile

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.domain.pedagogy.profile.*
import com.example.ui.theme.MentiTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-port-mdpi")
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileHostTest {
    @get:Rule val ui = createComposeRule()
    private lateinit var view: View
    private lateinit var back: OnBackPressedDispatcher
    private fun waitFor(tag: String) {
        ui.waitUntil(10000) { ui.onAllNodesWithTag(tag).fetchSemanticsNodes().size == 1 }
    }
    private fun click(tag: String) {
        waitFor(tag)
        ui.onNodeWithTag(tag).performScrollTo().performClick()
    }
    private fun activity(n: Int) {
        ui.waitUntil(10000) {
            ui.onAllNodesWithText("Actividad $n", useUnmergedTree = true).fetchSemanticsNodes().size == 1
        }
    }

    private fun capture(name: String) {
        val dir = System.getenv("KIANI_PROFILE_CAPTURES") ?: return
        val image = ui.runOnIdle {
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
        File(dir, "$name.png").outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        image.recycle()
    }

    @Test fun composeToRoomToConfirmedProfileAndBackAfterDiskReopen() {
        ProfileRoomFixture().use { fixture ->
            val results = mutableListOf<LearningProfileOutput>()
            var exits = 0
            val first = runBlocking { fixture.useOwner(exampleOwner) }
            val storage = fixture.store()
            assertEquals(ProfileDestination.P1_E1, runBlocking { storage.destination(first, enableNew = true) })
            var binding by mutableStateOf<Pair<ProfileLease, AsyncProfileStore>?>(first to storage)
            ui.setContent {
                val root = LocalView.current
                val dispatcher = requireNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
                SideEffect { view = root; back = dispatcher }
                MentiTheme {
                    binding?.let { (lease, store) ->
                        ProfileHost(lease, store, onExit = { exits++; binding = null },
                            reduceMotion = false, onResult = { results.add(it) })
                    }
                }
            }
            click("start")
            var checkpoint = ProfileCheckpoint(exampleOwner.grade)
            repeat(11) { step ->
                activity(step + 1)
                val prompt = requireNotNull(ProfileEngine.resume(checkpoint).next)
                val card = present(prompt, step)
                val choice = if (card.multiple) 0 else card.challenge().key
                if (step == 5) {
                    ui.onNodeWithTag("saved-steps").assertTextEquals("5 actividades guardadas")
                    capture("reto-room")
                    ui.runOnIdle { back.onBackPressed() }
                    click("resume")
                    activity(6)
                }
                click("option-${card.options.indexOfFirst { it.id == choice }}")
                if (card.multiple) ui.onNodeWithTag("selection-count").assertTextEquals("Una opción marcada")
                click("submit")
                checkpoint = ProfileEngine.submit(checkpoint, Response(step, prompt.id, listOf(choice)))
            }
            waitFor("finish")
            ui.runOnIdle { assertTrue(results.isEmpty()) }
            assertNull(runBlocking { storage.read(first).current })
            click("finish")
            waitFor("section-0")
            ui.waitUntil(5000) { results.size == 1 }
            capture("perfil-room")
            click("section-1")
            ui.runOnIdle { back.onBackPressed() }
            ui.onNodeWithTag("section-1").assertExists()
            ui.onAllNodesWithText("Resolviste un ejemplo", substring = true).assertCountEquals(0)
            ui.runOnIdle { assertEquals(0, exits) }
            click("exit")
            ui.waitForIdle()
            assertEquals(1, exits)
            assertEquals(7, results.single().demonstrated.size)
            fixture.reopen()
            val next = runBlocking { fixture.useOwner(exampleOwner) }
            val reopened = fixture.store()
            assertEquals(CheckpointCodec.encode(checkpoint), runBlocking { reopened.read(next).current!!.checkpoint })
            ui.runOnIdle { binding = next to reopened }
            waitFor("repeat")
            ui.waitUntil(5000) { results.size == 2 }
            assertEquals(results.first().evidence, results.last().evidence)
            click("repeat")
            activity(1)
            click("skip")
            activity(2)
            click("pause")
            click("exit")
            ui.waitForIdle()
            fixture.reopen()
            val last = runBlocking { fixture.useOwner(exampleOwner) }
            ui.runOnIdle { binding = last to fixture.store() }
            click("resume")
            activity(2)
            click("pause")
            click("cancel")
            click("discard")
            waitFor("repeat")
            assertEquals(CheckpointCodec.encode(checkpoint), runBlocking { fixture.store().read(last).current!!.checkpoint })
            click("exit")
            ui.waitForIdle()
            assertEquals(3, exits)
        }
    }

    @Test @Config(qualifiers = "w760dp-h360dp-land-mdpi")
    fun twelveActivitiesInLandscapePreserveMixedEvidenceAndOmissions() {
        ProfileRoomFixture().use { fixture ->
            val lease = runBlocking { fixture.useOwner(exampleOwner) }
            val store = fixture.store()
            val results = mutableListOf<LearningProfileOutput>()
            ui.setContent { MentiTheme { ProfileHost(lease, store, {}, onResult = { results.add(it) }) } }
            click("start")
            var checkpoint = ProfileCheckpoint(exampleOwner.grade)
            repeat(12) { step ->
                activity(step + 1)
                val prompt = requireNotNull(ProfileEngine.resume(checkpoint).next)
                val card = present(prompt, step)
                val choices = when (step) {
                    1 -> listOf((card.challenge().key + 1) % 4)
                    11 -> listOf(card.challenge().key)
                    else -> emptyList()
                }
                if (choices.isEmpty()) click("skip") else {
                    if (step == 11) {
                        ui.onNodeWithTag("saved-steps").assertTextEquals("11 actividades guardadas")
                        ui.onNodeWithTag("explanation").assertDoesNotExist()
                    }
                    click("option-${card.options.indexOfFirst { it.id == choices.single() }}")
                    click("submit")
                }
                checkpoint = ProfileEngine.submit(checkpoint, Response(step, prompt.id, choices))
            }
            click("finish")
            waitFor("section-2")
            ui.waitUntil(5000) { results.isNotEmpty() }
            val profile = results.single()
            assertEquals(Signal.MIXED, profile.signals[Skill.READING])
            assertEquals(6, profile.signals.values.count { it == Signal.UNSEEN })
            assertEquals(2, profile.evidence.size)
            click("practice")
            ui.onNodeWithTag("explanation").performScrollTo().assertIsDisplayed()
            click("exit")
            ui.waitForIdle()
            fixture.reopen()
            val owner = runBlocking { fixture.useOwner(exampleOwner) }
            assertEquals(CheckpointCodec.encode(checkpoint), runBlocking { fixture.store().read(owner).current!!.checkpoint })
        }
    }

    @Test @Config(qualifiers = "w320dp-h568dp-port-mdpi")
    fun changingLeaseRemovesPreviousSelectionAndStopsNarration() {
        ProfileRoomFixture().use { fixture ->
            val store = fixture.store()
            var lease by mutableStateOf(runBlocking { fixture.useOwner(exampleOwner) })
            var playing = false
            val reader = object : ActivityReader {
                override fun speak(text: String) { playing = true }
                override fun stop() { playing = false }
            }
            ui.setContent { MentiTheme { ProfileHost(lease, store, {}, reader = reader) } }
            click("start")
            click("option-2")
            click("read")
            ui.runOnIdle { assertTrue(playing) }
            val replacement = runBlocking { fixture.useOwner(otherOwner) }
            ui.runOnIdle { lease = replacement }
            waitFor("start")
            ui.runOnIdle { assertFalse(playing) }
            ui.onNodeWithTag("prompt").assertDoesNotExist()
            click("start")
            activity(1)
            ui.onNodeWithTag("option-2").assertIsOff()
            click("pause")
            click("exit")
            ui.waitForIdle()
        }
    }

    @Test fun motionIsOptionalAndNeverSignalsCorrectnessOrLoopsOnQuestions() {
        for (guide in Guide.entries) {
            assertFalse(guide.canAnimate(true, false, true))
            assertFalse(guide.canAnimate(false, true, true))
            assertFalse(guide.canAnimate(false, false, false))
            assertEquals(guide in setOf(Guide.WELCOME, Guide.REST, Guide.CELEBRATE),
                guide.canAnimate(false, false, true))
        }
    }
}
