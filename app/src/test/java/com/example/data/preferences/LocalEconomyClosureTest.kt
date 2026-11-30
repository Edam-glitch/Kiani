package com.example.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ShopCatalog
import com.example.domain.pet.MochiPetEngine
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
class LocalEconomyClosureTest {
    private fun funded() = (20000..20010).fold(GuestProgress()) { p, day -> p.earnDaily(LocalDailyKoins.REVIEW, day) }

    @Test fun allLiveCatalogItemsHaveLocalPurchasePath() {
        val supported = GuestCosmetics.items.map { it.catalogId }.toSet() + LocalMochiActions.consumables + LocalMochiActions.permanent
        assertTrue(supported.containsAll(ShopCatalog.items.map { it.catalogId }))
    }

    @Test fun purchasedBoostersHaveExactlyThreeUsesAndNeverChangeCoinsOnConsumption() {
        val initial = funded()
        val hints = LocalMochiActions.buy(initial, LocalStudyBenefits.HINT_PACK)
        assertEquals(initial.koins - 15, hints.koins)
        assertEquals(5, hints.hintsRemaining)
        var used = hints
        repeat(5) { used = used.useHint() }
        assertEquals(0, used.hintsRemaining)
        assertEquals(used, used.useHint())
        assertEquals(hints.koins, used.koins)
        val boosted = LocalMochiActions.buy(used, LocalStudyBenefits.XP_PACK)
        assertEquals(used.koins - 75, boosted.koins)
        assertEquals(3, boosted.multiplierRemaining)
        val first = boosted.complete("fractions")
        assertEquals(boosted.studentXp + 400L, first.studentXp)
        assertEquals(first, first.complete("fractions"))
        val second = first.earnDaily(LocalDailyKoins.REVIEW, 20011)
        assertEquals(first.studentXp + 30L, second.studentXp)
        assertEquals(2, second.multiplierRemaining)
        assertEquals(second, second.earnDaily(LocalDailyKoins.REVIEW, 20011))
        val third = second.complete("budget")
        assertEquals(second.studentXp + 400L, third.studentXp)
        assertEquals(1, third.multiplierRemaining)
        val fourth = third.complete("water")
        assertEquals(third.studentXp + 400L, fourth.studentXp)
        assertEquals(0, fourth.multiplierRemaining)
        assertEquals(75, fourth.purchaseCost(LocalStudyBenefits.XP_PACK))
    }

    @Test fun equipmentIsReusableAndImprovesSharedEngineWithoutExtraCharges() {
        val original = funded()
        val equipped = LocalMochiActions.buy(original, "material_escolar")
        val without = LocalMochiActions.care(equipped,"study_school",null,1000)
        val with = LocalMochiActions.care(equipped,"study_school","material_escolar",1000)
        assertEquals(without.mochi.intelligence + 4,with.mochi.intelligence)
        assertEquals(equipped.koins,with.koins)
        assertEquals(1L, LocalMochiActions.inventory(with).first { it.catalogId == "material_escolar" }.quantity)
        assertEquals(equipped,LocalMochiActions.care(equipped,"train_gym","material_escolar",1000))
        assertFalse(MochiPetEngine.allowsCareItem("give_gift",LocalMochiActions.inventory(with).first { it.catalogId == "material_escolar" }))
    }

    @Test fun walletRecordsAtomicChangesAndPreservesOpeningBalance() {
        val store = LocalProgressStore(ApplicationProvider.getApplicationContext<Context>(),LocalProfileScope.Google("local-wallet-test"))
        store.reset().getOrThrow()
        try {
            val start = funded()
            store.save(start).getOrThrow()
            val bought = store.update { LocalMochiActions.buy(it,LocalStudyBenefits.HINT_PACK) }.getOrThrow()
            val history = requireNotNull(bought.coinHistory)
            assertEquals(start.koins,history.opening)
            assertEquals(-15,history.entries.single().delta)
            assertEquals(bought.koins,history.balance)
            val used = store.update { it.useHint() }.getOrThrow()
            assertEquals(history,used.coinHistory)
            val completed = store.update { it.complete("fractions") }.getOrThrow()
            assertEquals(2,completed.coinHistory!!.entries.size)
            assertTrue(completed.coinHistory!!.valid(completed.koins))
            assertEquals(completed,store.load().getOrThrow())
            assertTrue(store.save(completed.copy(coinHistory = LocalCoinHistory(0))).isFailure)
            assertEquals(completed,store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun purchaseRejectionExplainsFailureWithoutCharging() {
        val empty = GuestProgress()
        val funded = funded()
        val egg = funded.copy(mochi = funded.mochi.copy(hatched = false))
        assertNotNull(LocalMochiActions.purchaseFailure(egg,"fruta_lulo"))
        assertEquals(egg,LocalMochiActions.buy(egg,"fruta_lulo"))
        assertNotNull(LocalMochiActions.purchaseFailure(empty,"skin_legendaria"))
        assertEquals(empty,LocalMochiActions.buy(empty,"skin_legendaria"))
        assertNotNull(LocalMochiActions.purchaseFailure(funded,"unknown"))
        assertNull(LocalMochiActions.purchaseFailure(funded,"juguete_basico"))
        val owned = LocalMochiActions.buy(funded,"juguete_basico")
        assertNotNull(LocalMochiActions.purchaseFailure(owned,"juguete_basico"))
        assertEquals(owned,LocalMochiActions.buy(owned,"juguete_basico"))
    }

    @Test fun boundedHistoryAndBenefitTransitions() {
        val random = Random(271)
        var history = LocalCoinHistory(1000)
        var balance = 1000
        repeat(25000) { i ->
            balance = (balance + random.nextInt(-100,101)).coerceAtLeast(0)
            history = history.record(balance,"Movimiento",i.toLong())
            assertTrue(history.valid(balance))
            assertTrue(history.entries.size <= LocalCoinHistory.LIMIT)
        }
        assertFalse(history.valid(balance+1))
        var uses = LocalStudyBenefits()
        var hints = 0
        var xp = 0
        repeat(25000) {
            when(random.nextInt(4)) {
                0 -> if (uses.hintsRemaining(hints)<=497) hints++
                1 -> uses=uses.useHint(hints)
                2 -> if (uses.multiplierRemaining(xp)<=97) xp++
                3 -> { val review = random.nextBoolean(); uses=uses.earnXp(xp,if (review) 30L else 200L,review) }
            }
            assertTrue(uses.valid(hints,xp))
        }
    }
}
