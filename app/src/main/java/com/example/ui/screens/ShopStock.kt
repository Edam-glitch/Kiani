package com.example.ui.screens

import com.example.data.model.InventoryItem
import com.example.data.model.ShopItem

internal class ShopStock(owner: String, inventory: List<InventoryItem>) {
    private val quantities = inventory.asSequence()
        .filter { owner.isNotBlank() && it.userId == owner }
        .associate { (it.catalogId to it.category) to it.quantity }

    fun quantity(item: ShopItem): Long = quantities[item.catalogId to item.category.key] ?: 0L
}
