package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.app.ActivityManager
import android.content.ComponentName
import android.os.SystemClock
import com.example.data.preferences.LocalProfileScope
import android.os.PowerManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** No engine initialization on home. Only internal packaged game IDs are accepted. */
internal enum class Arcade3DGame(val id: String, val title: String) {
    OBBY("obby", "Mochi Obby"), CITY("city", "Ciudad Kiani"), FARM("farm", "Granja Mochi"), TYCOON("tycoon", "Mochi Tycoon"),
    HEIST("heist", "Mochi Heist · Estuario de las Luces")
}

internal object Arcade3DLauncher {
    private var lastLaunchAt: Long? = null
    private var lastGame: Arcade3DGame? = null
    private var lastScope: String? = null
    private fun component(context: Context) =
        ComponentName(context.packageName, "com.example.arcade.ArcadeActivity")

    private fun resourcesAllowLaunch(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val info = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
        KianiPerformancePolicy.allowNativeArcade(
            manager.isLowRamDevice, info.totalMem, info.availMem, info.lowMemory,
            power?.isPowerSaveMode == true
        )
    }.getOrDefault(false)

    private fun packaged(context: Context, game: Arcade3DGame): Boolean = runCatching {
        context.packageManager.getActivityInfo(component(context), 0)
        context.assets.open("arcade/${game.id}.pck").use { it.read() >= 0 }
    }.getOrDefault(false)

    fun available(context: Context, game: Arcade3DGame): Boolean =
        resourcesAllowLaunch(context) && packaged(context, game)

    fun packagedGames(context: Context): List<Arcade3DGame> =
        Arcade3DGame.entries.filter { packaged(context, it) }

    @Synchronized
    fun launch(context: Context, game: Arcade3DGame, profileId: String, guest: Boolean = false): Boolean {
        if (profileId.isBlank()) return false
        val identity = runCatching { if (guest) LocalProfileScope.Guest else LocalProfileScope.Google(profileId) }.getOrNull() ?: return false
        val scope = identity.arcadeNamespace
        // A rapid double tap must not instantiate a second native engine.
        val now = SystemClock.elapsedRealtime()
        if (lastLaunchAt?.let { now - it < 900L } == true) return lastGame == game && lastScope == scope
        if (!available(context, game)) return false
        return runCatching {
            if (!resourcesAllowLaunch(context)) return false
            context.startActivity(Intent().setComponent(component(context))
                .putExtra("game", game.id).putExtra("save_scope", scope).putExtra("guest", guest).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            lastLaunchAt = now
            lastGame = game
            lastScope = scope
            true
        }.getOrDefault(false)
    }
}

@Composable
internal fun Arcade3DSection(profileId: String, guest: Boolean = false) {
    val context = LocalContext.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val packaged = remember(context) { Arcade3DLauncher.packagedGames(context) }
    var retry by remember(profileId, guest) { mutableIntStateOf(0) }
    val games = remember(context, lifecycleState, packaged, retry) {
        if (lifecycleState.isAtLeast(Lifecycle.State.RESUMED)) packaged.filter { Arcade3DLauncher.available(context, it) }
        else emptyList()
    }
    var error by remember(profileId, guest) { mutableStateOf(false) }
    if (profileId.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Aventuras 3D · experimental", style = MaterialTheme.typography.titleLarge)
        if (packaged.isEmpty()) Text("Los juegos 3D no están incluidos en esta compilación. El arcade ligero sigue disponible.", style = MaterialTheme.typography.bodySmall)
        else if (games.isEmpty()) {
            Text("El modo 3D necesita más memoria disponible y el ahorro de batería desactivado. Puedes jugar en el arcade ligero.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { error = false; retry++ }, modifier = Modifier.fillMaxWidth()) { Text("Comprobar recursos de nuevo") }
        }
        games.forEach { game ->
            OutlinedButton(onClick = { error = !Arcade3DLauncher.launch(context, game, profileId, guest) },
                modifier = Modifier.fillMaxWidth()) { Text(game.title) }
        }
        if (error) {
            Text("No pudimos abrir el juego 3D. Intenta de nuevo o usa el arcade ligero.", color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { error = false; retry++ }) { Text("Comprobar disponibilidad") }
        }
    }
}
