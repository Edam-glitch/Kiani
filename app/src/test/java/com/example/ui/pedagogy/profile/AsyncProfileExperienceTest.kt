package com.example.ui.pedagogy.profile

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.ui.theme.MentiTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h568dp-port-mdpi")
class AsyncProfileExperienceTest {
    // The session can publish a page before Compose commits its semantics.
    private fun awaitScreen(node: SemanticsMatcher, ready: () -> Boolean) {
        ui.waitUntil(5000) {
            ready() && ui.onAllNodes(node).fetchSemanticsNodes().size == 1
        }
    }

    @get:Rule val ui = createComposeRule()

    private fun click(tag: String) = ui.onNodeWithTag(tag).performScrollTo().performClick()

    @Test fun controlsStayHiddenUntilCommitAndExitInvalidatesLateDelivery() {
        val store = SimulatedProfileStore()
        val read = OperationGate().also { store.beforeRead = it }
        val write = OperationGate().also { store.afterWrite = it }
        val owner = ProfileOwner("example", "learner", "autodidacta")
        val session = ProfileSession(store.open(owner), store)
        var exits = 0
        try {
            ui.setContent { MentiTheme { ProfileExperience(session, { exits++ }) } }
            ui.onNodeWithText("Abriendo tu recorrido").assertExists()
            ui.onNodeWithTag("start").assertDoesNotExist()
            read.release.complete(Unit)
            awaitScreen(hasText("por tu cuenta", substring = true)) { session.page == ProfilePage.Welcome }
            ui.onNodeWithText("por tu cuenta", substring = true).assertExists()
            click("start")
            awaitScreen(hasText("Guardando tu recorrido")) { write.entered.isCompleted }
            ui.onNodeWithText("Guardando tu recorrido").assertExists()
            ui.onNodeWithTag("prompt").assertDoesNotExist()
            ui.onNodeWithTag("submit").assertDoesNotExist()
            click("exit")
            write.release.complete(Unit)
            ui.waitUntil(5000) { write.returned.isCompleted }
            ui.onNodeWithTag("prompt").assertDoesNotExist()
            assertEquals(1, exits)
            assertEquals(ProfilePage.Closed, session.page)
        } finally {
            read.release.complete(Unit)
            write.release.complete(Unit)
            session.detach()
        }
    }

    @Test @Config(qualifiers = "w760dp-h360dp-land-mdpi")
    fun adultWelcomeRecoverableLockAndReopeningInLandscape() {
        val store = SimulatedProfileStore()
        store.refusal = AccessFailure.LOCKED
        val session = ProfileSession(store.open(ProfileOwner("example", "learner", "universitario")), store)
        try {
            ui.setContent { MentiTheme { ProfileExperience(session, {}) } }
            awaitScreen(hasText("almacenamiento protegido", substring = true)) { session.page == ProfilePage.Problem(Issue.LOCKED) }
            ui.onNodeWithText("almacenamiento protegido", substring = true).assertExists()
            store.refusal = null
            click("retry")
            awaitScreen(hasText("próximo proyecto", substring = true)) { session.page == ProfilePage.Welcome }
            ui.onNodeWithText("próximo proyecto", substring = true).assertExists()
            click("start")
            awaitScreen(hasTestTag("prompt")) { session.page is ProfilePage.Question }
            ui.onNodeWithTag("prompt").performScrollTo().assertIsDisplayed()
        } finally {
            session.detach()
        }
    }
}
