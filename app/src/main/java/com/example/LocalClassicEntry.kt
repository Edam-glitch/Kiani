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
import com.example.integration.Mochi3dConnection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EducationLevels
import com.example.data.security.RegistrationPolicy
import com.example.data.preferences.AccessibilityPreferences
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.screens.LearningTestScreen
import com.example.ui.viewmodel.LocalMentiViewModel
import com.example.ui.viewmodel.LessonSessionUiState
import com.example.ui.viewmodel.MinigameUiState
import kotlinx.coroutines.launch

@Composable
internal fun LocalClassicEntry(model: LocalMentiViewModel, accessibility: AccessibilitySettings,
                              prefs: AccessibilityPreferences, onBackToWelcome: () -> Unit) {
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
    if(showSync) { KianiSyncPanel(model,profile!=null) {showSync=false};return }
    if (profile == null) {
        var nickname by rememberSaveable { mutableStateOf("") }
        var grade by rememberSaveable { mutableStateOf("autodidacta") }
        var expanded by remember { mutableStateOf(false) }
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Tu perfil de aprendizaje", style = MaterialTheme.typography.headlineMedium)
            Text("El apodo y el nivel se guardan solo en este dispositivo. No necesitas enviar tu edad ni tus credenciales.")
            OutlinedTextField(nickname, { nickname = it }, label = { Text("Apodo") },
                singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("local_nickname"))
            Text("Usa un apodo de 2 a 36 caracteres, sin correo ni números de identificación.")
            Box {
                OutlinedButton(onClick = { expanded = true }, enabled = !busy) { Text(EducationLevels.label(grade)) }
                DropdownMenu(expanded, { expanded = false }) {
                    EducationLevels.labels.forEach { (key, label) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = { grade = key; expanded = false })
                    }
                }
            }
            if (busy) CircularProgressIndicator()
            error?.let { Text(it, color = MaterialTheme.colorScheme.error); TextButton(onClick = model::retryOpen) { Text("Reintentar lectura") } }
            Button(onClick = { model.register(nickname, grade) }, enabled = !busy && RegistrationPolicy.nickname(nickname) != null,
                modifier = Modifier.fillMaxWidth().testTag("local_register")) { Text("COMENZAR") }
            if(model.syncEnabled) OutlinedButton(onClick={showSync=true},enabled=!busy) {Text("Recuperar cuenta Kiani")}
            TextButton(onClick = onBackToWelcome, enabled = !busy) { Text("Volver") }
        }
        return
    }
    if (!profile.testCompleted || retaking) {
        LearningTestScreen(state = diagnostic, hapticsEnabled = accessibility.hapticsEnabled,
            onStart = model::startDiagnostic, onSelectOption = model::submit, onRetry = model::retryDiagnostic)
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
        onSaveProfileSettings = model::settings, onRetakeTest = model::retake,
        onSignOut = onBackToWelcome, onRetrySync = model::retryOpen, onHatchMochi = model::hatch,
        mochiCareFeedback = careFeedback, onMochiClipComplete = model::onMochiAnimationCompleted,
        onOpenMochi3d = if (remember(context) { Mochi3dConnection.available(context) }) {
            { Mochi3dConnection.open(context, scope, model) }
        } else null,
        independentMode = true, onManageSync = {showSync=true}
    )
}
