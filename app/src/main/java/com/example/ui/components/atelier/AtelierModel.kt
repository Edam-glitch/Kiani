package com.example.ui.components.atelier

import java.text.Normalizer
import java.util.Locale

internal enum class AtelierSlot(val label: String) {
    BODY("Piel y color"), HAIR("Peinado"), GARMENT("Ropa"),
    HEAD("Cabeza"), FACE("Cara"), NECK("Cuello"), BACK("Espalda"),
    ROOM("Escenografía"), EMOTE("Emote")
}

internal data class AtelierItem(
    val id: String,
    val name: String,
    val slot: AtelierSlot,
    val rarity: String = "",
    val category: String = "",
)

internal data class AtelierCollection(val id: String, val name: String, val items: Set<String>)

internal data class AtelierCatalog(val items: List<AtelierItem>, val collections: List<AtelierCollection>) {
    val byId = items.associateBy { it.id }
    private val searchTerms = items.associate { item ->
        item.id to normalized("${item.name} ${item.slot.label} ${item.category} ${item.rarity}")
    }
    private val alphabetical = items.sortedBy { normalized(it.name) }

    init {
        require(byId.size == items.size)
        require(collections.map { it.id }.distinct().size == collections.size)
        require(collections.all { byId.keys.containsAll(it.items) })
    }

    fun search(
        query: String,
        slot: AtelierSlot?,
        collection: AtelierCollection?,
        owned: Set<String>,
        ownedOnly: Boolean,
        sort: AtelierSort = AtelierSort.RELEVANCE,
    ): List<AtelierItem> {
        val words = normalized(query).split(' ').filter(String::isNotBlank)
        val source = when (sort) {
            AtelierSort.RELEVANCE -> items
            AtelierSort.NAME -> alphabetical
        }
        return source.filter { item ->
            (slot == null || item.slot == slot) &&
                (collection == null || item.id in collection.items) &&
                (!ownedOnly || item.id in owned) &&
                words.all { it in searchTerms.getValue(item.id) }
        }
    }
}

internal enum class AtelierSort(val label: String) { RELEVANCE("Orden del catálogo"), NAME("Nombre") }

internal data class AtelierLook(val layers: Map<AtelierSlot, String> = emptyMap()) {
    fun tryOn(item: AtelierItem): AtelierLook {
        val conflicts = when {
            item.id in sealedHeadgear -> setOf(AtelierSlot.HAIR, AtelierSlot.FACE)
            item.slot in hiddenBySealedHeadgear && layers[AtelierSlot.HEAD] in sealedHeadgear -> setOf(AtelierSlot.HEAD)
            else -> emptySet()
        }
        return copy(layers = layers.minus(conflicts) + (item.slot to item.id))
    }

    fun remove(slot: AtelierSlot) = copy(layers = layers - slot)

    fun requireCatalog(catalog: AtelierCatalog): AtelierLook {
        val valid = AtelierSlot.entries.mapNotNull { slot ->
            catalog.byId[layers[slot]]?.takeIf { it.slot == slot }
        }
        // Restore in anatomical order so opaque headgear remains authoritative.
        return valid.sortedBy { if (it.slot == AtelierSlot.HEAD) AtelierSlot.entries.size else it.slot.ordinal }
            .fold(AtelierLook()) { look, item -> look.tryOn(item) }
    }

    companion object {
        val accessorySlots = listOf(AtelierSlot.BACK, AtelierSlot.NECK, AtelierSlot.FACE, AtelierSlot.HEAD)
        private val hiddenBySealedHeadgear = setOf(AtelierSlot.HAIR, AtelierSlot.FACE)
        private val sealedHeadgear = setOf("v2_accesorio_16", "v2_accesorio_17", "v2_accesorio_18")
    }
}

internal fun atelierSlot(category: String, slot: String): AtelierSlot? = when (category) {
    "skin", "color" -> AtelierSlot.BODY
    "cabello" -> AtelierSlot.HAIR
    "ropa" -> AtelierSlot.GARMENT
    "mueble" -> AtelierSlot.ROOM
    "emote" -> AtelierSlot.EMOTE
    "accesorio" -> when (slot) {
        "cabeza" -> AtelierSlot.HEAD
        "cara" -> AtelierSlot.FACE
        "cuello" -> AtelierSlot.NECK
        "espalda" -> AtelierSlot.BACK
        else -> null
    }
    else -> null
}

private val combiningMarks = Regex("\\p{M}+")
private fun normalized(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(combiningMarks, "").lowercase(Locale.ROOT).trim()
