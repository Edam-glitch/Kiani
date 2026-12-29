package com.example.ui.screens

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.model.ShopCatalog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShopConfirmationUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun newMovementBlocksOldConfirmationEvenWithTheSameBalance() {
        val item = requireNotNull(ShopCatalog.byId("fruta_lulo"))
        val request = ShopConfirmation(item, "first")
        val latest = mutableStateOf("first")
        compose.setContent {
            ShopConfirmationDialog(request, 75L, 0L, latestMovement = latest.value,
                onDismiss = { request.cancel() }, onBuy = { error("Stale purchase") })
        }
        compose.onNodeWithTag("shop_confirm").assertIsEnabled()
        compose.runOnIdle { latest.value = "second" }
        compose.onNodeWithTag("shop_confirm").assertIsNotEnabled()
        compose.onNodeWithText("Tus movimientos cambiaron.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cancelar").performClick()
        request.confirm(true) { error("Cancelled purchase") }
    }

    @Test fun balanceChangesBlockPurchaseAndCancellationInvalidatesRequest() {
        val item = requireNotNull(ShopCatalog.byId("fruta_lulo"))
        val request = ShopConfirmation(item)
        val balance = mutableStateOf(item.price)
        val visible = mutableStateOf(true)
        var purchases = 0
        compose.setContent {
            if (visible.value) ShopConfirmationDialog(request, balance.value, 0L,
                onDismiss = { visible.value = false }, onBuy = { purchases++ })
        }
        compose.onNodeWithTag("shop_confirm").assertIsEnabled()
        compose.runOnIdle { balance.value-- }
        compose.onNodeWithTag("shop_confirm").assertIsNotEnabled()
        compose.onNodeWithText("Te falta 1 Koin.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cancelar").performClick()
        compose.onNodeWithTag("shop_confirm").assertDoesNotExist()
        request.confirm(true) { purchases++ }
        assertEquals(0, purchases)
    }
}
