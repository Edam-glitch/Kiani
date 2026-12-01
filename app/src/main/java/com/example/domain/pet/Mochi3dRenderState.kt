package com.example.domain.pet

import com.example.data.model.InventoryItem
import com.example.data.model.ShopCatalog
import com.example.data.model.ShopCategory
import com.example.data.model.VirtualPet

/**
 * Read-only projection for the Godot avatar. Firestore remains the only
 * source of ownership and Koin transactions; Godot must never grant items.
 */
data class Mochi3dRenderState(
    val clipId: String,
    val loop: Boolean,
    val eventSequenceId: Long,
    val wardrobeIds: List<String>,
    val unsupportedIds: List<String>,
    val supported: Boolean
)

object Mochi3dRenderProjection {
    private val supportedClothes = setOf("ropa_basica")
    private val supportedAccessories = setOf(
        "accesorio_gafas_estudio", "accesorio_brote_mochi"
    )

    private val supportedSkins = setOf("skin_especial", "skin_epica", "skin_legendaria")
    private val supportedDecor = setOf("decoracion_habitacion")

    fun project(
        pet: VirtualPet,
        inventory: List<InventoryItem>,
        animation: MochiAnimationState
    ): Mochi3dRenderState {
        fun owned(id: String, category: ShopCategory): Boolean =
            ShopCatalog.byId(id)?.category == category &&
                inventory.any {
                    it.userId == pet.userId && it.catalogId == id &&
                        it.category == category.key && it.quantity > 0
                }
        val wardrobe = mutableListOf<String>()
        val unsupported = mutableListOf<String>()
        fun add(id: String, category: ShopCategory, available: Set<String>) {
            if (id.isBlank() || !owned(id, category)) return
            if (id in available) wardrobe.add(id) else unsupported.add(id)
        }
        add(pet.equippedOutfit, ShopCategory.ROPA, supportedClothes)
        add(pet.equippedAccessory, ShopCategory.ACCESORIO, supportedAccessories)
        if (pet.equippedSkin != "skin_default") {
            add(pet.equippedSkin, ShopCategory.SKIN, supportedSkins)
        }
        add(pet.equippedDecor, ShopCategory.DECORACION, supportedDecor)
        // The approved GLB does not contain egg or evolution geometry.
        val clip = animation.activeClip
        val supportedClip = clip != MochiAnimClip.EGG_WOBBLE &&
            clip != MochiAnimClip.EVOLUTION_BURST
        return Mochi3dRenderState(
            clipId = clip.clipId,
            loop = clip.loop,
            eventSequenceId = animation.eventSequenceId,
            wardrobeIds = wardrobe.toList(),
            unsupportedIds = unsupported.toList(),
            supported = pet.hatched && supportedClip && unsupported.isEmpty()
        )
    }
}
