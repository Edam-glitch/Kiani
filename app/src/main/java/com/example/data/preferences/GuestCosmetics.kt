package com.example.data.preferences

import com.example.data.model.ShopCatalog
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem

/** Reuse the live authenticated catalog, not the unapproved V2 proposal.
 * Only permanent cosmetic items with working avatar slots or interface palette are offered.
 */
internal object GuestCosmetics {
    const val PALETTE_ID = "ventaja_tema_interfaz"
    val items: List<ShopItem> get() = ShopCatalog.items.filter {
        !it.consumable && (it.category in setOf(ShopCategory.SKIN, ShopCategory.ROPA, ShopCategory.ACCESORIO) || it.catalogId == PALETTE_ID)
    }
    fun byId(id: String): ShopItem? = items.firstOrNull { it.catalogId == id }

    // Preserve earlier guest purchases for equivalent accessories without charging twice.
    val legacyAliases = mapOf(
        "accesorio_brote_mochi" to "v2_accesorio_15",
        "accesorio_gafas_estudio" to "v2_accesorio_02"
    )

    fun owns(progress: GuestProgress, id: String): Boolean =
        byId(id) != null && (id in progress.sharedCosmeticCosts ||
            legacyAliases[id]?.let { it in progress.ownedAccessories } == true)
}
