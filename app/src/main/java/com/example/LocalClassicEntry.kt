package com.example

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import com.example.integration.Mochi3dConnection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.AccessibilityPreferences
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LearningTestScreen
import com.example.ui.viewmodel.LocalMentiViewModel
import kotlinx.coroutines.launch

/** Initial routing depends exclusively on local data, never on a cached Google session. */
internal fun resolveKianiAccessRoute(requested: String, hasProfile: Boolean, loading: Boolean): String =
    if (requested != "auto") requested else if (hasProfile) "local" else if (loading) "loading" else "welcome"

@Composable
internal fun KianiAccessContent(model: LocalMentiViewModel, accessibility: AccessibilitySettings,
                                prefs: AccessibilityPreferences, route: String, onRoute: (String) -> Unit,
                                onLegacyAccess: (() -> Unit)? = null) {
    val dashboard by model.dashboard.collectAsStateWithLifecycle()
    when (route) {
        "loading" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        "local" -> LocalClassicEntry(model, accessibility, prefs, onBackToWelcome = { onRoute("welcome") },
            onLegacyAccess = onLegacyAccess)
        "recovery" -> KianiSyncPanel(model, dashboard?.profile != null,
            onClose = { onRoute(if (dashboard?.profile != null) "local" else "welcome") },
            recoveryOnly = true, onLegacyAccess = onLegacyAccess)
        else -> AuthScreen(onAuthSuccess = {}, onBeginLocal = {
            onRoute("local")
            if (dashboard?.profile == null) model.beginAccess()
        }, googleAvailable = false, onRecoverKiani = { onRoute("recovery") },
            onLegacyAccess = onLegacyAccess)
    }
}

@Composable
internal fun LocalClassicEntry(model: LocalMentiViewModel, accessibility: AccessibilitySettings,
                              prefs: AccessibilityPreferences, onBackToWelcome: () -> Unit,
                              onLegacyAccess: (() -> Unit)? = null) {
    val dashboard by model.dashboard.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val error by model.error.collectAsStateWithLifecycle()
    val diagnostic by model.diagnostic.collectAsStateWithLifecycle()
    val retaking by model.retaking.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lesson by model.lesson.collectAsStateWithLifecycle()
    val game by model.minigame.collectAsStateWithLifecycle()
    val careFeedback by model.mochiCareFeedback.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message, error, dashboard) {
        if (dashboard != null) (message ?: error)?.let { snackbar.showSnackbar(it); model.clearMessage() }
    }
    val data = dashboard
    val profile = data?.profile
    var showSync by remember { mutableStateOf(false) }
    if(showSync) { KianiSyncPanel(model,profile!=null,onClose={showSync=false},onLegacyAccess=onLegacyAccess);return }
    if (profile == null) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (busy) { CircularProgressIndicator(); Text("Abriendo tu espacio Kiani…") }
            else {
                Text(error ?: "No se pudo abrir tu espacio Kiani.", color = MaterialTheme.colorScheme.error)
                Button(onClick = model::beginAccess, modifier = Modifier.testTag("retry_kiani_access")) { Text("Reintentar") }
                TextButton(onClick = { showSync=true }) { Text("Recuperar cuenta Kiani") }
                TextButton(onClick = onBackToWelcome) { Text("Volver") }
            }
        }
        return
    }
    if (retaking) {
        val canClose = !diagnostic.loading && !diagnostic.analyzing
        androidx.activity.compose.BackHandler(enabled = true) { if (canClose) model.closeDiagnostic() }
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TextButton(onClick = model::closeDiagnostic, enabled = canClose) { Text("Volver a Inicio") }
            Box(Modifier.weight(1f)) {
                LearningTestScreen(state = diagnostic, hapticsEnabled = accessibility.hapticsEnabled,
                    onStart = model::startDiagnostic, onSelectOption = model::submit, onRetry = model::retryDiagnostic)
            }
        }
        return
    }
    KianiMainShell(
        data = data, pet = data.pet, lessonState = lesson, minigameState = game,
        accessibility = accessibility, generatingTopics = false, surpriseDismissed = false,
        snackbarHostState = snackbar,
        onGenerateTopics = model::addTopics,
        onStartLesson = model::startLesson,
        onStartMinigame = model::startGame,
        onDeleteTopic = model::hideTopic,
        onDismissEvolution = {}, onPostponeSurprise = {},
        onBeginLessonActivities = model::beginActivities, onRequestLessonHint = model::hint, onToggleAlternativeExample = model::alternative,
        onEvaluateOpenAnswer = { model.remoteUnavailable() }, onAdvanceLessonActivity = model::advanceLesson, onCloseLesson = model::closeLesson,
        onAdvanceMinigameRound = model::advanceGame, onCloseMinigame = model::closeGame,
        onCareForPet = model::care, onBuyShopItem = model::buy, onEquipItem = model::equip,
        onSetThemeMode = { scope.launch { prefs.setThemeMode(it) } },
        onSetHighContrast = { scope.launch { prefs.setHighContrast(it) } },
        onSetFontStyle = { scope.launch { prefs.setFontStyle(it) } },
        onSetFontScale = { scope.launch { prefs.setFontScale(it) } },
        onSetHaptics = { scope.launch { prefs.setHapticsEnabled(it) } },
        onSetAccentTheme = { scope.launch { prefs.setAccentTheme(it) } },
        onSaveProfileSettings = model::settings, onRetakeTest = model::openDiagnostic,
        onSignOut = onBackToWelcome, onRetrySync = model::retryOpen, onHatchMochi = model::hatch,
        mochiCareFeedback = careFeedback, onMochiClipComplete = model::onMochiAnimationCompleted,
        onOpenMochi3d = if (remember(context) { Mochi3dConnection.available(context) }) {
            { Mochi3dConnection.open(context, scope, model) }
        } else null,
        independentMode = true, onManageSync = {showSync=true}
    )
}
