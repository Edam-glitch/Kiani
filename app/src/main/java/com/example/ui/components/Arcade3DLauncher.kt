package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.app.ActivityManager
import android.content.ComponentName
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** No engine initialization on home. Only internal packaged game IDs are accepted. */
internal enum class Arcade3DGame(val id: String, val title: String) {
    OBBY("obby", "Mochi Obby"), CITY("city", "Ciudad Kiani"), FARM("farm", "Granja Mochi"), TYCOON("tycoon", "Mochi Tycoon")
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

@Composable
internal fun Arcade3DSection() {
    val context = LocalContext.current
    val games = remember(context) { Arcade3DGame.entries.filter { Arcade3DLauncher.available(context, it) } }
    var error by remember { mutableStateOf(false) }
    if (games.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Aventuras 3D · experimental", style = MaterialTheme.typography.titleLarge)
        games.forEach { game ->
            OutlinedButton(onClick = { error = !Arcade3DLauncher.launch(context, game) },
                modifier = Modifier.fillMaxWidth()) { Text(game.title) }
        }
        if (error) Text("No pudimos abrir el juego. Puedes usar el arcade ligero.", color = MaterialTheme.colorScheme.error)
    }
}
