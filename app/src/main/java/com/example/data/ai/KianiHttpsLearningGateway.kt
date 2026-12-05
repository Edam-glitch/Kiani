package com.example.data.ai

import com.example.data.security.RegistrationPolicy
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URI
import javax.net.ssl.HttpsURLConnection

/**
 * Client for a first-party Kiani gateway, not a direct model server.
 * The gateway must verify both tokens, enforce audience/consent/rate limits,
 * minimize data, validate model responses and moderate before returning text.
 * No model API keys are present in the app. No redirects or provider fallback.
 */
class KianiHttpsLearningGateway(endpoint: String, private val accountUid: String) : LearningTextGateway {
    private val url = checkedEndpoint(endpoint).toURL()

    override suspend fun complete(task: String, prompt: String): String {
        require(task in TASKS)
        return request(JSONObject().put("version", 1).put("task", task)
            .put("format", "json").put("prompt", prompt))
    }

    private suspend fun request(body: JSONObject): String {
        val payload = body.toString().toByteArray(Charsets.UTF_8)
        require(payload.size <= 96_000) { "La solicitud es demasiado extensa." }
        val firebaseAuth = FirebaseAuth.getInstance()
        val user = firebaseAuth.currentUser?.takeIf { it.uid == accountUid }
            ?: error("Vuelve a iniciar sesión con Google.")
        val result = user.getIdToken(false).await()
        check(result.signInProvider == RegistrationPolicy.GOOGLE_PROVIDER &&
            result.claims[RegistrationPolicy.ADULT_AI_QA_CLAIM] == true) {
            "La IA en línea requiere autorización de pruebas para cuentas adultas."
        }
        val auth = result.token?.takeIf { it.isNotBlank() } ?: error("No se pudo verificar la sesión.")
        val appCheck = FirebaseAppCheck.getInstance().getAppCheckToken(false).await().token
        require(appCheck.isNotBlank()) { "No se pudo verificar la aplicación." }
        return withContext(Dispatchers.IO) {
            check(firebaseAuth.currentUser?.uid == accountUid) { "La cuenta activa cambió." }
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
            "adaptive_lesson", "open_answer", "adaptive_minigame", "profile_evolution")

        internal fun checkedEndpoint(endpoint: String): URI {
            val uri = URI(endpoint)
            require(uri.scheme == "https" && !uri.host.isNullOrBlank() &&
                uri.userInfo == null && uri.rawQuery == null && uri.rawFragment == null &&
                uri.path == "/v1/learning/generate") { "Kiani requiere un endpoint HTTPS propio." }
            return uri
        }
    }
}
