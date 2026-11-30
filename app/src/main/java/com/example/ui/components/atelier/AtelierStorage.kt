package com.example.ui.components.atelier

import android.content.Context
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

internal fun readAtelierCatalog(context: Context, official: List<ShopItem>): AtelierCatalog {
    val root = JSONObject(context.assets.open("mochi/atelier_catalog.json")
        .bufferedReader().use { it.readText() })
    require(root.getInt("version") == 1)
    val canonical = official.mapTo(hashSetOf()) { it.catalogId }
    val aliases = mapOf(
        "v2_ropa_04" to "ropa_basica",
        "v2_accesorio_02" to "accesorio_gafas_estudio",
        "v2_accesorio_15" to "accesorio_brote_mochi",
    ).filterValues { it in canonical }
    val entries = root.getJSONArray("items")
    val items = List(entries.length()) { index ->
        val item = entries.getJSONObject(index)
        val category = item.getString("category")
        val plannedId = item.getString("id")
        AtelierItem(aliases[plannedId] ?: plannedId, item.getString("name"),
            requireNotNull(atelierSlot(category, item.getString("slot"))),
            item.getString("rarity"), category)
    }
    val authoredIds = items.mapTo(hashSetOf()) { it.id }
    val additions = official.filterNot { it.consumable || it.catalogId in authoredIds }.mapNotNull { item ->
        val slot = when (item.category) {
            ShopCategory.SKIN -> AtelierSlot.BODY
            ShopCategory.ROPA -> AtelierSlot.GARMENT
            ShopCategory.ACCESORIO -> when (item.catalogId) {
                "accesorio_gafas_estudio" -> AtelierSlot.FACE
                "accesorio_brote_mochi" -> AtelierSlot.HEAD
                else -> null
            }
            else -> null
        } ?: return@mapNotNull null
        AtelierItem(item.catalogId, item.name, slot, category = item.category.key)
    }
    val source = root.getJSONArray("collections")
    val collections = List(source.length()) { index ->
        val row = source.getJSONObject(index)
        val ids = row.getJSONArray("itemIds")
        AtelierCollection(row.getString("id"), row.getString("name"),
            (0 until ids.length()).mapTo(linkedSetOf()) { position ->
                val plannedId = ids.getString(position)
                aliases[plannedId] ?: plannedId
            })
    }
    return AtelierCatalog(items + additions, collections)
}

internal class AtelierLooksStore(context: Context, profile: String) {
    private val key = MessageDigest.getInstance("SHA-256")
        .digest("kiani-atelier-v1:$profile".toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it.toInt() and 255) }
    private val prefs = context.getSharedPreferences("kiani_atelier_v1_$key", Context.MODE_PRIVATE)

    fun read(catalog: AtelierCatalog): List<AtelierLook> {
        val data = prefs.getString("looks", null) ?: return emptyList()
        require(data.length <= 8_192)
        val root = JSONObject(data)
        require(root.getInt("version") == 1)
        val rows = root.getJSONArray("looks")
        require(rows.length() <= LIMIT)
        return List(rows.length()) { index ->
            val row = rows.getJSONObject(index)
            AtelierLook(AtelierSlot.entries.mapNotNull { slot ->
                row.optString(slot.name).takeIf(String::isNotBlank)?.let { slot to it }
            }.toMap()).requireCatalog(catalog)
        }
    }

    fun write(looks: List<AtelierLook>, catalog: AtelierCatalog) {
        require(looks.size <= LIMIT)
        val rows = JSONArray()
        looks.forEach { look ->
            val row = JSONObject()
            look.requireCatalog(catalog).layers.forEach { (slot, id) -> row.put(slot.name, id) }
            rows.put(row)
        }
        require(prefs.edit().putString("looks", JSONObject().put("version", 1).put("looks", rows).toString()).commit()) {
            "No se guardaron los conjuntos."
        }
    }

    companion object { const val LIMIT = 8 }
}
