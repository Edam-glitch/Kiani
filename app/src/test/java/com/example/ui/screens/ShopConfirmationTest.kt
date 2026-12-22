package com.example.ui.screens

import com.example.data.model.ShopCatalog
import org.junit.Assert.assertEquals
import org.junit.Test
import com.example.data.resilience.EduCoinLedgerGuard

class ShopConfirmationTest {
    private val item = requireNotNull(ShopCatalog.byId("fruta_lulo"))

    @Test fun exactBalanceAndShortfallUseTheCurrentWallet() {
        fun reason(balance: Long, stock: Long = 0) = EduCoinLedgerGuard.validatePurchase(balance, item, stock)
        assertEquals(null, reason(item.price))
        assertEquals("Te falta 1 Koin.", reason(item.price - 1))
        assertEquals("Te faltan 2 Koins.", reason(item.price - 2))
        check(reason(Long.MIN_VALUE) != null)
        check(reason(item.price, -1) != null)
    }

    @Test fun repeatedAndReentrantTapsOnlySubmitOncePerDialog() {
        val request = ShopConfirmation(item)
        var charges = 0
        request.confirm(true) {
            assertEquals(item, it)
            charges++
            request.confirm(true) { charges++ }
        }
        request.confirm(true) { charges++ }
        assertEquals(1, charges)
        ShopConfirmation(item).confirm(true) { charges++ }
        assertEquals(2, charges)
    }

    @Test fun cancelledOrIneligibleRequestCannotSubmit() {
        val request = ShopConfirmation(item)
        request.confirm(false) { error("Ineligible purchase") }
        request.cancel()
        request.confirm(true) { error("Cancelled purchase") }
    }
}
