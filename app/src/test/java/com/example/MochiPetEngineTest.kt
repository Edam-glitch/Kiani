package com.example

import com.example.data.model.InventoryItem
import com.example.data.model.PetStage
import com.example.data.model.ShopCategory
import com.example.data.model.VirtualPet
import com.example.domain.pet.MochiAnchorSlot
import com.example.domain.pet.MochiAnimClip
import com.example.domain.pet.MochiAnimationController
import com.example.domain.pet.MochiAnimationEvent
import com.example.domain.pet.MochiEmotionalState
import com.example.domain.pet.MochiPetEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MochiPetEngineTest {

    @Test
    fun `initial pet name picks randomly between Yuls and Kiani and allows editing`() {
        val generated = (0 until 40).map { MochiPetEngine.pickInitialPetName(Random(it)) }.toSet()
        assertEquals(setOf("Yuls", "Kiani"), generated)
        assertEquals("Mochito", MochiPetEngine.normalizePetName("  Mochito  "))
        assertTrue(MochiPetEngine.normalizePetName("   ") in setOf("Yuls", "Kiani"))
    }

    @Test
    fun `extended absence never kills pet or drops needs below comfort floor and generates zero-guilt greeting`() {
        val fiveDaysAgo = System.currentTimeMillis() - (5L * 24L * 3_600_000L)
        val pet = VirtualPet(
            name = "Yuls",
            hatched = true,
            stage = PetStage.INFANCIA.key,
            food = 45L,
            hygiene = 50L,
            rest = 60L,
            energy = 55L,
            lastVisitEpochMs = fiveDaysAgo
        )

        val transition = MochiPetEngine.applyGentleAbsenceRecovery(pet)
        assertTrue(transition.updatedPet.food >= MochiPetEngine.SAFE_NEED_FLOOR)
        assertTrue(transition.updatedPet.hygiene >= MochiPetEngine.SAFE_NEED_FLOOR)
        assertTrue(transition.updatedPet.rest >= pet.rest) // Rest recovers peacefully while away
        assertEquals(PetStage.INFANCIA.key, transition.updatedPet.stage) // Permanent evolution never regresses
        assertTrue(transition.animationEvent is MochiAnimationEvent.WelcomeBackWarm)
        assertTrue(transition.feedbackMessage.contains("alegría", ignoreCase = true))
    }

    @Test
    fun `gifts toys feeding and evolution work permanently without regression`() {
        val basePet = VirtualPet(
            name = "Kiani",
            hatched = true,
            stage = PetStage.BEBE.key,
            petXp = 110L,
            food = 60L,
            happiness = 70L,
            affection = 70L,
            giftCount = 0L
        )
        val giftItem = InventoryItem(catalogId = "regalo_cajita_sorpresa", name = "Cajita Sorpresa", category = ShopCategory.REGALO.key, quantity = 1)
        val giftResult = MochiPetEngine.applyCareAction(basePet, "give_gift", giftItem)

        assertEquals(1L, giftResult.updatedPet.giftCount)
        assertEquals(PetStage.INFANCIA, giftResult.evolvedTo)
        assertEquals(PetStage.INFANCIA.key, giftResult.updatedPet.stage)
        assertTrue(giftResult.animationEvent is MochiAnimationEvent.EvolutionBurst)

        val toyItem = InventoryItem(catalogId = "juguete_pelota", name = "Pelota Estelar", category = ShopCategory.JUGUETE.key, quantity = 1)
        val toyResult = MochiPetEngine.applyCareAction(giftResult.updatedPet, "play_toy", toyItem)
        assertTrue(toyResult.updatedPet.creativity > giftResult.updatedPet.creativity)
        assertEquals(PetStage.INFANCIA.key, toyResult.updatedPet.stage)
    }

    @Test
    fun `decoupled animation controller transitions clips slots and returns to idle cleanly`() {
        val controller = MochiAnimationController()
        val pet = VirtualPet(
            name = "Yuls",
            hatched = true,
            stage = PetStage.INFANCIA.key,
            emotionalState = MochiEmotionalState.FELIZ.key,
            equippedSkin = "skin_aurora",
            equippedAccessory = "accesorio_brote_mochi"
        )
        controller.syncFromPet(pet)
        assertEquals(MochiAnimClip.IDLE_HAPPY, controller.state.value.activeClip)
        assertEquals("accesorio_brote_mochi", controller.state.value.equippedSlots[MochiAnchorSlot.HEAD])

        controller.dispatch(MochiAnimationEvent.UnwrapGift("Cajita Sorpresa"))
        assertEquals(MochiAnimClip.GIFT_UNWRAP, controller.state.value.activeClip)
        assertTrue(controller.state.value.physics.sparkleIntensity > 0.5f)

        controller.onClipCompleted()
        assertTrue(controller.state.value.activeClip.loop)
        assertEquals("", controller.state.value.activeParticleTag)
    }
}
