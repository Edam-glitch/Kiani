package com.example.ui.screens

import android.content.Context

internal fun Context.shopGoal(owner: String): ShopGoal {
    val preferences = getSharedPreferences("kiani_shop_goals", Context.MODE_PRIVATE)
    return ShopGoal(
        owner,
        read = { key -> preferences.all[key] as? String },
        write = { key, value ->
            val editor = preferences.edit()
            if (value == null) editor.remove(key) else editor.putString(key, value)
            editor.apply()
        }
    )
}
