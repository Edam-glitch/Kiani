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
import com.example.data.model.StudentProfile
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.pedagogy.profile.*
import com.example.ui.viewmodel.MentiViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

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
    val access = remember(profile.userId, profile.grade, context) {
        ConnectedProfileAccess(context, profile.userId, profile.grade)
    }
    val route = remember(access) { ProfileRoute.Diagnostic(ProfileSession(access.lease, access.store)) }
    DisposableEffect(route) {
        onDispose {
            access.close()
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
