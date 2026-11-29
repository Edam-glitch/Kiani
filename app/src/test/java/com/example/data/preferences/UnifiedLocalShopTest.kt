package com.example.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UnifiedLocalShopTest {
    @Test fun catalogUsesSingleIdsAndKeepsHistoricalAliases() {
        val items = LocalMochiActions.catalog
        assertEquals(items.size, items.map { it.catalogId }.toSet().size)
        assertEquals(115, items.size)
        assertNull(LocalMochiActions.byId("v2_accesorio_02"))
        assertNull(LocalMochiActions.byId("v2_accesorio_15"))
        assertNotNull(LocalMochiActions.byId("accesorio_gafas_estudio"))
        assertNotNull(LocalMochiActions.byId("accesorio_brote_mochi"))
    }

    @Test fun commonPurchasesUseOneBalanceAndCannotChargeAgain() {
        val start = GuestProgress.ALLOWED_LESSONS.fold(GuestProgress()) { p, id -> p.complete(id) }
        val ids = listOf("v2_color_06", "v2_accesorio_03", "v2_ropa_02")
        var progress = start
        for (id in ids) {
            val item = requireNotNull(LocalMochiActions.byId(id))
            assertNull(LocalMochiActions.purchaseFailure(progress, id))
            val next = LocalMochiActions.buy(progress, id)
            assertEquals(progress.koins - item.price.toInt(), next.koins)
            assertEquals(next, LocalMochiActions.buy(next, id))
            assertTrue(LocalMochiActions.inventory(next).any { it.catalogId == id && it.quantity == 1L })
            progress = next
        }
        assertEquals("v2_color_06", progress.equippedColor)
        assertEquals("v2_accesorio_03", progress.equippedAccessory)
        assertEquals("v2_ropa_02", progress.equippedOutfit)
        assertEquals(progress.koins, LocalMochiActions.equip(progress, ids.first()).koins)
        assertEquals(progress, LocalMochiActions.equip(progress, "v2_color_20"))
        assertEquals(progress, LocalMochiActions.buy(progress, "invalid"))
        val legacy = start.purchaseAccessory("v2_accesorio_02")
        assertEquals(legacy, LocalMochiActions.buy(legacy, "accesorio_gafas_estudio"))
        assertTrue(LocalMochiActions.inventory(legacy).any { it.catalogId == "accesorio_gafas_estudio" })
        val context = ApplicationProvider.getApplicationContext<Context>()
        val guest = LocalProgressStore(context, LocalProfileScope.Guest)
        val google = LocalProgressStore(context, LocalProfileScope.Google("test-unified-shop"))
        guest.reset().getOrThrow()
        google.reset().getOrThrow()
        try {
            guest.save(progress).getOrThrow()
            assertEquals(progress, guest.load().getOrThrow())
            assertEquals(GuestProgress(), google.load().getOrThrow())
            google.save(start).getOrThrow()
            assertEquals(progress, guest.load().getOrThrow())
            assertEquals(start, google.load().getOrThrow())
        } finally {
            guest.reset().getOrThrow()
            google.reset().getOrThrow()
        }
    }
}
