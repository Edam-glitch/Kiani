package com.example.data.ai

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import javax.net.ssl.HttpsURLConnection

/**
 * Client for a first-party Kiani gateway, not a direct model server.
 * The gateway must verify both tokens, enforce audience/consent/rate limits,
 * minimize data, validate model responses and moderate before returning text.
 * No model API keys are present in the app. No redirects or provider fallback.
 */
class KianiHttpsLearningGateway(endpoint: String) : LearningTextGateway {
    private val url = checkedEndpoint(endpoint).toURL()

    override suspend fun complete(task: String, prompt: String, json: Boolean): String {
        require(task in TASKS)
        return request(JSONObject().put("version", 1).put("task", task)
            .put("format", if (json) "json" else "text").put("prompt", prompt))
    }

    override fun tutor(system: String, history: List<LearningTextGateway.Message>, question: String): Flow<String> = flow {
        val messages = JSONArray()
        history.takeLast(8).forEach {
            require(it.role in setOf("assistant", "user"))
            messages.put(JSONObject().put("role", it.role).put("text", it.text))
        }
        // Deliberately emit only the fully moderated response, not unmoderated partial tokens.
        emit(request(JSONObject().put("version", 1).put("task", "tutor_chat")
            .put("format", "text").put("system", system).put("history", messages).put("question", question)))
    }

    private suspend fun request(body: JSONObject): String {
        val payload = body.toString().toByteArray(Charsets.UTF_8)
        require(payload.size <= 96_000) { "La solicitud es demasiado extensa." }
        val user = FirebaseAuth.getInstance().currentUser ?: error("Inicia sesión para continuar.")
        val auth = user.getIdToken(false).await().token?.takeIf { it.isNotBlank() }
            ?: error("No se pudo verificar la sesión.")
        val appCheck = FirebaseAppCheck.getInstance().getAppCheckToken(false).await().token
        require(appCheck.isNotBlank()) { "No se pudo verificar la aplicación." }
        return withContext(Dispatchers.IO) {
            val connection = url.openConnection() as HttpsURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 10_000
                connection.readTimeout = 50_000
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("Authorization", "Bearer $auth")
                connection.setRequestProperty("X-Firebase-AppCheck", appCheck)
                connection.setFixedLengthStreamingMode(payload.size)
                connection.outputStream.use { it.write(payload) }
                val code = connection.responseCode
                if (code !in 200..299) error(when (code) {
                    401, 403 -> "La sesión o el acceso a IA no están autorizados."
                    429 -> "El servicio está ocupado. Intenta más tarde."
                    else -> "El servicio educativo no está disponible."
                })
                val buffer = java.io.ByteArrayOutputStream()
                connection.inputStream.use { input ->
                    val bytes = ByteArray(8192)
                    while (true) {
                        val count = input.read(bytes)
                        if (count < 0) break
                        require(buffer.size() + count <= 256_000) { "Respuesta demasiado extensa." }
                        buffer.write(bytes, 0, count)
                    }
                }
                val reply = JSONObject(buffer.toString("UTF-8"))
                require(reply.getInt("version") == 1)
                reply.getString("text").trim().also { require(it.isNotBlank()) }
            } finally {
                connection.disconnect()
            }
        }
    }

    companion object {
        private val TASKS = setOf("diagnostic_question", "profile_analysis", "topic_organizer",
            "adaptive_lesson", "open_answer", "adaptive_minigame", "profile_evolution", "pet_dialogue")

        internal fun checkedEndpoint(endpoint: String): URI {
            val uri = URI(endpoint)
            require(uri.scheme == "https" && !uri.host.isNullOrBlank() &&
                uri.userInfo == null && uri.rawQuery == null && uri.rawFragment == null &&
                uri.path == "/v1/learning/generate") { "Kiani requiere un endpoint HTTPS propio." }
            return uri
        }
    }
}
