package com.example.data.preferences

import com.example.data.model.ShopCatalog
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem

/** Reuse the live authenticated catalog, not the unapproved V2 proposal.
 * Only permanent cosmetic items with working avatar slots or interface palette are offered.
 */
internal object GuestCosmetics {
    const val PALETTE_ID = "ventaja_tema_interfaz"
    // Local pilot only: use the existing vector garments, not the legacy cloud ledger.
    private val localClothes = listOf(
        ShopItem("v2_ropa_02", "Pijama nube", "Prenda para personalizar a Mochi.", 30L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_03", "Sudadera menta", "Prenda para personalizar a Mochi.", 40L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_05", "Uniforme escolar", "Prenda para personalizar a Mochi.", 50L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_06", "Kimono floral", "Prenda para personalizar a Mochi.", 100L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_07", "Traje ninja", "Prenda para personalizar a Mochi.", 150L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_08", "Capa aventurera", "Prenda para personalizar a Mochi.", 80L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_09", "Abrigo invierno", "Prenda para personalizar a Mochi.", 90L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_10", "Overol", "Prenda para personalizar a Mochi.", 45L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_11", "Camiseta deportiva", "Prenda para personalizar a Mochi.", 30L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_12", "Pantalón corto", "Prenda para personalizar a Mochi.", 25L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_13", "Traje espacial", "Prenda para personalizar a Mochi.", 250L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_14", "Traje elegante", "Prenda para personalizar a Mochi.", 120L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_15", "Vestido floral", "Prenda para personalizar a Mochi.", 80L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_16", "Poncho", "Prenda para personalizar a Mochi.", 60L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_17", "Impermeable", "Prenda para personalizar a Mochi.", 50L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_18", "Pijama estrellas", "Prenda para personalizar a Mochi.", 70L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_19", "Chaleco explorador", "Prenda para personalizar a Mochi.", 85L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_20", "Traje robot", "Prenda para personalizar a Mochi.", 300L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_21", "Uniforme marinero", "Prenda para personalizar a Mochi.", 75L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_22", "Ropa festival", "Prenda para personalizar a Mochi.", 100L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_23", "Capa lunar", "Prenda para personalizar a Mochi.", 350L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_24", "Traje detective", "Prenda para personalizar a Mochi.", 110L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_25", "Bata científica", "Prenda para personalizar a Mochi.", 80L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_26", "Delantal chef", "Prenda para personalizar a Mochi.", 40L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_27", "Traje pirata", "Prenda para personalizar a Mochi.", 150L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_28", "Capa mago", "Prenda para personalizar a Mochi.", 180L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_29", "Traje samurái", "Prenda para personalizar a Mochi.", 220L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_30", "Ropa urbana", "Prenda para personalizar a Mochi.", 65L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_31", "Sudadera gato", "Prenda para personalizar a Mochi.", 55L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_32", "Pijama dinosaurio", "Prenda para personalizar a Mochi.", 90L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_33", "Chaqueta denim", "Prenda para personalizar a Mochi.", 70L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_34", "Traje jardín", "Prenda para personalizar a Mochi.", 60L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_35", "Traje astronauta dorado", "Prenda para personalizar a Mochi.", 650L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_36", "Armadura cristal", "Prenda para personalizar a Mochi.", 800L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_37", "Traje príncipe", "Prenda para personalizar a Mochi.", 200L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_38", "Traje princesa", "Prenda para personalizar a Mochi.", 200L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_39", "Capa galaxia", "Prenda para personalizar a Mochi.", 900L, ShopCategory.ROPA, false, "Prenda equipable"),
        ShopItem("v2_ropa_40", "Traje celestial", "Prenda para personalizar a Mochi.", 1200L, ShopCategory.ROPA, false, "Prenda equipable")
    )
    const val FREE_SHIRT = "v2_ropa_01"
    private val localSkins = listOf(
        ShopItem("v2_skin_04", "Cristal", "Apariencia especial para Mochi.", 250L, ShopCategory.SKIN, false, "Skin equipable"),
        ShopItem("v2_skin_05", "Fuego", "Apariencia especial para Mochi.", 350L, ShopCategory.SKIN, false, "Skin equipable"),
        ShopItem("v2_skin_06", "Hielo", "Apariencia especial para Mochi.", 350L, ShopCategory.SKIN, false, "Skin equipable"),
        ShopItem("v2_skin_07", "Fantasma", "Apariencia especial para Mochi.", 400L, ShopCategory.SKIN, false, "Skin equipable"),
        ShopItem("v2_skin_08", "Dragón", "Apariencia especial para Mochi.", 750L, ShopCategory.SKIN, false, "Skin equipable"),
        ShopItem("v2_skin_09", "Celestial", "Apariencia especial para Mochi.", 1200L, ShopCategory.SKIN, false, "Skin equipable"),
        ShopItem("v2_skin_10", "Galaxia", "Apariencia especial para Mochi.", 1500L, ShopCategory.SKIN, false, "Skin equipable"),
        ShopItem("v2_skin_14", "Aurora", "Apariencia especial para Mochi.", 2500L, ShopCategory.SKIN, false, "Skin equipable")
    )
    private val streakSkins = linkedMapOf("v2_skin_01" to 30, "v2_skin_02" to 100, "v2_skin_03" to 365)
    private val milestoneSkins = listOf(
        ShopItem("v2_skin_01", "Estudiante ejemplar", "Recompensa por constancia.", 0L, ShopCategory.SKIN, false, "Racha de 30 días"),
        ShopItem("v2_skin_02", "Estelar", "Recompensa por constancia.", 0L, ShopCategory.SKIN, false, "Racha de 100 días"),
        ShopItem("v2_skin_03", "Aniversario", "Recompensa por constancia.", 0L, ShopCategory.SKIN, false, "Racha de 365 días")
    )
    const val FREE_HAIR = "v2_cabello_01"
    private val localHair = listOf(
        ShopItem("v2_cabello_01", "Cabello · Básico", "Peinado para personalizar a Mochi.", 0L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_02", "Cabello · Mechón", "Peinado para personalizar a Mochi.", 15L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_03", "Cabello · Rizos cortos", "Peinado para personalizar a Mochi.", 25L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_04", "Cabello · Rizos largos", "Peinado para personalizar a Mochi.", 40L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_05", "Cabello · Flequillo recto", "Peinado para personalizar a Mochi.", 20L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_06", "Cabello · Flequillo lateral", "Peinado para personalizar a Mochi.", 20L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_07", "Cabello · Coleta", "Peinado para personalizar a Mochi.", 25L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_08", "Cabello · Dos coletas", "Peinado para personalizar a Mochi.", 35L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_09", "Cabello · Puntas anime", "Peinado para personalizar a Mochi.", 60L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_10", "Cabello · Ondas", "Peinado para personalizar a Mochi.", 30L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_11", "Cabello · Trenza", "Peinado para personalizar a Mochi.", 35L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_12", "Cabello · Moño", "Peinado para personalizar a Mochi.", 25L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_13", "Cabello · Mohicano", "Peinado para personalizar a Mochi.", 45L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_14", "Cabello · Corte tazón", "Peinado para personalizar a Mochi.", 20L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_15", "Cabello · Cabello nube", "Peinado para personalizar a Mochi.", 80L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_16", "Cabello · Cabello fuego", "Peinado para personalizar a Mochi.", 150L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_17", "Cabello · Cabello hielo", "Peinado para personalizar a Mochi.", 150L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_18", "Cabello · Cabello estrella", "Peinado para personalizar a Mochi.", 180L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_19", "Cabello · Puntas doradas", "Peinado para personalizar a Mochi.", 120L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_20", "Cabello · Rizos arcoíris", "Peinado para personalizar a Mochi.", 200L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_21", "Cabello · Melena", "Peinado para personalizar a Mochi.", 55L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_22", "Cabello · Trenzas dobles", "Peinado para personalizar a Mochi.", 50L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_23", "Cabello · Cabello cristal", "Peinado para personalizar a Mochi.", 250L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_24", "Cabello · Cabello lunar", "Peinado para personalizar a Mochi.", 350L, ShopCategory.ACCESORIO, false, "Peinado equipable"),
        ShopItem("v2_cabello_25", "Cabello · Cabello galaxia", "Peinado para personalizar a Mochi.", 500L, ShopCategory.ACCESORIO, false, "Peinado equipable")
    )
    fun isHair(id: String) = localHair.any { it.catalogId == id }
    val items: List<ShopItem> = ShopCatalog.items.filter {
        !it.consumable && (it.category in setOf(ShopCategory.SKIN, ShopCategory.ROPA, ShopCategory.ACCESORIO) || it.catalogId == PALETTE_ID)
    } + localClothes + localSkins + milestoneSkins + localHair + ShopItem(FREE_SHIRT, "Camiseta básica", "Prenda inicial gratuita.", 0L, ShopCategory.ROPA, false, "Disponible desde el inicio")
    fun byId(id: String): ShopItem? = items.firstOrNull { it.catalogId == id }

    // Preserve earlier guest purchases for equivalent accessories without charging twice.
    val legacyAliases = mapOf(
        "accesorio_brote_mochi" to "v2_accesorio_15",
        "accesorio_gafas_estudio" to "v2_accesorio_02"
    )

    fun owns(progress: GuestProgress, id: String): Boolean =
        byId(id) != null && (id == FREE_SHIRT || id == FREE_HAIR || streakSkins[id]?.let { progress.dailyKoins.longest >= it } == true || id in progress.sharedCosmeticCosts ||
            legacyAliases[id]?.let { it in progress.ownedAccessories } == true)
}
