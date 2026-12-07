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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import java.security.MessageDigest
import com.example.data.local.KianiDatabase
import com.example.data.local.KianiEducationRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

internal enum class Arcade3DGame(val id: String, val title: String) {
    OBBY("obby", "Mochi Obby"), CITY("city", "Ciudad Kiani"),
    FARM("farm", "Granja Mochi"), TYCOON("tycoon", "Mochi Tycoon"),
    HEIST("heist", "Mochi Heist · Estuario de las Luces")
}

internal enum class ArcadeLaunchResult(val feedback: String?) {
    OPENED(null),
    BUSY(null),
    SIGN_IN("Vuelve a iniciar sesión con Google para abrir esta aventura."),
    MISSING_PACK("Esta aventura no está instalada en esta versión."),
    LOW_MEMORY("El dispositivo tiene poca memoria disponible. Cierra otras aplicaciones e inténtalo de nuevo."),
    FAILED("No se pudo abrir la aventura. Intenta de nuevo.")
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
    fun launch(context: Context, game: Arcade3DGame, profileId: String): ArcadeLaunchResult {
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
        if (uid == null || uid != profileId) return ArcadeLaunchResult.SIGN_IN
        return launchVerified(context, game, uid)
    }

    suspend fun launchLocal(context: Context, game: Arcade3DGame, profileId: String): ArcadeLaunchResult {
        val uid = try { KianiEducationRepository(KianiDatabase.open(context)).activeAccount() }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { return ArcadeLaunchResult.FAILED }
        if (uid == null || uid != profileId) return ArcadeLaunchResult.FAILED
        return launchVerified(context, game, uid)
    }

    @Synchronized
    private fun launchVerified(context: Context, game: Arcade3DGame, uid: String): ArcadeLaunchResult {
        val scope = saveScope(uid) ?: return ArcadeLaunchResult.SIGN_IN
        if (!packaged(context, game)) return ArcadeLaunchResult.MISSING_PACK
        val now = SystemClock.elapsedRealtime()
        if (lastLaunchAt?.let { now - it < 900L } == true) return ArcadeLaunchResult.BUSY
        // No fixed RAM-tier ban. Refuse an engine launch only under actual critical memory pressure.
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return ArcadeLaunchResult.FAILED
        val memory = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
        if (memory.lowMemory) return ArcadeLaunchResult.LOW_MEMORY
        return runCatching {
            context.startActivity(Intent().setComponent(component(context))
                .putExtra("game", game.id).putExtra("save_scope", scope)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
            lastLaunchAt = now
            ArcadeLaunchResult.OPENED
        }.getOrDefault(ArcadeLaunchResult.FAILED)
    }
}

@Composable
internal fun Arcade3DSection(profileId: String, independentMode: Boolean = false) {
    val context = LocalContext.current
    val availableGames = remember(context) {
        Arcade3DGame.entries.filter { Arcade3DLauncher.packaged(context, it) }.toSet()
    }
    var feedback by remember(profileId) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Arcade3DMenu(availableGames, feedback) { game ->
        scope.launch {
            feedback = (if (independentMode) Arcade3DLauncher.launchLocal(context, game, profileId)
                else Arcade3DLauncher.launch(context, game, profileId)).feedback
        }
    }
}

@Composable
internal fun Arcade3DMenu(
    availableGames: Set<Arcade3DGame>,
    feedback: String?,
    onLaunch: (Arcade3DGame) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Aventuras 3D", style = MaterialTheme.typography.titleLarge)
        if (availableGames.size < Arcade3DGame.entries.size) {
            Text("Las aventuras sin instalar aparecerán habilitadas cuando sus juegos estén incluidos.",
                style = MaterialTheme.typography.bodyMedium)
        }
        Arcade3DGame.entries.forEach { game ->
            OutlinedButton(
                onClick = { onLaunch(game) },
                enabled = game in availableGames,
                modifier = Modifier.fillMaxWidth().testTag("arcade_3d_${game.id}")
            ) { Text(game.title) }
        }
        if (feedback != null) {
            Text(feedback, color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}
