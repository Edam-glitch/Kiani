package com.example.ui.components

import android.content.Context
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.BuildConfig
import java.io.ByteArrayInputStream
import java.security.MessageDigest

private val heistFiles = mapOf(
    "/index.html" to "text/html",
    "/style.css" to "text/css",
    "/game.js" to "application/javascript",
    "/math.js" to "application/javascript",
    "/creatures.js" to "application/javascript",
    "/lib/three.min.js" to "application/javascript",
    "/lib/GLTFLoader.js" to "application/javascript",
    "/assets/models.js" to "application/javascript"
)

/** Internal preview only. No bridge to academic rewards, no network or file URLs. */
@Composable
fun MochiHeistPreview(profileId: String) {
    if (!BuildConfig.DEBUG || profileId.isBlank()) return
    val context = LocalContext.current
    val available = remember(context) {
        heistFiles.keys.all { path ->
            runCatching { context.assets.open("mochi-heist" + path).use { } }.isSuccess
        }
    }
    if (!available) return
    var playing by remember(profileId) { mutableStateOf(false) }
    val lifecycleState by androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    var refresh by remember { mutableIntStateOf(0) }
    val status = remember(context, lifecycleState, refresh) { MochiGameCompatibility.status(context, "mochi-heist") }
    val reason = MochiGameCompatibility.message(status)
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Mochi Heist", style = MaterialTheme.typography.titleLarge)
            Text("Captura criaturas y escapa de los guardianes. Vista de prueba.")
            Button(enabled = reason == null, onClick = {
                playing = MochiGameCompatibility.message(MochiGameCompatibility.status(context, "mochi-heist")) == null
                refresh++
            }) { Text("Probar juego original") }
            if (reason != null) Text(reason, style = MaterialTheme.typography.bodySmall)
            if (status == com.example.data.model.MochiGameDevicePolicy.Status.TEMPORARILY_UNAVAILABLE)
                TextButton(onClick = { refresh++ }) { Text("Volver a comprobar") }
        }
    }
    if (playing) Dialog(
        onDismissRequest = { playing = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(Modifier.fillMaxSize()) {
            Column {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Mochi Heist", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { playing = false }) { Text("Salir") }
                }
                Text("Basado en Steal an Egg: Math Quest — benaridan.",
                    style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp))
                HeistWebView(profileId, Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

private fun heistHost(profileId: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(
        ("kiani-heist-v1:" + profileId).toByteArray(Charsets.UTF_8)
    ).joinToString("") { "%02x".format(it.toInt() and 0xff) }
    // DNS labels are limited to 63 characters; two labels retain the entire hash.
    return digest.take(32) + "." + digest.drop(32) + ".kiani.invalid"
}

private fun blockedResponse() = WebResourceResponse(
    "text/plain", "UTF-8", 403, "Forbidden", emptyMap(),
    ByteArrayInputStream("Blocked".toByteArray())
)

private fun createHeistView(context: Context, host: String): WebView = WebView(context).apply {
    settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        allowFileAccess = false
        allowContentAccess = false
        blockNetworkLoads = true
        mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
        setSupportMultipleWindows(false)
        javaScriptCanOpenWindowsAutomatically = false
    }
    webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
            val uri = request.url
            val path = uri.encodedPath ?: return blockedResponse()
            val mime = heistFiles[path] ?: return blockedResponse()
            if (uri.scheme != "https" || uri.host != host || uri.port != -1 ||
                uri.userInfo != null || request.method != "GET") return blockedResponse()
            return try {
                WebResourceResponse(mime, "UTF-8", 200, "OK",
                    mapOf("Content-Security-Policy" to "default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; connect-src 'none'; object-src 'none'; base-uri 'none'; frame-src 'none'"),
                    context.assets.open("mochi-heist" + path))
            } catch (_: Exception) { blockedResponse() }
        }
    }
    loadUrl("https://" + host + "/index.html")
}

@Composable
private fun HeistWebView(profileId: String, modifier: Modifier) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val view = remember(context, profileId) { createHeistView(context, heistHost(profileId)) }
    DisposableEffect(owner, view) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    AndroidView(factory = { view }, modifier = modifier, onRelease = {
        it.onPause()
        it.stopLoading()
        it.removeAllViews()
        it.destroy()
    })
}
