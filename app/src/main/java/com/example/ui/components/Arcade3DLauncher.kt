package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.app.ActivityManager
import android.content.ComponentName
import android.os.SystemClock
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
    private var lastLaunchAt: Long? = null
    private fun component(context: Context) =
        ComponentName(context.packageName, "com.example.arcade.ArcadeActivity")

    fun available(context: Context, game: Arcade3DGame): Boolean {
        val memory = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        return runCatching {
            val info = ActivityManager.MemoryInfo().also { memory.getMemoryInfo(it) }
            if (info.totalMem <= 0L || info.lowMemory || KianiPerformancePolicy.lightweight(memory.isLowRamDevice, info.totalMem, false)) return false
            context.packageManager.getActivityInfo(component(context), 0)
            context.assets.open("arcade/${game.id}.pck").use { true }
        }.getOrDefault(false)
    }

    @Synchronized
    fun launch(context: Context, game: Arcade3DGame): Boolean {
        // A rapid double tap must not instantiate a second native engine.
        val now = SystemClock.elapsedRealtime()
        if (lastLaunchAt?.let { now - it < 900L } == true) return true
        if (!available(context, game)) return false
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        return runCatching {
            val memory = ActivityManager.MemoryInfo()
            manager.getMemoryInfo(memory)
            if (memory.lowMemory) return false
            context.startActivity(Intent().setComponent(component(context))
                .putExtra("game", game.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            lastLaunchAt = now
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
        if (error) Text("No pudimos abrir el juego 3D. Intenta de nuevo o usa el arcade ligero.", color = MaterialTheme.colorScheme.error)
    }
}
