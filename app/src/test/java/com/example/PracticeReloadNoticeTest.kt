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
import com.example.ui.viewmodel.RecoveryNotice
import com.example.data.local.KianiEducationRepository.Recovery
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

    @Test fun mixedRecoveryWaitsForTheProfileAndClosesOnProfileChange() {
        val account = mutableStateOf<String?>(null)
        val notice = RecoveryNotice("ana", Recovery(2, 1))
        val dismissed = mutableListOf<RecoveryNotice>()
        compose.setContent {
            SnackbarHost(host)
            PracticeRecoveryNotice(host, notice, account.value) { dismissed.add(it) }
        }
        compose.runOnIdle {
            check(host.currentSnackbarData == null && dismissed.isEmpty())
            account.value = "ana"
        }
        compose.onNodeWithText("Resultados recuperados: 2. Pendientes: 1.", substring = true).assertIsDisplayed()
        compose.runOnIdle { account.value = "otro" }
        compose.runOnIdle {
            check(host.currentSnackbarData == null)
            assertEquals(listOf(notice), dismissed)
        }
    }

    @Test fun recoveryDistinguishesUnknownStatusFromPendingAndSuccess() {
        check(RecoveryNotice("a", null).message.startsWith("No pudimos comprobar"))
        check(RecoveryNotice("a", Recovery(0, 3)).message.contains("Pendientes: 3"))
        assertEquals("Recuperamos un resultado pendiente.", RecoveryNotice("a", Recovery(1, 0)).message)
        assertEquals("Recuperamos 2 resultados pendientes.", RecoveryNotice("a", Recovery(2, 0)).message)
    }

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
