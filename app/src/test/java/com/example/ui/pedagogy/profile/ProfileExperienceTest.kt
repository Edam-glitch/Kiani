package com.example.ui.pedagogy.profile

import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.InputMode
import android.graphics.Canvas
import android.view.View
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.FontStyleOption
import com.example.data.preferences.ThemeMode
import com.example.ui.pedagogy.profile.ProfileEvent.Command.*
import com.example.ui.theme.MentiTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@OptIn(ExperimentalTestApi::class)
class ProfileExperienceTest {
    @get:Rule val ui = createComposeRule()

    private lateinit var view: View
    @Composable private fun Fixture(content: @Composable () -> Unit) {
        val root = LocalView.current
        val input = LocalInputModeManager.current
        SideEffect { view = root }
        LaunchedEffect(input) { input.requestInputMode(InputMode.Keyboard) }
        content()
    }

    private fun tag(name: String) = ui.onNodeWithTag(name)
    private fun click(name: String) { tag(name).performScrollTo().performClick() }

    // Opt in explicitly. Only synthetic examples from this test class can be exported.
    private fun capture(name: String) {
        val dir = System.getenv("KIANI_PROFILE_CAPTURES") ?: return
        ui.waitForIdle()
        val image = ui.runOnIdle {
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also {
                view.draw(Canvas(it))
            }
        }
        File(dir, "$name.png").outputStream().use {
            check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    @Test fun welcomeMultiSinglePauseSkipAndReader() {
        val session = ProfileSession("primaria", MemoryProfileStore())
        var speech = ""
        var stops = 0
        val reader = object : ActivityReader {
            override fun speak(text: String) { speech = text }
            override fun stop() { stops++ }
        }
        ui.setContent { Fixture { MentiTheme { ProfileExperience(session, {}, reader = reader) } } }
        tag("start").assertIsDisplayed()
        capture("bienvenida")
        click("start")
        tag("submit").assertIsNotEnabled()
        click("option-1")
        click("option-3")
        tag("option-1").assertIsOn()
        tag("option-3").assertIsOn()
        capture("preferencias")
        click("read")
        ui.runOnIdle { assertEquals(session.question.activity.spokenText, speech) }
        click("pause")
        capture("pausa")
        tag("prompt").assertDoesNotExist()
        ui.runOnIdle { assertTrue(stops > 0) }
        click("resume")
        tag("option-3").assertIsOn()
        click("clear")
        click("skip")
        click("option-0")
        click("option-1")
        tag("option-0").assertIsNotSelected()
        tag("option-1").assertIsSelected()
        tag("reason").assertDoesNotExist()
        click("submit")
        ui.onNodeWithText("Entre números").assertExists()
        click("pause")
        click("cancel")
        click("discard")
        tag("start").assertIsDisplayed()
    }

    @Test fun finishingFeedbackVoluntaryRetakeAndComparison() {
        val session = ProfileSession("secundaria", MemoryProfileStore())
        var exits = 0
        ui.setContent { Fixture { MentiTheme { ProfileExperience(session, { exits++ }) } } }
        click("start")
        repeat(11) { step ->
            val card = ui.runOnIdle { session.question.activity }
            if (step == 5) {
                tag("tiles").assertExists()
                capture("datos")
            }
            val canonical = if (card.multiple) 0 else card.challenge().key
            click("option-${card.options.indexOfFirst { it.id == canonical }}")
            click("submit")
        }
        tag("finish").assertIsDisplayed()
        tag("why").assertDoesNotExist()
        tag("explanation").assertDoesNotExist()
        click("finish")
        capture("perfil")
        click("section-1")
        ui.onAllNodesWithText("Resolviste un ejemplo", substring = true).assertCountEquals(7)
        click("section-1")
        tag("why").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Cerrado"))
        click("why")
        tag("why").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Abierto"))
        tag("next-idea").performScrollTo()
        tag("reason").assertIsDisplayed()
        capture("motivo")
        click("next-idea")
        tag("reason").assertDoesNotExist()
        click("practice")
        tag("explanation").assertTextContains("Respuesta correcta", substring = true)
        tag("explanation").performScrollTo()
        capture("repaso")
        click("another")
        tag("explanation").performScrollTo().assertIsDisplayed()
        click("repeat")
        ui.runOnIdle { repeat(12) { session.answer(it != 1) } }
        click("finish")
        click("compare")
        ui.onNodeWithText("Compara tus propios ejemplos", substring = true).performScrollTo().assertIsDisplayed()
        tag("exit").performScrollTo()
        capture("comparacion")
        click("exit")
        ui.runOnIdle { assertEquals(1, exits) }
    }

    @Test @Config(qualifiers = "w320dp-h568dp-port-mdpi")
    fun smallHighContrastScreenWithLargeTextAndKeyboard() {
        val s = ProfileSession("otro", MemoryProfileStore())
        val settings = AccessibilitySettings(themeMode = ThemeMode.DARK, highContrast = true,
            fontStyle = FontStyleOption.READABLE, fontScale = 1.35f)
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1.6f)) {
                Fixture { MentiTheme(settings) { ProfileExperience(s, {}, reduceMotion = true) } }
            }
        }
        tag("start").performScrollTo().assertHeightIsAtLeast(48.dp)
        tag("start").performSemanticsAction(SemanticsActions.RequestFocus)
        tag("start").assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        tag("option-0").performScrollTo().assertHeightIsAtLeast(48.dp)
        tag("option-0").performSemanticsAction(SemanticsActions.RequestFocus)
        tag("option-0").assertIsFocused().performKeyInput { pressKey(Key.Spacebar) }
        tag("option-0").assertIsOn()
        click("submit")
        tag("prompt").performScrollTo().assertIsDisplayed()
        capture("texto-grande")
    }

    @Test @Config(qualifiers = "w760dp-h360dp-land-mdpi")
    fun landscapeHandlesFailuresAndLateEventsAfterSwitch() {
        val store = UnreliableStore()
        val first = ProfileSession("primaria", store)
        val active = mutableStateOf(first)
        ui.setContent { Fixture { MentiTheme { ProfileExperience(active.value, {}) } } }
        click("start")
        click("option-2")
        val old = ui.runOnIdle { store.failWrite = true; first.frames.value }
        click("submit")
        tag("retry").performScrollTo().assertIsDisplayed()
        capture("horizontal")
        ui.runOnIdle { store.failWrite = false }
        click("retry")
        tag("prompt").performScrollTo().assertIsDisplayed()
        ui.runOnIdle {
            first.detach()
            active.value = ProfileSession("primaria", MemoryProfileStore())
            first.send(old, SUBMIT)
        }
        tag("prompt").assertDoesNotExist()
        tag("start").performScrollTo().assertIsDisplayed()
    }

    @Test fun textContrastForAllExistingThemesAndAccents() {
        val schemes = mutableListOf<List<Pair<Color, Color>>>()
        ui.setContent {
            for (theme in listOf(ThemeMode.LIGHT, ThemeMode.DARK)) for (hc in listOf(true, false)) {
                for (accent in listOf("indigo", "sunset", "emerald")) {
                    MentiTheme(AccessibilitySettings(themeMode = theme, highContrast = hc, accentTheme = accent)) {
                        val colors = MaterialTheme.colorScheme
                        DisposableEffect(colors) {
                            with(colors) {
                                schemes += listOf(
                                    onSurface to surface, onBackground to background, onPrimary to primary,
                                    onSecondary to secondary, onTertiary to tertiary,
                                    primary to surfaceVariant, secondary to surfaceVariant,
                                    primary to background, secondary to background, secondary to surface,
                                    onPrimaryContainer to primaryContainer, onSecondaryContainer to secondaryContainer,
                                    onTertiaryContainer to tertiaryContainer, onSurfaceVariant to surface,
                                    onSurfaceVariant to surfaceVariant, primary to surface, onBackground to primaryContainer
                                )
                            }
                            onDispose { }
                        }
                    }
                }
            }
        }
        ui.runOnIdle {
            assertEquals(12, schemes.size)
            for (pairs in schemes) for ((fg, bg) in pairs) {
                val a = fg.luminance()
                val b = bg.luminance()
                val ratio = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
                assertTrue("$fg on $bg gives $ratio", ratio >= 4.5f)
            }
        }
    }
}
