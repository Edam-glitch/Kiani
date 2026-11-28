package com.example.data.model

import org.junit.Assert.*
import org.junit.Test

class MochiOriginalCosmeticsTest {
    @Test fun newCosmeticsAreRealAndCanonical() {
        assertEquals(4, MochiOriginalCosmetics.newItems.size)
        assertEquals(ShopCatalog.items.size, ShopCatalog.items.map { it.catalogId }.distinct().size)
        for (item in MochiOriginalCosmetics.newItems) {
            assertEquals(item, ShopCatalog.byId(item.catalogId))
            assertTrue(MochiOriginalCosmetics.supports(item.catalogId))
            assertFalse(item.consumable)
            assertTrue(item.price in 20L..120L)
            assertTrue(item.category in setOf(ShopCategory.ACCESORIO, ShopCategory.DECORACION))
        }
    }

    @Test fun legacyPurchasesRetainTheirIds() {
        assertEquals("sprout-crown", MochiOriginalCosmetics.wearable("accesorio_brote_mochi"))
        assertEquals("memory-lantern", MochiOriginalCosmetics.decor("decoracion_habitacion"))
        assertNotNull(ShopCatalog.byId("accesorio_brote_mochi"))
        assertNotNull(ShopCatalog.byId("decoracion_habitacion"))
        assertFalse(MochiOriginalCosmetics.supports("unknown"))
        assertFalse(MochiOriginalCosmetics.supports(null))
    }
}
