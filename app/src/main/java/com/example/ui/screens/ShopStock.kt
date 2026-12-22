package com.example.ui.screens

import com.example.data.model.InventoryItem
import com.example.data.model.ShopItem
import com.example.data.resilience.EduCoinLedgerGuard

internal class ShopStock(owner: String, inventory: List<InventoryItem>) {
    private val quantities = inventory.asSequence()
        .filter { owner.isNotBlank() && it.userId == owner }
        .associate { (it.catalogId to it.category) to it.quantity }

    fun quantity(item: ShopItem): Long = quantities[item.catalogId to item.category.key] ?: 0L

    fun purchaseBlock(item: ShopItem, balance: Long): String? =
        EduCoinLedgerGuard.validatePurchase(balance, item, quantity(item))

    fun goalStatus(item: ShopItem, balance: Long): String = when {
        !item.consumable && quantity(item) > 0 -> "Objetivo cumplido. Ya está en tu colección."
        else -> purchaseBlock(item, balance) ?: "Ya puedes comprar este artículo."
    }
}
