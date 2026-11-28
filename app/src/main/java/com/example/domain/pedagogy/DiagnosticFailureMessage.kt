package com.example.domain.pedagogy

import java.io.IOException
import kotlinx.coroutines.TimeoutCancellationException

/**
 * Safe, actionable messages for diagnostic failures. Do not expose raw Firebase
 * exceptions, request IDs, credentials or model responses in the student UI.
 */
object DiagnosticFailureMessage {
    fun forError(error: Throwable): String {
        val chain = generateSequence(error) { it.cause }.take(8).toList()
        val lower = chain.joinToString(" ") { cause ->
            "${cause.javaClass.simpleName} ${cause.message.orEmpty()}"
        }.lowercase()

        return when {
            chain.any { it is TimeoutCancellationException } ||
                "deadline_exceeded" in lower || "timed out" in lower || "timeout" in lower ->
                "La generación de preguntas tardó demasiado. Puedes reintentar; tus respuestas siguen guardadas."

            "429" in lower || "resource_exhausted" in lower ||
                "quota" in lower || "rate limit" in lower ->
                "El servicio de inteligencia artificial alcanzó su límite temporal de solicitudes. Intenta nuevamente más tarde."

            "permission_denied" in lower || "403" in lower ||
                "api key" in lower || "app check" in lower ||
                "unauthenticated" in lower || "401" in lower ->
                "El servicio de preguntas rechazó la autorización. Es necesario revisar Firebase AI Logic, App Check y los permisos del proyecto."

            "not_found" in lower || "404" in lower ||
                "model not found" in lower || "unsupported model" in lower ->
                "El servicio no encontró el modelo solicitado. Es necesario revisar la configuración de modelos de Firebase AI."

            "unavailable" in lower || "503" in lower || "502" in lower ->
                "El servicio que crea las preguntas no está disponible en este momento. Puedes intentar nuevamente."

            chain.any { it is IOException } || "network" in lower ||
                "unknownhost" in lower || "connection" in lower ||
                "socket" in lower || "internet" in lower ->
                "No se pudo conectar con el servicio de preguntas. Comprueba tu conexión e intenta nuevamente."

            "json" in lower || "invalid response" in lower ||
                "schema" in lower || "respuesta vacía" in lower ->
                "El servicio respondió con una pregunta que no pudimos validar. Intenta generar otra."

            else ->
                "No fue posible generar la pregunta. Puede ser un problema del servicio de IA o de su configuración, no necesariamente de tu conexión."
        }
    }
}
