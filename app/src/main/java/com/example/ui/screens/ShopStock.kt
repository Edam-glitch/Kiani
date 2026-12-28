package com.example.ui.screens

import com.example.data.model.VirtualPet
import com.example.data.model.equippedFor
import com.example.data.model.InventoryItem
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.data.resilience.EduCoinLedgerGuard

internal class ShopStock(owner: String, inventory: List<InventoryItem>, pet: VirtualPet? = null) {
    private val currentPet = pet?.takeIf { owner.isNotBlank() && it.userId == owner }
    private val entries = inventory.asSequence()
        .filter { owner.isNotBlank() && it.userId == owner }
        .associateBy { it.catalogId to it.category }

    // An equipped unique item blocks repurchase before Room emits its inventory row.
    // Only a real row can authorize equipment changes.
    fun quantity(item: ShopItem): Long {
        val count = entries[item.catalogId to item.category.key]?.quantity ?: 0L
        return if (!item.consumable && currentPet?.equippedFor(item.category) == item.catalogId)
            count.coerceAtLeast(1L) else count
    }

    fun equipment(item: ShopItem): InventoryItem? {
        if (item.consumable || item.category !in equipmentCategories) return null
        return entries[item.catalogId to item.category.key]?.takeIf { it.quantity > 0L }
    }

    companion object {
        val equipmentCategories = listOf(
            ShopCategory.SKIN, ShopCategory.ROPA, ShopCategory.ACCESORIO, ShopCategory.DECORACION
        )
    }

    fun purchaseBlock(item: ShopItem, balance: Long): String? =
        EduCoinLedgerGuard.validatePurchase(balance, item, quantity(item))

    fun goalProgress(item: ShopItem, balance: Long): Float? {
        val count = quantity(item)
        if (count !in 0L until EduCoinLedgerGuard.MAX_ITEM_QUANTITY ||
            (!item.consumable && count > 0) || balance < 0 || item.price <= 0) return null
        return (balance.toDouble() / item.price).coerceAtMost(1.0).toFloat()
    }

    fun goalStatus(item: ShopItem, balance: Long): String = when {
        !item.consumable && quantity(item) > 0 -> "Objetivo cumplido. Ya está en tu colección."
        else -> purchaseBlock(item, balance) ?: "Ya puedes comprar este artículo."
    }
}
