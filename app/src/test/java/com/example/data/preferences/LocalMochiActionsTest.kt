package com.example.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PetStage
import com.example.domain.pet.MochiPetEngine
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LocalMochiActionsTest {
    @Test fun sameEnginePersistsNeedsAndEvolution() {
        val p = GuestProgress(mochi = LocalMochiState(xp = 119))
        val expected = MochiPetEngine.applyCareAction(p.mochi.toPet(p), "bathe", nowEpochMs = 1000).updatedPet
        val next = LocalMochiActions.care(p, "bathe", null, 1000)
        assertEquals(expected, next.mochi.toPet(next))
        assertEquals(PetStage.INFANCIA, next.mochi.toPet(next).petStage)
        assertEquals(p.koins, next.koins)
        assertEquals(next, LocalMochiActions.care(next,"unknown",null,1001))
        val store = GuestProgressStore(ApplicationProvider.getApplicationContext<Context>())
        val previous = store.load().getOrThrow()
        try {
            store.save(next).getOrThrow()
            assertEquals(next, store.load().getOrThrow())
        } finally { store.save(previous).getOrThrow() }
    }

    @Test fun consumptionRequiresOwnedItemAndDoesNotChargeTwice() {
        val p = GuestProgress().complete("fractions")
        assertEquals(p, LocalMochiActions.care(p,"feed_item","fruta_lulo",1000))
        val bought = LocalMochiActions.buy(p,"fruta_lulo")
        assertEquals(p.koins - 5, bought.koins)
        assertEquals(1L, LocalMochiActions.inventory(bought).single { it.catalogId == "fruta_lulo" }.quantity)
        assertEquals(LocalMochiActions.inventory(p), LocalMochiActions.inventory(bought).filterNot { it.catalogId == "fruta_lulo" })
        val fed = LocalMochiActions.care(bought,"feed_item","fruta_lulo",1000)
        assertTrue(fed.food > p.food)
        assertEquals(bought.koins, fed.koins)
        assertEquals(LocalMochiActions.inventory(p), LocalMochiActions.inventory(fed))
        assertEquals(fed,LocalMochiActions.care(fed,"feed_item","fruta_lulo",1001))
    }

    @Test fun noBalanceNoPurchaseAndPermanentItemsCannotBeDuplicated() {
        val p = GuestProgress()
        assertEquals(p,LocalMochiActions.buy(p,"fruta_lulo"))
        val funded = GuestProgress.ALLOWED_LESSONS.fold(p) { state,id -> state.complete(id) }
        val bought = LocalMochiActions.buy(funded,"juguete_basico")
        assertEquals(funded.koins - 40,bought.koins)
        assertEquals(bought,LocalMochiActions.buy(bought,"juguete_basico"))
        val played = LocalMochiActions.care(bought,"play_toy","juguete_basico",1000)
        assertEquals(1L,LocalMochiActions.inventory(played).single { it.catalogId == "juguete_basico" }.quantity)
        assertEquals(LocalMochiActions.inventory(funded), LocalMochiActions.inventory(played).filterNot { it.catalogId == "juguete_basico" })
        assertEquals(bought.koins,played.koins)
    }
}
