package com.example.ui.screens

import com.example.data.model.InventoryItem
import com.example.data.model.ShopCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class ShopStockTest {
    @Test fun equipmentRequiresMatchingOwnerCategoryAndPositiveQuantity() {
        val item = ShopCatalog.items.first { it.category == com.example.data.model.ShopCategory.ROPA }
        val stock = InventoryItem(userId = "ana", catalogId = item.catalogId, category = item.category.key, quantity = 1L)
        fun equipment(row: InventoryItem) = ShopStock("ana", listOf(row)).equipment(item)
        assertEquals(stock, equipment(stock))
        assertEquals(null, equipment(stock.copy(userId = "luz")))
        assertEquals(null, equipment(stock.copy(category = "other")))
        assertEquals(null, equipment(stock.copy(quantity = 0L)))
    }

    @Test fun affordableItemsRespectBalanceOwnershipAndInventoryLimits() {
        for (item in ShopCatalog.items) {
            fun stock(count: Long) = ShopStock("a", listOf(InventoryItem(
                userId = "a", catalogId = item.catalogId, category = item.category.key, quantity = count
            )))
            assertEquals(null, stock(0).purchaseBlock(item, item.price))
            assertEquals("Te falta 1 Koin.", stock(0).purchaseBlock(item, item.price - 1))
            assertEquals(item.consumable, stock(1).purchaseBlock(item, item.price) == null)
            assertEquals(false, stock(999).purchaseBlock(item, item.price) == null)
            assertEquals("Ya puedes comprar este artículo.", stock(0).goalStatus(item, item.price))
            if (!item.consumable) {
                assertEquals("Objetivo cumplido. Ya está en tu colección.", stock(1).goalStatus(item, 0))
            } else {
                assertEquals(null, stock(998).purchaseBlock(item, item.price))
                assertEquals("Tu inventario está lleno para este objeto.", stock(999).goalStatus(item, item.price))
            }
        }
    }

    @Test fun savedGoalStopsShowingSavingsAndBlocksConfirmationWhenStockFills() {
        var saved: String? = null
        val goal = ShopGoal("a", { saved }, { _, value -> saved = value })
        goal.select("fruta_lulo")
        val item = requireNotNull(ShopCatalog.byId(requireNotNull(goal.current())))
        fun stock(count: Long) = ShopStock("a", listOf(InventoryItem(
            userId = "a", catalogId = item.catalogId, category = item.category.key, quantity = count
        )))
        assertEquals(1f, stock(998).goalProgress(item, item.price))
        val request = ShopConfirmation(item)
        val full = stock(999)
        assertEquals(null, full.goalProgress(item, item.price))
        assertEquals(null, full.goalProgress(item, 0))
        request.confirm(full.purchaseBlock(item, item.price) == null) { error("Compra con inventario lleno") }
        assertEquals(item.catalogId, goal.current())
        assertEquals(0f, stock(998).goalProgress(item, 0))
    }

    @Test fun onlyMatchingOwnerAndCategoryCountAcrossTheCatalog() {
        for (item in ShopCatalog.items) {
            val row = InventoryItem(userId = "a", catalogId = item.catalogId, category = item.category.key, quantity = 2L)
            val others = listOf(row.copy(userId = "b"), row.copy(category = "unknown"), row.copy(userId = ""))
            assertEquals(0L, ShopStock("a", others).quantity(item))
            assertEquals(0L, ShopStock("", others).quantity(item))
            assertEquals(2L, ShopStock("a", others + row).quantity(item))
        }
    }
}
