package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.ui.components.QuizAppAction
import com.example.ui.components.MochiTeacherScene
import com.example.ui.theme.MentiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class QuizAppTeachingUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun cloneWordBankMovesWordsAndLocksAfterChecking() {
        val answer = androidx.compose.runtime.mutableStateListOf<String>()
        val locked = androidx.compose.runtime.mutableStateOf(false)
        compose.setContent {
            MentiTheme {
                Column {
                    com.example.ui.components.CloneWordBank(listOf("Primero", "Después"), answer.toList(), locked.value,
                        onAdd = { answer.add(it) }, onRemove = { answer.remove(it) })
                    com.example.ui.components.CloneAssessmentAction(onClick = { locked.value = true },
                        enabled = answer.size == 2) { Text("Comprobar") }
                }
            }
        }
        compose.onNodeWithText("Comprobar").assertIsNotEnabled()
        compose.onNodeWithText("Después").performClick()
        compose.onNodeWithText("1. Después").assertIsDisplayed().performClick()
        compose.onNodeWithText("Primero").performClick()
        compose.onNodeWithText("Después").performClick()
        compose.onNodeWithText("Comprobar").performClick()
        compose.onNodeWithText("1. Primero").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(listOf("Primero", "Después"), answer.toList()) }
    }

    @Test fun realResourcesRenderAndActionsRespectEnabledState() {
        var checks = 0
        compose.setContent {
            MentiTheme {
                Column {
                    MochiTeacherScene(null, "Identifica la idea principal.", heading = "Tu reto")
                    QuizAppAction(onClick = { checks++ }, modifier = Modifier.testTag("verify")) {
                        Text("Comprobar")
                    }
                    QuizAppAction(onClick = { checks += 100 }, enabled = false, modifier = Modifier.testTag("disabled")) {
                        Text("Continuar")
                    }
                }
            }
        }
        compose.onNodeWithText("Identifica la idea principal.").assertIsDisplayed()
        compose.onNodeWithTag("verify").assertIsEnabled().performClick()
        compose.onNodeWithTag("disabled").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(1, checks) }
    }
}
