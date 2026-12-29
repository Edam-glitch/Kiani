package com.example.ui.screens

import com.example.data.model.ShopItem
import java.util.concurrent.atomic.AtomicBoolean

/** One authorization per dialog, even if the wallet finishes before a second tap. */
internal class ShopConfirmation(val item: ShopItem, val latestMovement: String? = null) {
    private val pending = AtomicBoolean(true)

    fun cancel() {
        pending.set(false)
    }

    fun confirm(eligible: Boolean, purchase: (ShopItem) -> Unit) {
        if (eligible && pending.compareAndSet(true, false)) purchase(item)
    }
}
