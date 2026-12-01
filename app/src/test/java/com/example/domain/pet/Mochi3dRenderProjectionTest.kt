package com.example.domain.pet

import com.example.data.model.InventoryItem
import com.example.data.model.VirtualPet
import org.junit.Assert.*
import org.junit.Test

class Mochi3dRenderProjectionTest {
    private val pet = VirtualPet(userId = "user", hatched = true,
        equippedOutfit = "ropa_basica", equippedAccessory = "accesorio_gafas_estudio")
    private val animation = MochiAnimationState(activeClip = MochiAnimClip.EAT_CHOMP,
        eventSequenceId = 8L)
    private fun item(id: String, category: String, owner: String = "user", quantity: Long = 1) =
        InventoryItem(userId = owner, catalogId = id, category = category, quantity = quantity)

    @Test fun onlyOwnedCatalogPiecesAreRendered() {
        val state = Mochi3dRenderProjection.project(pet, listOf(
            item("ropa_basica", "ropa"), item("accesorio_gafas_estudio", "accesorio")
        ), animation)
        assertTrue(state.supported)
        assertEquals(listOf("ropa_basica", "accesorio_gafas_estudio"), state.wardrobeIds)
        assertEquals("mochi_eat_chomp", state.clipId)
        assertEquals(8L, state.eventSequenceId)
        assertFalse(state.loop)
    }

    @Test fun wrongOwnerOrDepletedInventoryCannotEquip() {
        val state = Mochi3dRenderProjection.project(pet, listOf(
            item("ropa_basica", "ropa", "other"),
            item("accesorio_gafas_estudio", "accesorio", quantity = 0)
        ), animation)
        assertTrue(state.wardrobeIds.isEmpty())
    }

    @Test fun confirmedSkinAndDecorCanCombineWithOutfit() {
        val state = Mochi3dRenderProjection.project(
            pet.copy(equippedSkin = "skin_epica", equippedDecor = "decoracion_habitacion"),
            listOf(item("skin_epica", "skin"), item("decoracion_habitacion", "decoracion"),
                item("ropa_basica", "ropa")), animation
        )
        assertTrue(state.supported)
        assertEquals(listOf("ropa_basica", "skin_epica", "decoracion_habitacion"), state.wardrobeIds)
    }

    @Test fun eggAndEvolutionAreNotMisrepresented() {
        assertFalse(Mochi3dRenderProjection.project(pet.copy(hatched = false),
            emptyList(), animation).supported)
        assertFalse(Mochi3dRenderProjection.project(pet, emptyList(),
            animation.copy(activeClip = MochiAnimClip.EVOLUTION_BURST)).supported)
    }
}
