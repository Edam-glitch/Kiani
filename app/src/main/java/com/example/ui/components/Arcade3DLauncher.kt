package com.example.ui.components

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import java.security.MessageDigest

internal enum class Arcade3DGame(val id: String, val title: String) {
    OBBY("obby", "Mochi Obby"), CITY("city", "Ciudad Kiani"),
    FARM("farm", "Granja Mochi"), TYCOON("tycoon", "Mochi Tycoon"),
    HEIST("heist", "Mochi Heist · Estuario de las Luces")
}

internal object Arcade3DLauncher {
    private var lastLaunchAt: Long? = null

    internal fun saveScope(uid: String): String? {
        if (uid.isBlank() || uid.length > 128) return null
        // Preserve the original per-account namespace from the recovered host.
        return MessageDigest.getInstance("SHA-256")
            .digest(("kiani-arcade-profile-v1:" + uid).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 255) }
    }

    private fun component(context: Context) =
        ComponentName(context.packageName, "com.example.arcade.ArcadeActivity")

    fun packaged(context: Context, game: Arcade3DGame): Boolean = runCatching {
        context.packageManager.getActivityInfo(component(context), 0)
        context.assets.open("arcade/${game.id}.pck").use { it.read() >= 0 }
    }.getOrDefault(false)

    @Synchronized
    fun launch(context: Context, game: Arcade3DGame, profileId: String): Boolean {
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
        if (uid == null || uid != profileId) return false
        val scope = saveScope(uid) ?: return false
        if (!packaged(context, game)) return false
        val now = SystemClock.elapsedRealtime()
        if (lastLaunchAt?.let { now - it < 900L } == true) return false
        // No fixed RAM-tier ban. Refuse an engine launch only under actual critical memory pressure.
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        val memory = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
        if (memory.lowMemory) return false
        return runCatching {
            context.startActivity(Intent().setComponent(component(context))
                .putExtra("game", game.id).putExtra("save_scope", scope)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
            lastLaunchAt = now
            true
        }.getOrDefault(false)
    }
}

@Composable
internal fun Arcade3DSection(profileId: String) {
    val context = LocalContext.current
    val games = remember(context) { Arcade3DGame.entries.filter { Arcade3DLauncher.packaged(context, it) } }
    if (games.isEmpty()) return
    var failed by remember(profileId) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Aventuras 3D", style = MaterialTheme.typography.titleLarge)
        Text("Juegos locales, con progreso independiente de tus Koins.",
            style = MaterialTheme.typography.bodyMedium)
        games.forEach { game ->
            OutlinedButton(
                onClick = { failed = !Arcade3DLauncher.launch(context, game, profileId) },
                modifier = Modifier.fillMaxWidth().testTag("arcade_3d_${game.id}")
            ) { Text(game.title) }
        }
        if (failed) Text("No se pudo abrir la aventura. Comprueba tu sesión y los recursos disponibles e inténtalo de nuevo.",
            color = MaterialTheme.colorScheme.error)
    }
}
