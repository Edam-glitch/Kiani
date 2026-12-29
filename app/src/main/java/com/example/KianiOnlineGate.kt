package com.example

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.Flow

// INTERNET alone includes captive portals. VALIDATED requires Android to confirm connectivity.
internal fun internetIsValidated(hasInternet: Boolean, validated: Boolean): Boolean =
    hasInternet && validated

private fun NetworkCapabilities?.isValidatedInternet(): Boolean = internetIsValidated(
    this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true,
    this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
)

internal fun hasValidatedInternet(context: Context): Boolean = runCatching {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    manager.getNetworkCapabilities(manager.activeNetwork).isValidatedInternet()
}.getOrDefault(false)

/** Also protects separate Godot activities when the main Compose screen is not visible. */
internal fun closeActivityWithoutInternet(activity: Activity): AutoCloseable {
    val manager = activity.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    fun close() = activity.runOnUiThread { if (!activity.isFinishing) activity.finish() }
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            if (!caps.isValidatedInternet()) close()
        }
        override fun onLost(network: Network) {
            if (!hasValidatedInternet(activity)) close()
        }
    }
    manager.registerDefaultNetworkCallback(callback)
    if (!hasValidatedInternet(activity)) close()
    return AutoCloseable { runCatching { manager.unregisterNetworkCallback(callback) } }
}

private fun validatedConnectionFlow(context: Context): Flow<Boolean?> = callbackFlow<Boolean?> {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            trySend(caps.isValidatedInternet())
        }
        override fun onLost(network: Network) {
            trySend(hasValidatedInternet(context))
        }
    }
    manager.registerDefaultNetworkCallback(callback)
    trySend(hasValidatedInternet(context))
    awaitClose { runCatching { manager.unregisterNetworkCallback(callback) } }
}.distinctUntilChanged()

@Composable
internal fun rememberValidatedInternet(): State<Boolean?> {
    val context = LocalContext.current.applicationContext
    val connection = remember(context) { validatedConnectionFlow(context) }
    return connection.collectAsStateWithLifecycle(initialValue = null)
}

@Composable
internal fun KianiOnlineGate(
    internet: Boolean?,
    content: @Composable () -> Unit
) {
    // Remove interactive content while offline, but retain its saveable state across network changes.
    val onlineState = rememberSaveableStateHolder()
    if (internet == true) {
        onlineState.SaveableStateProvider("online") { content() }
    } else {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().testTag("kiani_online_gate")
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (internet == null) CircularProgressIndicator()
                val title = when {
                    internet == null -> "Comprobando conexión"
                    else -> "Necesitas Internet"
                }
                val detail = when {
                    internet == null -> "Un momento…"
                    else -> "Activa Wi-Fi o datos móviles. Kiani volverá automáticamente."
                }
                Text(title, Modifier.padding(top = 16.dp).semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                }, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text(detail, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                if (internet == false) {
                    Text("Para volver a escuchar a Mochi, pulsa el botón de audio al reconectar.",
                        Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center)
                }
            }
        }
    }
}
