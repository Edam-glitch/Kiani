package com.example

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.pedagogy.profile.ProfileOwner
import com.example.ui.viewmodel.PracticeReload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class PracticeReloadNoticeTest {
    @get:Rule val compose = createComposeRule()
    private val host = SnackbarHostState()
    private val request = PracticeReload(ProfileOwner("ana", "student", "9"))
    private val grade = mutableStateOf("9")
    private val decisions = mutableListOf<Boolean>()

    private fun show() {
        compose.setContent {
            SnackbarHost(host)
            PracticeReloadNotice(host, request, "ana", grade.value) { actual, retry ->
                assertSame(request, actual)
                decisions.add(retry)
            }
        }
        compose.onNodeWithText("Actualizar").assertIsDisplayed()
    }

    @Test fun actionRequestsOneReload() {
        show()
        compose.onNodeWithText("Actualizar").performClick()
        compose.runOnIdle { assertEquals(listOf(true), decisions) }
    }

    @Test fun dismissalDoesNotReload() {
        show()
        compose.runOnIdle { requireNotNull(host.currentSnackbarData).dismiss() }
        compose.runOnIdle { assertEquals(listOf(false), decisions) }
    }

    @Test fun changingGradeWithdrawsThePreviousAction() {
        show()
        compose.runOnIdle { grade.value = "10" }
        compose.onNodeWithText("Actualizar").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(false), decisions) }
    }
}
