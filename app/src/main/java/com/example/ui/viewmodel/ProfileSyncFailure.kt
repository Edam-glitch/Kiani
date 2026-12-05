package com.example.ui.viewmodel

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code

enum class ProfileSyncFailure(val message: String, val invalidatesCachedProfile: Boolean = false) {
    NETWORK("No pudimos conectar con Kiani. Comprueba tu conexión e intenta de nuevo (SYNC-NET)."),
    AUTH("Tu sesión necesita verificarse. Vuelve a iniciar sesión con Google (SYNC-AUTH).", true),
    PERMISSION("Kiani no tiene permiso para leer tu perfil. Confirma tu cuenta de Google. Si el aviso continúa, contacta al equipo de Kiani (SYNC-PERM).", true),
    CONFIGURATION("La configuración del servicio requiere revisión. Informa al equipo de Kiani (SYNC-CONF)."),
    OTHER("No pudimos cargar tu perfil. Si el problema continúa, informa al equipo de Kiani (SYNC-OTHER).");

    companion object {
        fun from(error: Throwable?): ProfileSyncFailure {
            for (cause in generateSequence(error) { it.cause }) {
                when (cause) {
                    is FirebaseNetworkException -> return NETWORK
                    is FirebaseAuthException -> return AUTH
                    is FirebaseFirestoreException -> return when (cause.code) {
                        Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED -> NETWORK
                        Code.UNAUTHENTICATED -> AUTH
                        Code.PERMISSION_DENIED -> PERMISSION
                        Code.FAILED_PRECONDITION, Code.NOT_FOUND -> CONFIGURATION
                        else -> OTHER
                    }
                }
            }
            return OTHER
        }
    }
}
