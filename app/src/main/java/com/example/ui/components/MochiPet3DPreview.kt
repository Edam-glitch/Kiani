package com.example.ui.components

import android.content.Context
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.data.model.InventoryItem
import com.example.data.model.MochiOriginalCosmetics
import com.example.data.model.VirtualPet
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.io.ByteArrayInputStream

/** Evaluation of the MIT Tamagochi scene; native Kiani remains the only care/inventory authority. */
@Composable
fun MochiPet3DPreview(pet: VirtualPet, foods: List<InventoryItem>, onCare: (String, InventoryItem?) -> Unit) {
    if (!BuildConfig.DEBUG) return
    val context = LocalContext.current
    val available = remember(context) {
        runCatching { context.assets.open("mochi-pet/kiani-pet.html").use {} }.isSuccess
    }
    if (!available) return
    var opened by remember(pet.userId) { mutableStateOf(false) }
    OutlinedButton(onClick = { opened = true }, modifier = Modifier.fillMaxWidth()) {
        Text("Probar nueva mascota 3D")
    }
    if (!opened) return
    var action by remember { mutableStateOf<String?>(null) }
    var nonce by remember { mutableIntStateOf(0) }
    var foodMenu by remember { mutableStateOf(false) }
    var room by remember { mutableStateOf("home") }
    var foodModel by remember { mutableStateOf<String?>(null) }
    var scrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(0f) }
    var soundOn by remember { mutableStateOf(!MochiAudio.muted(context)) }
    MochiAmbient(room)
    fun perform(animation: String, nativeAction: String, food: InventoryItem? = null) {
        if (action != null) return
        foodModel = if (animation == "feed") {
            val label = food?.name.orEmpty().lowercase(java.util.Locale.ROOT)
            when { "fresa" in label -> "strawberry"; "banano" in label || "banana" in label -> "banana"; else -> "apple" }
        } else null
        action = animation
        nonce++
        MochiAudio.play(context, when (animation) {
            "wash" -> "bath"
            "feed" -> "eat"
            "rest" -> "sleep"
            "play" -> "play"
            else -> "pet"
        })
        onCare(nativeAction, food)
    }
    LaunchedEffect(nonce) {
        if (action != null) {
            delay(3400)
            action = null
            foodModel = null
        }
    }
    Dialog(onDismissRequest = { opened = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(pet.name, style = MaterialTheme.typography.titleLarge)
                    Row {
                        TextButton(onClick = { soundOn = !soundOn; MochiAudio.setMuted(context, !soundOn) }) { Text(if (soundOn) "Silenciar" else "Sonido") }
                        TextButton(onClick = { opened = false }) { Text("Cerrar") }
                    }
                }
                val needs = listOf("Alimentación" to pet.food.toFloat(), "Higiene" to pet.hygiene.toFloat(),
                    "Energía" to pet.energy.toFloat(), "Felicidad" to pet.happiness.toFloat())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    needs.forEach { (name, value) ->
                        Column(Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.labelSmall)
                            LinearProgressIndicator(progress = { (value / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("home" to "Casa", "bath" to "Baño", "school" to "Escuela", "park" to "Parque", "gym" to "Gimnasio", "bedroom" to "Habitación").forEach { (id,label) ->
                        FilterChip(selected = room == id, onClick = { room = id; MochiAudio.play(context, "room") }, enabled = action == null && !scrubbing, label = { Text(label) })
                    }
                }
                val payload = JSONObject().apply {
                    put("room", room)
                    put("wearable", MochiOriginalCosmetics.wearable(pet.equippedAccessory) ?: JSONObject.NULL)
                    put("decor", MochiOriginalCosmetics.decor(pet.equippedDecor) ?: JSONObject.NULL)
                    put("food", foodModel ?: JSONObject.NULL)
                    put("needs", JSONObject().apply {
                        put("hunger", pet.food.toDouble().coerceIn(0.0,100.0))
                        put("joy", pet.happiness.toDouble().coerceIn(0.0,100.0))
                        put("hygiene", pet.hygiene.toDouble().coerceIn(0.0,100.0))
                        put("energy", pet.energy.toDouble().coerceIn(0.0,100.0))
                        put("health", 100)
                    })
                    put("action", action ?: JSONObject.NULL)
                    put("nonce", nonce)
                    put("theme", when(room) { "park" -> "moss"; "bedroom" -> "moon"; "school", "gym" -> "cyber"; else -> "sakura" })
                    put("stage", if (pet.petStage.order >= 2) "luminary" else if (pet.petStage.order >= 1) "bloom" else "seedling")
                    put("active", true)
                    put("reducedMotion", android.os.Build.VERSION.SDK_INT >= 26 && !android.animation.ValueAnimator.areAnimatorsEnabled())
                }.toString()
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    OriginalPetScene(payload, Modifier.fillMaxSize())
                    if (scrubbing) {
                        Box(Modifier.fillMaxSize().pointerInput(scrubbing) {
                            detectDragGestures { change, amount ->
                                change.consume()
                                scrubProgress = (scrubProgress + amount.getDistance() / (size.width.coerceAtLeast(1) * 3f)).coerceAtMost(1f)
                            }
                        }) {
                            Surface(modifier = Modifier.align(Alignment.TopCenter).padding(8.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = .92f)) {
                                Text("Frota sobre Mochi para limpiarlo", modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                }
                if (scrubbing) {
                    LinearProgressIndicator(progress = { scrubProgress }, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { scrubbing = false; scrubProgress = 0f }) { Text("Cancelar") }
                        // Accessible alternative for users who cannot perform the drag gesture.
                        TextButton(onClick = { scrubProgress = (scrubProgress + .25f).coerceAtMost(1f) }) { Text("Frotar esponja") }
                    }
                }
                LaunchedEffect(scrubProgress, scrubbing) {
                    if (scrubbing && scrubProgress >= 1f) {
                        scrubbing = false
                        scrubProgress = 0f
                        perform("wash", "bathe")
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { foodMenu = !foodMenu }, enabled = action == null && !scrubbing, modifier = Modifier.weight(1f)) { Text("Comer") }
                    Button(onClick = { foodMenu = false; room = "bath"; scrubProgress = 0f; scrubbing = true; MochiAudio.play(context, "scrub") }, enabled = action == null && !scrubbing, modifier = Modifier.weight(1f)) { Text("Baño") }
                    Button(onClick = { room = "bedroom"; perform("rest","sleep") }, enabled = action == null && !scrubbing, modifier = Modifier.weight(1f)) { Text("Dormir") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { room = "park"; perform("play","play_park") }, enabled = action == null && !scrubbing, modifier = Modifier.weight(1f)) { Text("Jugar") }
                    OutlinedButton(onClick = { perform("cuddle","hug") }, enabled = action == null && !scrubbing, modifier = Modifier.weight(1f)) { Text("Abrazo") }
                }
                if (room == "school" || room == "gym") {
                    OutlinedButton(enabled = action == null && !scrubbing, onClick = {
                        if (room == "school") { MochiAudio.play(context, "study"); perform("explore", "study_school") }
                        else perform("play", "train_gym")
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (room == "school") "Estudiar juntos" else "Entrenar juntos") }
                }
                if (foodMenu) {
                    Column(Modifier.heightIn(max = 160.dp).verticalScroll(rememberScrollState())) {
                        TextButton(onClick = { foodMenu = false; perform("feed","feed_free") }, enabled = action == null) { Text("Fruta gratuita") }
                        foods.filter { it.quantity > 0L }.forEach { food ->
                            TextButton(onClick = { foodMenu = false; perform("feed","feed_item",food) }, enabled = action == null) {
                                Text("${food.name} × ${food.quantity}")
                            }
                        }
                    }
                }
                Text("Escena 3D de Tamagochi (MIT) · Vista experimental", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** The same original scene used for care, with no inventory writes or action controls. */
@Composable
internal fun MochiCosmeticPreview(pet: VirtualPet, modifier: Modifier = Modifier): Boolean {
    val context = LocalContext.current
    val available = remember(context) {
        BuildConfig.DEBUG && runCatching { context.assets.open("mochi-pet/kiani-pet.html").use {} }.isSuccess
    }
    if (!available) return false
    val payload = JSONObject().apply {
        put("room", "home")
        put("food", JSONObject.NULL)
        put("wearable", MochiOriginalCosmetics.wearable(pet.equippedAccessory) ?: JSONObject.NULL)
        put("decor", MochiOriginalCosmetics.decor(pet.equippedDecor) ?: JSONObject.NULL)
        put("needs", JSONObject().apply {
            put("hunger", pet.food.toDouble().coerceIn(0.0, 100.0))
            put("joy", pet.happiness.toDouble().coerceIn(0.0, 100.0))
            put("hygiene", pet.hygiene.toDouble().coerceIn(0.0, 100.0))
            put("energy", pet.energy.toDouble().coerceIn(0.0, 100.0))
            put("health", 100)
        })
        put("action", JSONObject.NULL)
        put("nonce", 0)
        put("theme", "sakura")
        put("stage", if (pet.petStage.order >= 2) "luminary" else if (pet.petStage.order >= 1) "bloom" else "seedling")
        put("active", true)
        put("reducedMotion", true)
    }.toString()
    OriginalPetScene(payload, modifier)
    return true
}

private fun petDenied() = WebResourceResponse("text/plain","UTF-8",403,"Forbidden",emptyMap(),
    ByteArrayInputStream("Blocked".toByteArray()))

private const val PET_HOST = "pet.kiani.invalid"

private fun makePetView(context: Context, getPayload: () -> String): WebView = WebView(context).apply {
    settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = false
        allowFileAccess = false
        allowContentAccess = false
        blockNetworkLoads = true
        mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
        javaScriptCanOpenWindowsAutomatically = false
        setSupportMultipleWindows(false)
    }
    webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
        override fun onPageFinished(view: WebView, url: String) {
            view.evaluateJavascript("window.kianiPetPending = " + getPayload() + "; window.kianiPetUpdate?.(window.kianiPetPending)", null)
        }
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
            val u = request.url
            val path = u.encodedPath ?: return petDenied()
            if (u.scheme != "https" || u.host != PET_HOST || u.port != -1 || u.userInfo != null || request.method != "GET") return petDenied()
            if (path != "/kiani-pet.html" && path != "/models/catalog.json" && !Regex("/models/[a-z]+\\.glb").matches(path) && !Regex("/assets/[a-zA-Z0-9_.-]+\\.(js|css)").matches(path)) return petDenied()
            val mime = when {
                path.endsWith(".html") -> "text/html"
                path.endsWith(".css") -> "text/css"
                path.endsWith(".glb") -> "model/gltf-binary"
                path.endsWith(".json") -> "application/json"
                else -> "application/javascript"
            }
            return try {
                WebResourceResponse(mime,"UTF-8",200,"OK",
                    mapOf("Content-Security-Policy" to "default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; connect-src 'self'; object-src 'none'; base-uri 'none'"),
                    context.assets.open("mochi-pet" + path))
            } catch (_: Exception) { petDenied() }
        }
    }
    loadUrl("https://"+PET_HOST+"/kiani-pet.html")
}

@Composable
private fun OriginalPetScene(payload: String, modifier: Modifier) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val latest by rememberUpdatedState(payload)
    val view = remember(context) { makePetView(context) { latest } }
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
    AndroidView(factory = { view }, modifier = modifier, update = {
        it.evaluateJavascript("window.kianiPetPending = " + payload + "; window.kianiPetUpdate?.(window.kianiPetPending)",null)
    }, onRelease = { it.onPause(); it.stopLoading(); it.removeAllViews(); it.destroy() })
}
