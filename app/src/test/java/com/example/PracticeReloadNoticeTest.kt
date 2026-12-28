package com.example

import com.example.data.model.ShopCatalog
import com.example.ui.screens.ShopConfirmation
import com.example.ui.screens.ShopConfirmationDialog
import com.example.ui.viewmodel.PendingInventory
import com.example.ui.viewmodel.PurchaseConfirmation
import kotlinx.coroutines.runBlocking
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

    @Test fun dismissingReceiptAndConfirmingAgainOnlyOffersRefreshUntilReadSucceeds() {
        val item = requireNotNull(ShopCatalog.byId("fruta_lulo"))
        val inventory = PendingInventory()
        val dialog = mutableStateOf<ShopConfirmation?>(ShopConfirmation(item))
        val notice = mutableStateOf<PracticeReload<ProfileOwner>?>(null)
        var charges = 0
        compose.setContent {
            SnackbarHost(host)
            dialog.value?.let { confirmation ->
                ShopConfirmationDialog(confirmation, 75L, 0L, { dialog.value = null }) {
                    dialog.value = null
                    val result = runBlocking {
                        inventory.purchase("ana") {
                            charges++
                            PurchaseConfirmation("Compra confirmada $charges", true)
                        }
                    }
                    if (result.needsReload) notice.value = PracticeReload(request.owner, result.message)
                }
            }
            PracticeReloadNotice(host, notice.value, "ana", grade.value) { _, retry ->
                decisions.add(retry)
                notice.value = null
                if (retry) inventory.refreshed(inventory.snapshot("ana"))
            }
        }
        compose.onNodeWithText("Comprar").performClick()
        compose.onNodeWithText("Compra confirmada 1").assertIsDisplayed()
        compose.runOnIdle { requireNotNull(host.currentSnackbarData).dismiss() }
        compose.onNodeWithText("Actualizar").assertDoesNotExist()
        compose.runOnIdle { dialog.value = ShopConfirmation(item) }
        compose.onNodeWithText("Comprar").performClick()
        compose.onNodeWithText("Compra confirmada 1").assertIsDisplayed()
        compose.onNodeWithText("Actualizar").performClick()
        compose.runOnIdle {
            assertEquals(listOf(false, true), decisions)
            assertEquals(1, charges)
            dialog.value = ShopConfirmation(item)
        }
        compose.onNodeWithText("Comprar").performClick()
        compose.onNodeWithText("Compra confirmada 2").assertIsDisplayed()
        compose.runOnIdle { assertEquals(2, charges) }
    }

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

    @Test fun updatePreemptsRecoveryThenRestoresItOnce() {
        val recovery = RecoveryNotice("ana", Recovery(1, 0))
        val pending = mutableStateOf<PracticeReload<ProfileOwner>?>(null)
        val dismissed = mutableListOf<RecoveryNotice>()
        compose.setContent {
            SnackbarHost(host)
            PracticeNotices(host, request.owner, pending.value, recovery, { actual, retry ->
                assertSame(request, actual)
                decisions.add(retry)
                pending.value = null
            }, { dismissed.add(it) })
        }
        compose.onNodeWithText(recovery.message).assertIsDisplayed()
        compose.runOnIdle { pending.value = request }
        compose.onNodeWithText("Actualizar").assertIsDisplayed().performClick()
        compose.onNodeWithText(recovery.message).assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(listOf(true), decisions)
            check(dismissed.isEmpty())
            requireNotNull(host.currentSnackbarData).dismiss()
        }
        compose.runOnIdle { assertEquals(listOf(recovery), dismissed) }
    }

    @Test fun switchingAccountsDropsBothQueuedNotices() {
        val recovery = RecoveryNotice("ana", Recovery(1, 2))
        val pending = mutableStateOf<PracticeReload<ProfileOwner>?>(request)
        val owner = mutableStateOf(request.owner)
        val dismissed = mutableListOf<RecoveryNotice>()
        compose.setContent {
            SnackbarHost(host)
            PracticeNotices(host, owner.value, pending.value, recovery, { _, retry ->
                decisions.add(retry)
                pending.value = null
            }, { dismissed.add(it) })
        }
        compose.onNodeWithText("Actualizar").assertIsDisplayed()
        compose.runOnIdle { owner.value = ProfileOwner("otro", "student", "9") }
        compose.onNodeWithText("Actualizar").assertDoesNotExist()
        compose.onNodeWithText(recovery.message).assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(listOf(false), decisions)
            assertEquals(listOf(recovery), dismissed)
        }
    }

    @Test fun confirmedPurchaseOffersOnlyAnInventoryRefresh() {
        val receipt = "Compra confirmada. Saldo: 30 Koins. Actualiza el inventario."
        val purchase = PracticeReload(request.owner, receipt)
        compose.setContent {
            SnackbarHost(host)
            PracticeReloadNotice(host, purchase, "ana", grade.value) { actual, retry ->
                assertSame(purchase, actual)
                decisions.add(retry)
            }
        }
        compose.onNodeWithText(receipt).assertIsDisplayed()
        compose.onNodeWithText("Actualizar").performClick()
        compose.runOnIdle { assertEquals(listOf(true), decisions) }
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
