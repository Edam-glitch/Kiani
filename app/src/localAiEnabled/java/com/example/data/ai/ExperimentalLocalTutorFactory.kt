package com.example.data.ai

import android.content.Context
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
private class V4LocalTutor(private val context: Context, private val remoteConfigured: Boolean) : ExperimentalLocalTutor {
    private val modelsDir get() = File(context.filesDir, "kiani_models")
    private val manifest get() = File(modelsDir, "kiani_models_manifest.json")

    private fun hasLocalFile(spec: ModelSpec): Boolean {
        val file = File(modelsDir, spec.fileName)
        return file.isFile && file.length() > 1024L
    }

    override fun shouldUseLocal(): Boolean {
        if (!manifest.isFile || manifest.length() !in 1L..262144L) return false
        if (!ModelCatalog.chatModels().any(::hasLocalFile)) return false
        if (!remoteConfigured) return true
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        return caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    override fun answer(age: Long, subject: String?, history: List<LearningTextGateway.Message>, question: String): Flow<String> = flow {
        val result = nativeSession.withLock {
            require(manifest.length() in 1L..262144L) { "Manifiesto de IA local no disponible." }
            val catalog = ModelCatalog.applyVerifiedManifest(manifest.readText(Charsets.UTF_8)).filter { spec ->
                spec.expectedSha256 != null && spec.exactSizeBytes != null &&
                    hasLocalFile(spec) && File(modelsDir, spec.fileName).length() == spec.exactSizeBytes
            }
            require(catalog.any { it.role == ModelRole.CHAT_TUTOR }) { "No hay modelos locales completos y verificados en el manifiesto." }
            // The module still verifies SHA-256 before loading; size alone is not authentication.
            val engine = KianiAiEngine(context, KianiAiConfig(forceOfflineOnly = true, customModelCatalog = catalog))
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

    private companion object {
        val nativeSession = Mutex()
    }
}
