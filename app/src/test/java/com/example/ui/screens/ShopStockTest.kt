package com.example.ui.screens

import com.example.data.model.InventoryItem
import com.example.data.model.ShopCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class ShopStockTest {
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
