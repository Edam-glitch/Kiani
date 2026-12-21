package com.example

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EducationLevels
import com.example.data.security.RegistrationPolicy
import com.example.data.preferences.AccessibilityPreferences
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.screens.LearningTestScreen
import com.example.ui.viewmodel.LocalMentiViewModel
import com.example.ui.pedagogy.profile.ProfileHost
import com.example.ui.pedagogy.profile.ProfileOwner
import com.example.ui.pedagogy.profile.ProfileRoute
import kotlinx.coroutines.launch

/** Historical test fixture; never packaged in the online-only production APK. */
internal fun resolveKianiAccessRoute(requested: String, hasProfile: Boolean, loading: Boolean): String =
    if (requested != "auto") requested else if (hasProfile) "local" else if (loading) "loading" else "welcome"

@Composable
internal fun KianiAccessContent(model: LocalMentiViewModel, accessibility: AccessibilitySettings,
                                prefs: AccessibilityPreferences, route: String, onRoute: (String) -> Unit,
                                onLegacyAccess: (() -> Unit)? = null) {
    val dashboard by model.dashboard.collectAsStateWithLifecycle()
    when (route) {
        "loading" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        "local" -> LocalClassicEntry(model, accessibility, prefs, allowRecovery = true, onBackToWelcome = { onRoute("welcome") },
            onLegacyAccess = onLegacyAccess)
        "recovery" -> KianiSyncPanel(model, dashboard?.profile != null,
            onClose = { onRoute(if (dashboard?.profile != null) "local" else "welcome") },
            recoveryOnly = true, onLegacyAccess = onLegacyAccess)
        else -> Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp)) {
            Button(onClick = { onRoute("local") }, modifier = Modifier.testTag("begin_local")) { Text("COMENZAR") }
        }
    }
}
