package com.example.ui.screens

import com.example.data.model.ShopCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class ShopConfirmationTest {
    private val item = requireNotNull(ShopCatalog.byId("fruta_lulo"))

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
