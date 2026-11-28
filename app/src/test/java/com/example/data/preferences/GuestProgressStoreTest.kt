package com.example.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GuestProgressStoreTest {
    @Test fun localSessionAndProgressSurviveReopening() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            val p = GuestProgress(active = true).complete("fractions").feed()
            store.save(p).getOrThrow()
            assertEquals(p, GuestProgressStore(context).load().getOrThrow())
            store.save(p.copy(active = false)).getOrThrow()
            val reopened = GuestProgressStore(context).load().getOrThrow()
            assertFalse(reopened.active)
            assertEquals(setOf("fractions"), reopened.completed)
        } finally { store.reset().getOrThrow() }
    }

    @Test fun corruptFileIsNotSilentlyReplacedByLoad() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = java.io.File(context.noBackupFilesDir, "kiani-guest-v1.json")
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            file.writeText("invalid-progress")
            assertTrue(store.load().isFailure)
            assertEquals("invalid-progress", file.readText())
            store.reset().getOrThrow()
            assertEquals(GuestProgress(), store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun localKoinsAndColorOwnershipAreIdempotent() {
        val empty = GuestProgress()
        assertEquals(0, empty.koins)
        assertEquals(empty, empty.purchaseColor("v2_color_02"))
        assertEquals(empty, empty.equipColor("v2_color_02"))
        val earned = empty.complete("fractions")
        assertEquals(20, earned.koins)
        assertEquals(earned, earned.complete("fractions"))
        val bought = earned.purchaseColor("v2_color_02")
        assertEquals(0, bought.koins)
        assertEquals(setOf("v2_color_02"), bought.ownedColors)
        assertEquals("v2_color_02", bought.equippedColor)
        assertEquals(bought, bought.purchaseColor("v2_color_02"))
        assertEquals(bought, bought.purchaseColor("unknown"))
        assertEquals(0, bought.equipColor("skin_default").koins)
    }

    @Test fun migrateOldProgressAndSaveLocalPurchase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = java.io.File(context.noBackupFilesDir, "kiani-guest-v1.json")
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            file.writeText("""{"version":1,"active":true,"completed":["fractions"],"happiness":85,"food":80}""")
            val old = store.load().getOrThrow()
            assertEquals(20, old.koins)
            val bought = old.purchaseColor("v2_color_02")
            store.save(bought).getOrThrow()
            assertEquals(bought, GuestProgressStore(context).load().getOrThrow())
            assertTrue(store.save(GuestProgress(ownedColors = setOf("v2_color_05"))).isFailure)
            assertEquals(bought, store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun farmBoostCommitsEffectAndCostTogetherAndRejectsReplay() {
        val initial = GuestProgress().complete("fractions")
        val planted = initial.copy(farm = initial.farm.plant(0, 0))
        assertEquals(planted, planted.buyFarmGrowth(0, planted.farm.revision))
        val wet = planted.copy(farm = planted.farm.irrigate(0))
        val revision = wet.farm.revision
        val boosted = wet.buyFarmGrowth(0, revision)
        assertEquals(5, boosted.koins)
        assertEquals(1, boosted.farm.plots[0].growth)
        assertFalse(boosted.farm.plots[0].wet)
        assertEquals(boosted, boosted.buyFarmGrowth(0, revision))
        assertEquals(boosted, boosted.buyFarmWater(boosted.farm.revision))
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            store.save(boosted).getOrThrow()
            assertEquals(boosted, GuestProgressStore(context).load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun waterBoostRequiresCapacityAndFunds() {
        val p = GuestProgress().complete("fractions")
        assertEquals(p, p.buyFarmWater(p.farm.revision))
        val wet = p.copy(farm = p.farm.plant(0, 1).irrigate(0))
        val bought = wet.buyFarmWater(wet.farm.revision)
        assertEquals(24, bought.farm.water)
        assertEquals(10, bought.koins)
        assertEquals(bought, bought.buyFarmWater(wet.farm.revision))
    }

    @Test fun repeatingOrInventingLessonDoesNotGrantMoreProgress() {
        val p = GuestProgress().complete("fractions")
        assertEquals(p, p.complete("fractions"))
        assertEquals(p, p.complete("fake"))
        assertEquals(100, GuestProgress(food = 98).feed().food)
        assertEquals(100, GuestProgress(happiness = 98).play().happiness)
    }
}
