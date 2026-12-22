package com.example.ui.screens

import com.example.data.model.ShopCatalog

/** Store just one catalog identifier per profile, independent of the wallet. */
internal class ShopGoal(
    owner: String,
    private val read: (String) -> String?,
    private val write: (String, String?) -> Unit
) {
    private val key = "goal:$owner"

    init { require(owner.isNotBlank()) }

    fun current(): String? = read(key)?.let { ShopCatalog.byId(it)?.catalogId }

    fun select(id: String?): String? {
        require(id == null || ShopCatalog.byId(id) != null)
        write(key, id)
        return id
    }
}
