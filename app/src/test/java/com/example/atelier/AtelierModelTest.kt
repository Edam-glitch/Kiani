package com.example.atelier

import com.example.ui.components.atelier.*
import org.junit.Assert.*
import org.junit.Test

class AtelierModelTest {
    private val hair = AtelierItem("v2_cabello_02", "Rizos cálidos", AtelierSlot.HAIR)
    private val glasses = AtelierItem("v2_accesorio_03", "Gafas cuadradas", AtelierSlot.FACE)
    private val hat = AtelierItem("v2_accesorio_05", "Gorra", AtelierSlot.HEAD)
    private val helmet = AtelierItem("v2_accesorio_18", "Casco espacial", AtelierSlot.HEAD)
    private val wing = AtelierItem("v2_accesorio_25", "Alas hada", AtelierSlot.BACK)
    private val scarf = AtelierItem("v2_accesorio_01", "Bufanda", AtelierSlot.NECK)
    private val set = AtelierCollection("study", "Estudio", setOf(hair.id, glasses.id))
    private val catalog = AtelierCatalog(listOf(hair, glasses, hat, helmet, wing, scarf), listOf(set))

    @Test fun accentInsensitiveSearchCombinesOwnershipCollectionAndSlot() {
        val results = catalog.search("RIZOS calidos", AtelierSlot.HAIR, set, setOf(hair.id), true)
        assertEquals(listOf(hair), results)
        assertTrue(catalog.search("rizos", AtelierSlot.HAIR, set, setOf(hair.id), true).isNotEmpty())
        assertTrue(catalog.search("", AtelierSlot.BACK, set, emptySet(), false).isEmpty())
        assertTrue(catalog.search("", AtelierSlot.FACE, set, setOf(hair.id), true).isEmpty())
    }

    @Test fun compatibleLayersCoexistAndOpposingChoicesReplaceOnlyAffectedSlots() {
        val look = listOf(hair, glasses, hat, wing, scarf).fold(AtelierLook(), AtelierLook::tryOn)
        assertEquals(5, look.layers.size)
        val withHelmet = look.tryOn(helmet)
        assertEquals(setOf(AtelierSlot.HEAD, AtelierSlot.BACK, AtelierSlot.NECK), withHelmet.layers.keys)
        assertEquals(helmet.id, withHelmet.layers[AtelierSlot.HEAD])
        assertEquals(wing.id, withHelmet.layers[AtelierSlot.BACK])
        assertFalse(AtelierSlot.HEAD in withHelmet.tryOn(glasses).layers)
        assertEquals(4, look.remove(AtelierSlot.FACE).layers.size)
    }

    @Test fun restoringLooksRejectsUnknownMismatchedAndConflictingLayers() {
        val raw = AtelierLook(mapOf(AtelierSlot.FACE to glasses.id, AtelierSlot.HAIR to hair.id,
            AtelierSlot.HEAD to helmet.id, AtelierSlot.BODY to wing.id, AtelierSlot.EMOTE to "unknown"))
        assertEquals(mapOf(AtelierSlot.HEAD to helmet.id), raw.requireCatalog(catalog).layers)
        assertNull(atelierSlot("accesorio", "desconocido"))
        assertEquals(AtelierSlot.ROOM, atelierSlot("mueble", "decoracion"))
    }

    @Test fun catalogRejectsDuplicateIdentifiersAndDanglingCollections() {
        assertThrows(IllegalArgumentException::class.java) { AtelierCatalog(listOf(hair, hair), emptyList()) }
        assertThrows(IllegalArgumentException::class.java) { AtelierCatalog(listOf(hair), listOf(set)) }
    }
}
