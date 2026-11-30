package com.example.ui.education

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.ui.components.education.ScienceLabScreen
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w432dp-h912dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScienceLabComposeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun changesCircuitTopologyAndChecksPrediction() {
        lateinit var root: View
        compose.setContent {
            val view = LocalView.current
            SideEffect { root = view.rootView }
            ScienceLabScreen({})
        }
        compose.onNodeWithTag("lab_open_CIRCUIT").performClick()
        compose.onNodeWithText("Ya tengo una predicción").performClick()
        compose.onNodeWithTag("lab_measurement_Resistencia equivalente").assertTextContains("12", substring = true)
        compose.onNodeWithTag("lab_control_3").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(1f) }
        compose.onNodeWithTag("lab_measurement_Resistencia equivalente").assertTextContains("3", substring = true)
        compose.onNodeWithTag("lab_diagram").performScrollTo()
        capture(root, "education-circuit")
        compose.onNodeWithTag("lab_check").performScrollTo().performClick()
        compose.onNodeWithTag("lab_explanation").assertTextContains("I = V/R", substring = true)
        capture(root, "education-feedback")
    }

    private fun capture(root: View, name: String) {
        val destination = System.getenv("KIANI_EDUCATION_EVIDENCE") ?: return
        val bitmap = compose.runOnIdle {
            Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).apply { root.draw(Canvas(this)) }
        }
        File(destination, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
