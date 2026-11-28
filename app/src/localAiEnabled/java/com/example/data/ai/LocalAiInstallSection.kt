package com.example.data.ai

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kiani.ai.models.DownloadProgress
import com.kiani.ai.models.IntegrityPolicy
import com.kiani.ai.models.ModelCatalog
import com.kiani.ai.models.ModelDownloadManager
import com.kiani.ai.models.ModelRole
import com.kiani.ai.models.ModelSpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Explicit opt-in, no account/token, no automatic network traffic, one compatible chat model. */
@Composable
internal fun LocalAiInstallSection(tutorBusy: Boolean) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var candidate by remember(context) { mutableStateOf<ModelSpec?>(null) }
    var installed by remember(context) { mutableStateOf(false) }
    var status by remember(context) { mutableStateOf("") }
    var job by remember(context) { mutableStateOf<Job?>(null) }
    var downloading by remember(context) { mutableStateOf(false) }

    LaunchedEffect(context) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val manager = ModelDownloadManager(context)
                val memory = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val info = ActivityManager.MemoryInfo().also { memory.getMemoryInfo(it) }
                val totalMb = info.totalMem / (1024L * 1024L)
                val catalog = ModelCatalog.applyVerifiedManifest(bundledLocalAiManifest(context))
                    .filter { it.role == ModelRole.CHAT_TUTOR && it.expectedSha256 != null &&
                        it.exactSizeBytes != null && it.minTotalRamMb <= totalMb }
                val existing = catalog.firstOrNull { spec ->
                    val file = manager.getLocalModelFile(spec)
                    file.isFile && file.length() == spec.exactSizeBytes
                }
                val preferred = existing ?: catalog.minByOrNull { it.exactSizeBytes ?: Long.MAX_VALUE }
                preferred to (existing != null)
            }.getOrNull()
        }
        candidate = result?.first
        installed = result?.second == true
        if (candidate == null) status = "No hay un modelo compatible con metadatos verificados en esta compilación."
    }

    val model = candidate
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (model != null) {
            val bytes = model.exactSizeBytes ?: 0L
            val sizeMb = (bytes + 999999L) / 1000000L
            Text(if (installed) "IA local instalada · se comprobará su integridad antes de usarla."
                else "IA local opcional · ${sizeMb} MB de descarga. Recomendamos Wi-Fi.",
                style = MaterialTheme.typography.bodySmall)
            if (!installed && !downloading) {
                OutlinedButton(enabled = !tutorBusy, onClick = {
                    if (downloading) return@OutlinedButton
                    downloading = true
                    job = scope.launch {
                        try {
                            localAiOperationLock.withLock {
                                val manager = ModelDownloadManager(context)
                                manager.downloadModel(model, integrityPolicy = IntegrityPolicy.STRICT_SHA256_REQUIRED)
                                    .collect { event ->
                                        when (event) {
                                            is DownloadProgress.Checking -> status = "Comprobando almacenamiento…"
                                            is DownloadProgress.Downloading -> status = "Descargando: ${event.progressPercent}%"
                                            is DownloadProgress.VerifyingIntegrity -> status = "Verificando el archivo…"
                                            is DownloadProgress.Completed -> {
                                                installed = event.cryptographicallyVerified
                                                status = if (installed) "Modelo listo." else "No se verificó el modelo."
                                            }
                                            is DownloadProgress.Failed -> status = "No se completó la descarga. Comprueba la conexión y el espacio."
                                        }
                                    }
                            }
                        } catch (e: CancellationException) {
                            status = "Descarga pausada. Puedes reintentar."
                            throw e
                        } catch (_: Exception) {
                            status = "No se pudo instalar el modelo."
                        } finally { downloading = false }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Descargar IA local") }
            }
            if (downloading) TextButton(onClick = { job?.cancel() }) { Text("Cancelar descarga") }
        }
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
    }
}
