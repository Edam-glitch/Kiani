package com.example.data.ai

import android.content.Context
import android.app.ActivityManager
import android.os.Build
import android.os.Process
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.kiani.ai.api.KianiAiConfig
import com.kiani.ai.api.KianiAiEngine
import com.kiani.ai.models.ModelCatalog
import com.kiani.ai.models.ModelRole
import com.kiani.ai.models.ModelSpec
import com.kiani.ai.pedagogy.ConversationTurn
import com.kiani.ai.pedagogy.GenerationEvent
import com.kiani.ai.pedagogy.PedagogicalRequest
import com.kiani.ai.safety.StudentAgeGroup
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal fun createExperimentalLocalTutor(context: Context, remoteConfigured: Boolean): ExperimentalLocalTutor =
    V4LocalTutor(context.applicationContext, remoteConfigured)

/** No implicit downloads, remote retries, or token emission before the terminal result. */
internal val localAiOperationLock = Mutex()

internal fun bundledLocalAiManifest(context: Context): String =
    context.assets.open("local-ai/kiani_models_manifest.json").use { input ->
        val bytes = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(bytes.size() + count <= 262144)
            bytes.write(buffer, 0, count)
        }
        require(bytes.size() > 0)
        bytes.toString("UTF-8")
    }

internal fun currentInferenceMemory(context: Context): LocalInferenceBudget.Memory? = runCatching {
    val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
    val mib = 1024L * 1024L
    LocalInferenceBudget.Memory(info.totalMem / mib, info.availMem / mib,
        maxOf(256L,info.threshold / mib),info.lowMemory,
        Process.is64Bit() && Build.SUPPORTED_64_BIT_ABIS.any { it == "arm64-v8a" || it == "x86_64" })
}.getOrNull()

private class V4LocalTutor(private val context: Context, private val remoteConfigured: Boolean) : ExperimentalLocalTutor {
    private val modelsDir get() = File(context.filesDir, "kiani_models")
    private val catalog by lazy {
        runCatching { ModelCatalog.applyVerifiedManifest(bundledLocalAiManifest(context)) }
            .getOrDefault(emptyList())
            .filter { it.expectedSha256 != null && it.exactSizeBytes != null }
    }

    private fun hasLocalFile(spec: ModelSpec): Boolean {
        val file = File(modelsDir, spec.fileName)
        return file.isFile && file.length() > 1024L
    }

    private fun eligibleModel(): ModelSpec? {
        val memory = currentInferenceMemory(context) ?: return null
        return catalog.asSequence().filter { spec ->
            spec.role == ModelRole.CHAT_TUTOR && hasLocalFile(spec) &&
                File(modelsDir,spec.fileName).length() == spec.exactSizeBytes &&
                LocalInferenceBudget.allows(memory,spec.exactSizeBytes ?: 0L,spec.minTotalRamMb.toLong())
        }.minByOrNull { it.exactSizeBytes ?: Long.MAX_VALUE }
    }

    override fun shouldUseLocal(): Boolean {
        if (eligibleModel() == null) return false
        if (!remoteConfigured) return true
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        return caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    override fun answer(age: Long, subject: String?, history: List<LearningTextGateway.Message>, question: String): Flow<String> = flow {
        val result = localAiOperationLock.withLock {
            require(age >= 18) { "La inferencia experimental es para pruebas privadas de adultos." }
            // Recheck after acquiring the process-wide lock, not only when choosing the route.
            val selected = requireNotNull(eligibleModel()) { "El modelo no está disponible o no hay memoria suficiente. Libera memoria y vuelve a intentar." }
            val availableCatalog = listOf(selected)
            // The module still verifies SHA-256 before loading; size alone is not authentication.
            val engine = KianiAiEngine(context, KianiAiConfig(forceOfflineOnly = true, customModelCatalog = availableCatalog))
            try {
                engine.initialize()
                val group = when {
                    age < 12 -> StudentAgeGroup.PRIMARIA
                    age < 15 -> StudentAgeGroup.SECUNDARIA
                    age < 18 -> StudentAgeGroup.BACHILLERATO
                    else -> StudentAgeGroup.UNIVERSITARIO
                }
                var terminal: String? = null
                var blocked = false
                engine.chatStream(PedagogicalRequest(
                    userMessage = question,
                    ageGroup = group,
                    subject = subject?.take(115),
                    history = history.takeLast(8).map {
                        ConversationTurn(it.role == "user", it.text.take(3950))
                    }
                )).collect { event ->
                    when (event) {
                        is GenerationEvent.BlockedBySafety -> {
                            blocked = true
                            terminal = event.message
                        }
                        is GenerationEvent.Completed -> if (!blocked) terminal = event.fullText
                        is GenerationEvent.Error -> if (!blocked) error("No se pudo completar la consulta local.")
                        else -> Unit
                    }
                }
                terminal?.trim()?.takeIf { it.isNotBlank() }
                    ?: error("El tutor local no devolvió una respuesta completa.")
            } finally {
                try { engine.shutdown() } finally { engine.ragStore.close() }
            }
        }
        emit(result)
    }.flowOn(Dispatchers.IO)

}
