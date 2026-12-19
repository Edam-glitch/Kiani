package com.example.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Source
import com.example.R
import com.example.data.security.RegistrationPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.FirebaseNetworkException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "Auth"
private val consentExchange = MutableStateFlow(false)
internal val consentExchangeInProgress = consentExchange.asStateFlow()

// The Google Services plugin supplies this resource only when OAuth is configured.
private fun Context.googleWebClientId(): String? {
    val id = resources.getIdentifier("default_web_client_id", "string", packageName)
    return if (id == 0) null else getString(id).trim().takeIf { it.endsWith(".apps.googleusercontent.com") }
}

internal fun FirebaseUser.hasGoogleIdentity() =
    providerData.any { it.providerId == RegistrationPolicy.GOOGLE_PROVIDER }

internal suspend fun FirebaseUser.hasVerifiedGoogleSession() =
    hasGoogleIdentity() && getIdToken(false).await().signInProvider == RegistrationPolicy.GOOGLE_PROVIDER

// Consent and student registration must use the SAME named database. A default
// database receipt is not proof of consent in the configured registration database.
private fun Context.electronicConsents() = FirebaseFirestore.getInstance(
    applicationContext.getString(R.string.firestore_database_id)
).collection("electronicConsents")

internal suspend fun FirebaseUser.hasActiveElectronicConsent(context: Context): Boolean {
    val receipt = context.electronicConsents().document(uid).get(Source.SERVER).await()
    return RegistrationPolicy.activeConsentReceipt(
        receipt.exists(), receipt.getBoolean("revoked"), receipt.getString("version"), receipt.getString("role")
    )
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
    declaredAdult: Boolean = false,
    informedConsent: Boolean = false,
    guardianDeclared: Boolean = false
) {
    if (!(informedConsent && (declaredAdult != guardianDeclared))) {
        onAuthError("Se requiere autorización previa al acceso con Google (AUTH-CONSENT).")
        return
    }
    val clientId = context.googleWebClientId() ?: run {
        onAuthError("Configuración de Google Sign-In no encontrada.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    if (!consentExchange.compareAndSet(false, true)) return
    scope.launch {
        try {
            val activity = context.findActivity()
                ?: throw IllegalStateException("No se encontró la actividad para iniciar sesión.")
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val auth = Firebase.auth
                val signedIn = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await().user
                if (signedIn?.hasGoogleIdentity() == true) {
                    val role = if (guardianDeclared) RegistrationPolicy.GUARDIAN_CONSENT_ROLE else RegistrationPolicy.ADULT_CONSENT_ROLE
                    val consent = context.electronicConsents().document(signedIn.uid)
                    try {
                        val accepted = withTimeoutOrNull(15_000) {
                            val current = consent.get(Source.SERVER).await()
                            if (!current.exists()) {
                                consent.set(mapOf("role" to role, "version" to RegistrationPolicy.CONSENT_VERSION,
                                    "acceptedAt" to FieldValue.serverTimestamp(), "revoked" to false)).await()
                            } else if (!RegistrationPolicy.activeConsentReceipt(true, current.getBoolean("revoked"),
                                    current.getString("version"), current.getString("role")) ||
                                current.getString("role") != role) {
                                throw IllegalStateException("Consent unavailable")
                            }
                            true
                        }
                        check(accepted == true) { "Consent validation timed out" }
                    } catch (e: Exception) {
                        auth.signOut()
                        if (e is CancellationException) throw e
                        onAuthError("No pudimos registrar o confirmar tu consentimiento (AUTH-CONSENT).")
                        return@launch
                    }
                    onAuthSuccess()
                } else {
                    auth.signOut()
                    onAuthError("El acceso de Kiani requiere una cuenta de Google.")
                }
            } else {
                onAuthError("Tipo de credencial inesperado.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.d(TAG, "Google Sign-In cancelled")
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Google Sign-In failed: ${e.javaClass.simpleName}")
            onAuthError(when (e) {
                is FirebaseNetworkException -> "No pudimos conectar con Google. Revisa tu conexión y reintenta (AUTH-NET)."
                is FirebaseAuthException -> "Google no pudo verificar la cuenta con Kiani (${e.errorCode})."
                else -> "No pudimos iniciar sesión con Google. Intenta de nuevo (AUTH-OTHER)."
            })
        } finally {
            consentExchange.value = false
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.javaClass.simpleName}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
