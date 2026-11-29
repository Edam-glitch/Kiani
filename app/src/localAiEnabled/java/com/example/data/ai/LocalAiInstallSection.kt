package com.example.data.ai

import android.os.StatFs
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

/** Explicit opt-in, no account/token, no automatic network traffic, compatible chat models selected explicitly. */
@Composable
internal fun LocalAiInstallSection(tutorBusy: Boolean) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var options by remember(context) { mutableStateOf<List<ModelSpec>>(emptyList()) }
    var installedNames by remember(context) { mutableStateOf<Set<String>>(emptySet()) }
    var candidate by remember(context) { mutableStateOf<ModelSpec?>(null) }
    var installed by remember(context) { mutableStateOf(false) }
    var status by remember(context) { mutableStateOf("") }
    var job by remember(context) { mutableStateOf<Job?>(null) }
    var downloading by remember(context) { mutableStateOf(false) }
    var confirmDownload by remember(context) { mutableStateOf(false) }
    var refresh by remember(context) { mutableIntStateOf(0) }

    LaunchedEffect(context,refresh) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val manager = ModelDownloadManager(context)
                val memory = requireNotNull(currentInferenceMemory(context))
                val totalMb = memory.totalMiB
                val catalog = ModelCatalog.applyVerifiedManifest(bundledLocalAiManifest(context))
                    .filter { it.role == ModelRole.CHAT_TUTOR && it.expectedSha256 != null &&
                        it.exactSizeBytes != null && it.minTotalRamMb <= totalMb && memory.supportedAbi }
                val existing = catalog.filter { spec ->
                    val file = manager.getLocalModelFile(spec)
                    file.isFile && file.length() == spec.exactSizeBytes
                }
                val preferred = LocalInferenceBudget.bestInstalled(memory,existing,
                    { it.exactSizeBytes ?: 0L }, { it.minTotalRamMb.toLong() }, { it.fileName })
                    ?: existing.minByOrNull { it.exactSizeBytes ?: Long.MAX_VALUE }
                    ?: catalog.minByOrNull { it.exactSizeBytes ?: Long.MAX_VALUE }
                Triple(catalog.sortedBy { it.exactSizeBytes },existing.map { it.fileName }.toSet(),preferred)
            }.getOrNull()
        }
        options = result?.first.orEmpty()
        installedNames = result?.second.orEmpty()
        candidate = result?.third
        installed = candidate?.let { it.fileName in installedNames } == true
        status = when {
            candidate == null -> "No hay un modelo compatible con metadatos verificados en esta compilación."
            installed -> "Modelo detectado. Se comprobará la memoria y la integridad antes de generar."
            else -> "Puedes descargarlo cuando tengas suficiente espacio."
        }
    }

    val model = candidate
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (options.size > 1) {
            Text("Modelos compatibles por RAM total. La memoria libre decidirá cuál puede ejecutarse; mayor tamaño no garantiza mejor respuesta.",
                style = MaterialTheme.typography.bodySmall)
            options.forEach { spec ->
                val size = ((spec.exactSizeBytes ?: 0L) + 999999L) / 1000000L
                val label = spec.fileName.removeSuffix(".gguf") + " · " + size + " MB" +
                    (if (spec.fileName in installedNames) " · instalado" else "")
                OutlinedButton(enabled = !downloading && !tutorBusy && !confirmDownload,
                    onClick = {
                        candidate = spec
                        installed = spec.fileName in installedNames
                        status = if (installed) "Modelo detectado; se verificará antes de generar." else "Modelo seleccionado para descarga opcional."
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (model?.fileName == spec.fileName) "Seleccionado: $label" else label) }
            }
            Text("El tutor elige automáticamente el modelo instalado de mayor tamaño que cabe en memoria.",style = MaterialTheme.typography.bodySmall)
        }
        if (model != null) {
            val bytes = model.exactSizeBytes ?: 0L
            val sizeMb = (bytes + 999999L) / 1000000L
            Text(if (installed) "IA local instalada · se comprobará su integridad antes de usarla."
                else "IA local opcional · ${sizeMb} MB de descarga. Recomendamos Wi-Fi.",
                style = MaterialTheme.typography.bodySmall)
            if (!installed && !downloading) {
                OutlinedButton(enabled = !tutorBusy, onClick = { confirmDownload = true }, modifier = Modifier.fillMaxWidth()) { Text("Descargar IA local") }
            }
            if (confirmDownload) AlertDialog(onDismissRequest = { confirmDownload = false },
                title = { Text("¿Descargar modelo local?") },
                text = { Text("Se descargarán aproximadamente $sizeMb MB. La instalación necesita espacio temporal adicional. Después podrás consultar sin conexión cuando haya memoria suficiente.") },
                confirmButton = { TextButton(enabled = !tutorBusy, onClick = {
                    confirmDownload = false
                    if (downloading) return@TextButton
                    downloading = true
                    job = scope.launch {
                        try {
                            localAiOperationLock.withLock {
                                val free = StatFs(context.filesDir.absolutePath).availableBytes
                                if (!LocalInferenceBudget.allowsDownload(free,bytes)) {
                                    status = "No hay espacio suficiente para instalar el modelo de forma segura."
                                    return@withLock
                                }
                                val manager = ModelDownloadManager(context)
                                manager.downloadModel(model, integrityPolicy = IntegrityPolicy.STRICT_SHA256_REQUIRED)
                                    .collect { event ->
                                        when (event) {
                                            is DownloadProgress.Checking -> status = "Comprobando almacenamiento…"
                                            is DownloadProgress.Downloading -> status = "Descargando: ${event.progressPercent}%"
                                            is DownloadProgress.VerifyingIntegrity -> status = "Verificando el archivo…"
                                            is DownloadProgress.Completed -> {
                                                installed = event.cryptographicallyVerified
                                                if (installed) installedNames = installedNames + model.fileName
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
                }) { Text("Confirmar descarga") } }, dismissButton = { TextButton(onClick = { confirmDownload = false }) { Text("Cancelar") } })
            if (downloading) TextButton(onClick = { job?.cancel() }) { Text("Cancelar descarga") }
        }
        if (!downloading) TextButton(enabled = !tutorBusy,onClick = { refresh++ }) { Text("Comprobar disponibilidad") }
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
    }
}
