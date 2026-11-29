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
        assertEquals(152, items.size)
        assertNull(LocalMochiActions.byId("v2_accesorio_02"))
        assertNull(LocalMochiActions.byId("v2_accesorio_15"))
        assertNotNull(LocalMochiActions.byId("accesorio_gafas_estudio"))
        assertNotNull(LocalMochiActions.byId("accesorio_brote_mochi"))
    }

    @Test fun freeShirtAndPaidSkinUseOneInventoryWithoutInventedDebits() {
        val start = GuestProgress.ALLOWED_LESSONS.fold(GuestProgress()) { p, id -> p.complete(id) }
        val shirt = GuestCosmetics.FREE_SHIRT
        val dressed = LocalMochiActions.equip(start, shirt)
        assertEquals(shirt, dressed.equippedOutfit)
        assertEquals(start.koins, dressed.koins)
        assertFalse(shirt in dressed.sharedCosmeticCosts)
        assertEquals(dressed, LocalMochiActions.buy(dressed, shirt))
        val skin = "v2_skin_04"
        val bought = LocalMochiActions.buy(dressed, skin)
        assertEquals(dressed.koins - 250, bought.koins)
        assertEquals(skin, bought.equippedColor)
        assertEquals(bought, LocalMochiActions.buy(bought, skin))
        assertNull(LocalMochiActions.byId("v2_skin_15"))
    }

    @Test fun hairIsAnIndependentPersistedSlotAndChargesOnlyOnce() {
        val initial = GuestProgress.ALLOWED_LESSONS.fold(GuestProgress()) { p, id -> p.complete(id) }
        val accessory = LocalMochiActions.buy(initial, "v2_accesorio_03")
        val dressed = LocalMochiActions.buy(accessory, "v2_cabello_02")
        assertEquals(accessory.koins - 15, dressed.koins)
        assertEquals(accessory.equippedAccessory, dressed.equippedAccessory)
        assertEquals("v2_cabello_02", dressed.equippedHair)
        assertEquals(dressed, LocalMochiActions.buy(dressed, "v2_cabello_02"))
        val basic = LocalMochiActions.equip(dressed, GuestCosmetics.FREE_HAIR)
        assertEquals(dressed.koins, basic.koins)
        assertEquals(GuestCosmetics.FREE_HAIR, basic.equippedHair)
        assertFalse(GuestCosmetics.FREE_HAIR in basic.sharedCosmeticCosts)
        assertEquals(basic, LocalMochiActions.equip(basic, "v2_cabello_25"))
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalProgressStore(context, LocalProfileScope.Google("test-hair-slot"))
        store.reset().getOrThrow()
        try {
            store.save(dressed).getOrThrow()
            assertEquals(dressed, store.load().getOrThrow())
            assertTrue(store.save(dressed.copy(equippedHair = "v2_cabello_25")).isFailure)
            assertEquals(dressed, store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun streakRewardsNeverDebitCoinsOrDisappearAfterAnAbsence() {
        val id = "v2_skin_01"
        val initial = GuestProgress()
        assertFalse(GuestCosmetics.owns(initial, id))
        assertEquals(initial, LocalMochiActions.buy(initial, id))
        var progress = initial
        for (day in 20000 until 20030) progress = progress.earnDaily(LocalDailyKoins.LESSON, day)
        assertTrue(GuestCosmetics.owns(progress, id))
        assertFalse(GuestCosmetics.owns(progress, "v2_skin_02"))
        val equipped = LocalMochiActions.equip(progress, id)
        assertEquals(id, equipped.equippedColor)
        assertEquals(progress.koins, equipped.koins)
        assertFalse(id in equipped.sharedCosmeticCosts)
        val afterAbsence = equipped.earnDaily(LocalDailyKoins.LESSON, 20033)
        assertEquals(1, afterAbsence.dailyKoins.streak)
        assertTrue(GuestCosmetics.owns(afterAbsence, id))
        assertEquals(equipped, LocalMochiActions.buy(equipped, id))
    }

    @Test fun snapshotRestoresOwnedItemsAndRejectsStaleOrForeignRestore() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = LocalProfileScope.Google("test-restore-shop-v2")
        val store = LocalProgressStore(context, scope)
        val foreign = LocalProgressStore(context, LocalProfileScope.Google("test-foreign-shop-v2"))
        store.reset().getOrThrow()
        foreign.reset().getOrThrow()
        try {
            val initial = GuestProgress.ALLOWED_LESSONS.fold(GuestProgress()) { p, id -> p.complete(id) }
            store.save(initial).getOrThrow()
            val first = store.update { LocalMochiActions.buy(it, "v2_color_06") }.getOrThrow()
            val snapshot = store.accountSnapshot().getOrThrow()
            val token = store.accountRestoreToken().getOrThrow()
            val second = store.update { LocalMochiActions.buy(it, "v2_ropa_02") }.getOrThrow()
            assertTrue(store.restoreAccountSnapshot(snapshot, token).isFailure)
            assertEquals(second, store.load().getOrThrow())
            assertTrue(foreign.restoreAccountSnapshot(snapshot, foreign.accountRestoreToken().getOrThrow()).isFailure)
            val restored = store.restoreAccountSnapshot(snapshot, store.accountRestoreToken().getOrThrow()).getOrThrow()
            assertEquals(first.copy(active = false), restored)
            assertEquals(first.koins, restored.koins)
            assertEquals(restored, store.update { LocalMochiActions.buy(it, "v2_color_06") }.getOrThrow())
        } finally {
            store.reset().getOrThrow()
            foreign.reset().getOrThrow()
        }
    }

    @Test fun purchasesCommitAtomicallyAndSurviveAccountReopen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val identity = LocalProfileScope.Google("test-atomic-shop-v2")
        val store = LocalProgressStore(context, identity)
        val initial = GuestProgress.ALLOWED_LESSONS.fold(GuestProgress()) { p, id -> p.complete(id) }
        store.reset().getOrThrow()
        try {
            store.save(initial).getOrThrow()
            val bought = store.update { LocalMochiActions.buy(it, "v2_color_06") }.getOrThrow()
            assertEquals(initial.koins - 20, bought.koins)
            assertNotNull(bought.coinHistory)
            val reopened = LocalProgressStore(context, identity)
            assertEquals(bought, reopened.load().getOrThrow())
            assertEquals(bought, reopened.update { LocalMochiActions.buy(it, "v2_color_06") }.getOrThrow())
            val snapshot = reopened.accountSnapshot().getOrThrow()
            assertEquals(identity.knowledgeNamespace, snapshot.ownerNamespace)
            assertTrue(snapshot.verifiedBytes(identity.knowledgeNamespace, 512 * 1024).isNotEmpty())
            assertTrue(runCatching { snapshot.verifiedBytes(LocalProfileScope.Google("other-test-account").knowledgeNamespace, 512 * 1024) }.isFailure)
        } finally {
            store.reset().getOrThrow()
        }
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
