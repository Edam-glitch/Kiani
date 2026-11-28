package com.example.data.model

/** Actual meshes implemented by the pinned original Tamagochi Wearable and RoomKeepsake components. */
object MochiOriginalCosmetics {
    private val wearables = mapOf(
        "accesorio_brote_mochi" to "sprout-crown",
        "accesorio_lazo_estrella" to "star-ribbon",
        "accesorio_colgante_lunar" to "moon-charm"
    )
    private val decorations = mapOf(
        "decoracion_habitacion" to "memory-lantern",
        "decoracion_mini_jardin" to "tiny-garden",
        "decoracion_movil_suenos" to "dream-mobile"
    )
    fun wearable(id: String?): String? = wearables[id]
    fun decor(id: String?): String? = decorations[id]
    fun supports(id: String?): Boolean = wearable(id) != null || decor(id) != null

    val newItems = listOf(
        ShopItem("accesorio_lazo_estrella", "Lazo estelar", "Lazo rosa con detalle dorado.", 45L,
            ShopCategory.ACCESORIO, false, "Accesorio 3D equipable"),
        ShopItem("accesorio_colgante_lunar", "Colgante lunar", "Media luna dorada para Mochi.", 60L,
            ShopCategory.ACCESORIO, false, "Accesorio 3D equipable"),
        ShopItem("decoracion_mini_jardin", "Mini jardín", "Tres flores para la habitación.", 55L,
            ShopCategory.DECORACION, false, "Decoración 3D equipable"),
        ShopItem("decoracion_movil_suenos", "Móvil de sueños", "Adorno colgante con tres estrellas.", 70L,
            ShopCategory.DECORACION, false, "Decoración 3D equipable")
    )
}
