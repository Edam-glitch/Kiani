package com.example.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PetStage
import com.example.domain.pet.MochiLocalDialogue
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MochiParityClosureTest {
    @Test fun hatchingIsPersistentAndCannotReplaceExistingCompanion() {
        val egg = GuestProgress(mochi = LocalMochiState(hatched = false))
        assertEquals(PetStage.HUEVO,egg.mochi.toPet(egg).petStage)
        assertEquals(egg,LocalMochiActions.care(egg,"bathe",null,100))
        val pet = LocalMochiActions.hatch(egg,"Yuls",100)
        assertTrue(pet.mochi.hatched)
        assertEquals("Yuls",pet.mochi.name)
        assertEquals(PetStage.BEBE,pet.mochi.toPet(pet).petStage)
        assertEquals(pet,LocalMochiActions.hatch(pet,"Otro",200))
        assertEquals(egg.koins,pet.koins)
        assertEquals(pet.mochi,LocalMochiState.read(pet.mochi.json()))
        val old = pet.mochi.json().apply { remove("hatched") }
        assertTrue(LocalMochiState.read(old).hatched)
    }

    @Test fun dialogueRespondsToContextAndDoesNotRepeatImmediately() {
        for (room in listOf("Escuela","Gimnasio","Parque","Sala de juegos","Baño","Tienda","Habitación","Casa","sin contexto"))
            for (food in listOf(35L,48L,100L)) for (energy in listOf(35L,48L,100L))
                for (lessons in listOf(0L,1L,20L)) {
                    val first = MochiLocalDialogue.answer(room,food,energy,lessons,"")
                    val second = MochiLocalDialogue.answer(room,food,energy,lessons,first)
                    assertTrue(first.isNotBlank() && first.length <= 240)
                    assertTrue(second.isNotBlank() && second.length <= 240)
                    assertNotEquals(first,second)
                }
    }

    @Test fun checkpointsAreBoundedSeparateAndResetOnlyGuest() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val guest = LocalArcadeCheckpoints(context,LocalProfileScope.Guest)
        val google = LocalArcadeCheckpoints(context,LocalProfileScope.Google("checkpoint-test"))
        guest.reset().getOrThrow()
        google.reset().getOrThrow()
        try {
            LocalArcadeAchievements.GOALS.forEach { game ->
                guest.save(game,JSONObject().put("sample",game)).getOrThrow()
                assertEquals(game,guest.load(game).getOrThrow()?.getString("sample"))
                assertNull(google.load(game).getOrThrow())
            }
            assertTrue(guest.save("../invalid",JSONObject()).isFailure)
            assertTrue(guest.save("memory",JSONObject().put("oversized","x".repeat(9000))).isFailure)
            assertEquals("memory",guest.load("memory").getOrThrow()?.getString("sample"))
            google.save("memory",JSONObject().put("sample","account")).getOrThrow()
            guest.reset().getOrThrow()
            assertNull(guest.load("memory").getOrThrow())
            assertEquals("account",google.load("memory").getOrThrow()?.getString("sample"))
        } finally { guest.reset().getOrThrow(); google.reset().getOrThrow() }
    }
}
