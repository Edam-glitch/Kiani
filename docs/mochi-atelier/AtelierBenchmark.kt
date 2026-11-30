package com.example.ui.components.atelier

import org.json.JSONObject
import java.io.File
import kotlin.system.measureNanoTime

fun main(args: Array<String>) {
    val json = JSONObject(File(args.single()).readText())
    val rows = json.getJSONArray("items")
    val items = List(rows.length()) { index ->
        val item = rows.getJSONObject(index)
        val category = item.getString("category")
        AtelierItem(item.getString("id"), item.getString("name"),
            requireNotNull(atelierSlot(category, item.getString("slot"))), item.getString("rarity"), category)
    }
    val catalog = AtelierCatalog(items, emptyList())
    val queries = listOf("gafas cuadradas", "espalda", "camiseta", "telescopio", "pelo", "azul", "estelar", "")
    var shown = 0
    fun query(index: Int) {
        shown += catalog.search(queries[index % queries.size], null, null, emptySet(), false,
            if (index % 2 == 0) AtelierSort.NAME else AtelierSort.RELEVANCE).size
    }
    repeat(10_000) { query(it) }
    val samples = LongArray(30_000) { index -> measureNanoTime { query(index) } }.sortedArray()
    println("items=${items.size}, warmup=10000, samples=${samples.size}, renderedResults=$shown")
    println("median_us=${samples[15_000] / 1_000.0}, p95_us=${samples[28_499] / 1_000.0}")
}
