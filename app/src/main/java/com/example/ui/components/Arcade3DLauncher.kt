package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.app.ActivityManager
import android.content.ComponentName

/** No engine initialization on home. Only internal packaged game IDs are accepted. */
internal enum class Arcade3DGame(val id: String, val title: String) {
    OBBY("obby", "Mochi Obby"), CITY("city", "Ciudad Kiani"), FARM("farm", "Granja Mochi")
}

internal object Arcade3DLauncher {
    private fun component(context: Context) =
        ComponentName(context.packageName, "com.example.arcade.ArcadeActivity")

    fun available(context: Context, game: Arcade3DGame): Boolean {
        val memory = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        if (memory.isLowRamDevice) return false
        return runCatching {
            context.packageManager.getActivityInfo(component(context), 0)
            context.assets.open("arcade/${game.id}.pck").use { true }
        }.getOrDefault(false)
    }

    fun launch(context: Context, game: Arcade3DGame): Boolean {
        if (!available(context, game)) return false
        return runCatching {
            context.startActivity(Intent().setComponent(component(context))
                .putExtra("game", game.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }
}
