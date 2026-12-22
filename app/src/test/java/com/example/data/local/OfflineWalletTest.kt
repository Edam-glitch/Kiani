package com.example.data.local

import com.example.data.model.ShopCatalog
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineWalletTest {
    @Test fun purchaseSurvivesReloadAndUsesTheOwnersIdentity() {
        val wallet = OfflineWallet.read()
        val item = requireNotNull(ShopCatalog.byId("fruta_lulo"))
        wallet.reward("fractions", 75)
        wallet.buy(item.catalogId, "order-1")
        val saved = wallet.encode()
        val restored = OfflineWallet.read(JSONObject(saved))
        val view = restored.display("student")
        assertEquals(75L - item.price, view.balance)
        assertEquals("student", view.inventory.single().userId)
        assertEquals(1L, view.inventory.single().quantity)
        assertEquals(item.catalogId, view.inventory.single().catalogId)
        assertEquals(2, view.transactions.size)
        assertTrue(view.transactions.all { it.userId == "student" })
        assertEquals(item.catalogId, view.transactions.first().referenceKey)
        assertEquals(view.balance, view.transactions.first().balanceAfter)
        val before = restored.encode()
        assertTrue(runCatching { restored.buy(item.catalogId, "order-1") }.isFailure)
        assertEquals(before, restored.encode())
    }

    @Test fun invalidOperationsCannotMakeTheWalletUnreadable() {
        val wallet = OfflineWallet.read()
        wallet.reward("fractions", 2500)
        val before = wallet.encode()
        for (amount in listOf(0L, -1L, 2501L, Long.MAX_VALUE))
            assertTrue(runCatching { wallet.reward("other", amount) }.isFailure)
        assertTrue(runCatching { wallet.reward("x".repeat(128), 75) }.isFailure)
        assertTrue(runCatching { wallet.buy("fruta_lulo", "practice-other") }.isFailure)
        assertEquals(0L, wallet.reward("fractions", 75))
        assertEquals(before, wallet.encode())
        assertEquals(2500L, OfflineWallet.read(JSONObject(wallet.encode())).display("student").balance)
    }
}
