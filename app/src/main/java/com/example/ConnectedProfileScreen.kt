package com.example

import androidx.compose.foundation.layout.*
import androidx.activity.compose.BackHandler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.KianiDatabase
import com.example.data.model.StudentProfile
import com.example.data.preferences.AccessibilitySettings
import com.example.firebase.hasActiveElectronicConsent
import com.example.firebase.hasGoogleIdentity
import com.example.firebase.hasVerifiedGoogleSession
import com.example.ui.pedagogy.profile.*
import com.example.ui.viewmodel.MentiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

/** Reuses the existing P1 activities, results and revision-aware session in the Google route. */
@Composable
internal fun ConnectedProfileScreen(
    profile: StudentProfile,
    viewModel: MentiViewModel,
    accessibility: AccessibilitySettings,
    onExit: () -> Unit,
    onBackup: () -> Unit,
    onSaved: () -> Unit,
    onChangeAccount: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val lease = remember(profile.userId, profile.grade) {
        ProfileLease(ConnectedProfileStore.owner(profile.userId, profile.grade))
    }
    val active = remember(lease) { AtomicReference<ProfileLease?>(lease) }
    val store = remember(lease, context) {
        ConnectedProfileStore.open(
            KianiDatabase.open(context),
            activeLease = { active.get() },
            sessionActive = {
                val user = Firebase.auth.currentUser
                hasValidatedInternet(context) && user != null && user.uid == profile.userId && user.hasGoogleIdentity()
            },
            consentActive = {
                val user = Firebase.auth.currentUser
                if (user == null || user.uid != profile.userId) false
                else withTimeoutOrNull(15_000) {
                    user.hasVerifiedGoogleSession() && user.hasActiveElectronicConsent()
                } ?: throw IOException("No se pudo verificar la autorización")
            }
        )
    }
    val route = remember(lease, store) { ProfileRoute.Diagnostic(ProfileSession(lease, store)) }
    DisposableEffect(route) {
        onDispose {
            active.set(null)
            route.release()
        }
    }
    val frame by route.session.frames.collectAsStateWithLifecycle()
    val result = remember(frame) { route.session.confirmedOutput(frame) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val saving = submitting || frame.page == ProfilePage.Saving || frame.page == ProfilePage.Loading
    BackHandler(enabled = submitting) { }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(enabled = !saving, onClick = onChangeAccount) { Text("Cambiar cuenta") }
            TextButton(enabled = !saving, onClick = onBackup) { Text("Copia de seguridad") }
        }
        if (result != null) {
            Button(
                enabled = !saving,
                onClick = {
                    val confirmed = route.session.confirmedOutput(frame) ?: return@Button
                    submitting = true
                    error = null
                    scope.launch {
                        try {
                            val response = viewModel.completeConnectedProfile(confirmed, profile.grade)
                            if (response.isSuccess) onSaved()
                            else error = "No se pudo sincronizar el perfil. Tu diagnóstico está guardado. Reintenta."
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            error = "No se pudo sincronizar el perfil. Reintenta."
                        } finally {
                            submitting = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("connected_p1_confirm")
            ) { Text(if (submitting) "Guardando perfil…" else "Guardar perfil y continuar") }
            error?.let { Text(it, Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.error) }
        }
        Box(Modifier.weight(1f)) {
            if (submitting) CircularProgressIndicator(Modifier.padding(24.dp))
            else ProfileHost(route, onExit = onExit, modifier = Modifier.fillMaxSize(), reduceMotion = true)
        }
    }
}
