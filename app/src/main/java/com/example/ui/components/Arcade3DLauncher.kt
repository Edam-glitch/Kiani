package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.content.ComponentName
import android.os.SystemClock
import java.security.MessageDigest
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
    OBBY("obby", "Mochi Obby"), RACING("racing", "Mochi Racing"), ROBOT_ARENA("robot-arena", "Arena de robots · prueba"), CITY("city", "Ciudad Kiani"), FARM("farm", "Granja Mochi"), TYCOON("tycoon", "Mochi Tycoon")
}

internal object Arcade3DLauncher {
    private var lastLaunchAt: Long? = null
    private var lastGame: Arcade3DGame? = null
    private var lastScope: String? = null
    private fun component(context: Context) =
        ComponentName(context.packageName, "com.example.arcade.ArcadeActivity")

    private fun resourcesAllowLaunch(context: Context, game: Arcade3DGame): Boolean =
        MochiGameCompatibility.message(MochiGameCompatibility.status(context, game.id)) == null

    private fun packaged(context: Context, game: Arcade3DGame): Boolean = runCatching {
        context.packageManager.getActivityInfo(component(context), 0)
        context.assets.open("arcade/${game.id}.pck").use { it.read() >= 0 }
    }.getOrDefault(false)

    fun available(context: Context, game: Arcade3DGame): Boolean =
        resourcesAllowLaunch(context, game) && packaged(context, game)

    fun packagedGames(context: Context): List<Arcade3DGame> =
        Arcade3DGame.entries.filter { packaged(context, it) }

    @Synchronized
    fun launch(context: Context, game: Arcade3DGame, profileId: String): Boolean {
        if (profileId.isBlank()) return false
        val scope = MessageDigest.getInstance("SHA-256")
            .digest(("kiani-arcade-profile-v1:" + profileId).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 255) }
        // A rapid double tap must not instantiate a second native engine.
        val now = SystemClock.elapsedRealtime()
        if (lastLaunchAt?.let { now - it < 900L } == true) return lastGame == game && lastScope == scope
        if (!available(context, game)) return false
        return runCatching {
            if (!resourcesAllowLaunch(context, game)) return false
            context.startActivity(Intent().setComponent(component(context))
                .putExtra("game", game.id).putExtra("save_scope", scope).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            lastLaunchAt = now
            lastGame = game
            lastScope = scope
            true
        }.getOrDefault(false)
    }
}

@Composable
internal fun Arcade3DSection(profileId: String) {
    val context = LocalContext.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val packaged = remember(context) { Arcade3DLauncher.packagedGames(context).filter { it == Arcade3DGame.OBBY || it == Arcade3DGame.RACING || it == Arcade3DGame.ROBOT_ARENA } }
    var refresh by remember { mutableIntStateOf(0) }
    val statuses = remember(context, lifecycleState, packaged, refresh) {
        packaged.associateWith { MochiGameCompatibility.status(context, it.id) }
    }
    var error by remember { mutableStateOf(false) }
    if (packaged.isEmpty() || profileId.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Aventuras 3D · experimental", style = MaterialTheme.typography.titleLarge)
        packaged.forEach { game ->
            val reason = MochiGameCompatibility.message(statuses.getValue(game))
            OutlinedButton(onClick = { error = !Arcade3DLauncher.launch(context, game, profileId); refresh++ },
                enabled = reason == null && lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
                modifier = Modifier.fillMaxWidth()) { Text(game.title) }
            if (reason != null) Text(reason, style = MaterialTheme.typography.bodySmall)
        }
        if (statuses.values.any { it == com.example.data.model.MochiGameDevicePolicy.Status.TEMPORARILY_UNAVAILABLE })
            TextButton(onClick = { refresh++ }) { Text("Volver a comprobar") }
        if (error) Text("No pudimos abrir el juego 3D. Comprueba los requisitos de tu dispositivo.", color = MaterialTheme.colorScheme.error)
    }
}
