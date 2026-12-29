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
import com.example.ui.viewmodel.PracticeReload
import com.example.ui.viewmodel.RecoveryNotice
import com.example.ui.pedagogy.profile.ProfileRoute
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.KianiDatabase
import com.example.data.local.KianiEducationRepository

@Composable
private fun privateLearningModel(): LocalMentiViewModel {
    val app = LocalContext.current.applicationContext
    return viewModel(factory = viewModelFactory {
        initializer { LocalMentiViewModel(KianiEducationRepository(KianiDatabase.open(app))) }
    })
}

@Composable
internal fun PrivateEntry(
    accessibility: AccessibilitySettings,
    prefs: AccessibilityPreferences,
    learningModel: @Composable () -> LocalMentiViewModel = { privateLearningModel() }
) {
    var adult by rememberSaveable { mutableStateOf(false) }
    if (!adult) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Kiani", style = MaterialTheme.typography.headlineLarge)
            Text("Espacio privado para estudiantes mayores de 18 años.")
            Text("Necesitas internet. Tu perfil se guarda en este dispositivo y puede verlo quien tenga acceso a él.")
            Button(onClick = { adult = true }, modifier = Modifier.testTag("private_adult")) {
                Text("Soy mayor de 18 años y quiero entrar")
            }
        }
        return
    }
    LocalClassicEntry(learningModel(), accessibility, prefs, onBackToWelcome = { adult = false }, allowRecovery = false)
}

@Composable
internal fun LocalClassicEntry(model: LocalMentiViewModel, accessibility: AccessibilitySettings,
                              prefs: AccessibilityPreferences, onBackToWelcome: () -> Unit,
                              onLegacyAccess: (() -> Unit)? = null, allowRecovery: Boolean = false) {
    val dashboard by model.dashboard.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val error by model.error.collectAsStateWithLifecycle()
    val registrationAvailable by model.registrationAvailable.collectAsStateWithLifecycle()
    val diagnostic by model.diagnostic.collectAsStateWithLifecycle()
    val retaking by model.retaking.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val lesson = model.lesson.collectAsStateWithLifecycle().value
    val game by model.minigame.collectAsStateWithLifecycle()
    val careFeedback by model.mochiCareFeedback.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message, error, dashboard) {
        if (dashboard != null) (message ?: error)?.let { snackbar.showSnackbar(it); model.clearMessage() }
    }
    val data = dashboard
    val profile = data?.profile
    var showSync by remember { mutableStateOf(false) }
    if(allowRecovery && showSync) { KianiSyncPanel(model,profile!=null,onClose={showSync=false},onLegacyAccess=onLegacyAccess);return }
    if (profile == null) {
        if(registrationAvailable) {
            KianiRegistrationForm(busy,error,model::register,onBackToWelcome,
                onRecover=if (allowRecovery) ({ showSync=true }) else null)
        } else {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (busy) { CircularProgressIndicator(); Text("Abriendo tu espacio Kiani…") }
                else {
                    Text(error ?: "No se pudo abrir tu espacio Kiani.", color = MaterialTheme.colorScheme.error)
                    Button(onClick = model::retryOpen, modifier = Modifier.testTag("retry_kiani_access")) { Text("Reintentar lectura") }
                    if (allowRecovery) TextButton(onClick = { showSync=true }) { Text("Recuperar cuenta Kiani") }
                    TextButton(onClick = onBackToWelcome) { Text("Volver") }
                }
            }
        }
        return
    }
    val navigation = model.education
    val route = navigation?.route?.collectAsStateWithLifecycle()?.value
    fun welcome() {
        model.leaveLocal()
        onBackToWelcome()
    }
    if (navigation != null) {
        val owner = ProfileOwner(profile.userId, "student", profile.grade)
        val bound = navigation.belongsTo(owner)
        LaunchedEffect(model, owner, route == ProfileRoute.Idle) { model.enterEducation() }
        when (val screen = if (bound) route else ProfileRoute.Checking) {
            is ProfileRoute.Diagnostic -> {
                ProfileHost(screen, onExit = { model.closeEducation(screen) },
                    modifier = Modifier.testTag("kiani_diagnostic_entry"), reduceMotion = false)
                return
            }
            ProfileRoute.Welcome -> {
                LaunchedEffect(screen) { welcome() }
                return
            }
            ProfileRoute.Hold -> {
                Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                    .padding(24.dp).testTag("profile_hold"), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("No pudimos comprobar tu recorrido. Conservamos tus datos.")
                    Button({ model.enterEducation(retry = true) }, Modifier.testTag("retry_profile")) {
                        Text("Reintentar lectura")
                    }
                    TextButton({ welcome() }) { Text("Volver a bienvenida") }
                }
                return
            }
            ProfileRoute.Home, ProfileRoute.Classic -> Unit
            else -> {
                Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                    Text("Abriendo tu recorrido…")
                }
                return
            }
        }
    }
    if (route == ProfileRoute.Classic ||
        (navigation == null && profile.entryStep(retaking) == ClassicEntry.DIAGNOSTIC)) {
        val canClose = !diagnostic.loading && !diagnostic.analyzing
        // Initial diagnosis has no return-to-welcome action. Android Back retains
        // its normal behavior; durable Room checkpoints resume on reopening.
        androidx.activity.compose.BackHandler(enabled = profile.testCompleted || !canClose) {
            if(profile.testCompleted && canClose)model.closeDiagnostic()
        }
        Column(Modifier.fillMaxSize().then(if(profile.testCompleted)Modifier.safeDrawingPadding() else Modifier).testTag("kiani_diagnostic_entry")) {
            if(profile.testCompleted)TextButton(onClick = model::closeDiagnostic, enabled = canClose) { Text("Volver a Inicio") }
            Box(Modifier.weight(1f)) {
                LearningTestScreen(state = diagnostic, hapticsEnabled = accessibility.hapticsEnabled,
                    onStart = model::startDiagnostic, onSelectOption = model::submit, onRetry = model::retryDiagnostic)
            }
        }
        return
    }
    val practiceOwner = ProfileOwner(profile.userId, "student", profile.grade)
    val recovery by model.recoveryNotice.collectAsStateWithLifecycle()
    val pendingReload by model.practiceReload.collectAsStateWithLifecycle()
    PracticeNotices(snackbar, practiceOwner, pendingReload, recovery,
        model::resolvePracticeReload, model::dismissRecovery)
    val unlocked = profile.userId.isNotBlank() && data.inventory.any {
        it.userId == profile.userId && it.catalogId == "ventaja_tema_interfaz" && it.quantity > 0L
    }
    val personal = if (unlocked) key(profile.userId) {
        LaunchedEffect(prefs) { prefs.migrateAccent(profile.userId) }
        val flow = remember(prefs) { prefs.settingsFor(profile.userId) }
        val settings by flow.collectAsStateWithLifecycle(initialValue = accessibility.copy(accentTheme = "indigo"))
        settings
    } else accessibility.copy(accentTheme = "indigo")
    com.example.ui.theme.MentiTheme(accessibility = personal) {
        KianiMainShell(
            privateProfile = true,
            onRestoreTopic = model::restoreTopic,
            data = data.copy(
                hasEducationalProfile = navigation?.homeEntry?.p1Completed == true,
                hasPausedDiagnostic = navigation?.homeEntry?.let { it.p1InProgress || it.legacyInProgress } == true
            ), pet = data.pet, lessonState = lesson, minigameState = game,
            accessibility = personal, generatingTopics = false, surpriseDismissed = false,
            snackbarHostState = snackbar,
            onGenerateTopics = model::addTopics,
            onStartLesson = model::startLesson,
            onStartMinigame = model::startGame,
            onDeleteTopic = model::hideTopic,
            onDismissEvolution = {}, onPostponeSurprise = {},
            onBeginLessonActivities = { model.beginActivities(lesson) }, onRequestLessonHint = { model.hint(lesson) },
            onExtraHint = if (model.syncEnabled) null else ({ model.extraHint(lesson) }), onToggleAlternativeExample = { model.alternative(lesson) },
            onEvaluateOpenAnswer = { model.remoteUnavailable() }, onAdvanceLessonActivity = { correct, score, weak -> model.advanceLesson(lesson, correct, score, weak) }, onCloseLesson = model::closeLesson,
            onRetryLessonSave = { model.retryLessonSave(lesson) },
            onAdvanceMinigameRound = model::advanceGame, onCloseMinigame = model::closeGame,
            onRetryGame = { model.retryGame(game) },
            onCareForPet = model::care, onBuyShopItem = model::buy, onEquipItem = model::equip,
            onSetThemeMode = { scope.launch { prefs.setThemeMode(it) } },
            onSetHighContrast = { scope.launch { prefs.setHighContrast(it) } },
            onSetFontStyle = { scope.launch { prefs.setFontStyle(it) } },
            onSetFontScale = { scope.launch { prefs.setFontScale(it) } },
            onSetHaptics = { scope.launch { prefs.setHapticsEnabled(it) } },
            onSetAccentTheme = { accent -> if (unlocked) scope.launch { prefs.setAccentTheme(accent, profile.userId) } },
            onSaveProfileSettings = model::settings, onRetakeTest = model::openDiagnostic,
            onSignOut = { welcome() }, onRetrySync = model::retryOpen, onHatchMochi = model::hatch,
            connectedRecommendation = { courseId ->
                navigation?.recommendedAdvice(practiceOwner, courseId)
            },
            onRecordVerifiedPractice = { course, method, correct, total, attemptId ->
                model.recordVerifiedPractice(practiceOwner, course, method, correct, total, attemptId)
            },
            mochiCareFeedback = careFeedback, onMochiClipComplete = model::onMochiAnimationCompleted
        )
    }
}

/** Only the two approved fields, persisted atomically when the student confirms. */
@Composable
internal fun KianiRegistrationForm(busy:Boolean,error:String?,onRegister:(String,String)->Unit,
                                   onBack:()->Unit,onRecover:(()->Unit)?) {
    var nickname by rememberSaveable { mutableStateOf("") }
    var grade by rememberSaveable { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp)
        .testTag("kiani_registration_form"),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        Text("Tu perfil de aprendizaje",style=MaterialTheme.typography.headlineMedium)
        Text("Elige un apodo y tu nivel educativo. No necesitas iniciar sesión.")
        OutlinedTextField(nickname,{nickname=it.take(36)},label={Text("Apodo")},singleLine=true,
            enabled=!busy,modifier=Modifier.fillMaxWidth().testTag("local_nickname"))
        Text("Usa un apodo de 2 a 36 caracteres, sin correo ni números de identificación.")
        Box {
            OutlinedButton(onClick={expanded=true},enabled=!busy,modifier=Modifier.fillMaxWidth().testTag("local_grade")) {
                Text(grade?.let(EducationLevels::label) ?: "Selecciona tu nivel educativo")
            }
            DropdownMenu(expanded,{expanded=false}) {
                EducationLevels.labels.forEach{(key,label)->
                    DropdownMenuItem(text={Text(label)},onClick={grade=key;expanded=false},
                        modifier=Modifier.testTag("local_grade_$key"))
                }
            }
        }
        if(busy) CircularProgressIndicator()
        error?.let {Text(it,color=MaterialTheme.colorScheme.error)}
        Button(onClick={onRegister(nickname,requireNotNull(grade))},
            enabled=!busy&&grade!=null&&RegistrationPolicy.nickname(nickname)!=null,
            modifier=Modifier.fillMaxWidth().testTag("local_register")) {Text("Continuar al diagnóstico")}
        if (onRecover != null) TextButton(onClick=onRecover,enabled=!busy){Text("Recuperar cuenta Kiani")}
        TextButton(onClick=onBack,enabled=!busy){Text("Volver")}
    }
}

@Composable
internal fun PracticeNotices(
    snackbar: SnackbarHostState,
    owner: ProfileOwner,
    reload: PracticeReload<ProfileOwner>?,
    recovery: RecoveryNotice?,
    resolve: (PracticeReload<ProfileOwner>, Boolean) -> Unit,
    dismiss: (RecoveryNotice) -> Unit
) {
    // Interrupt the informational notice without consuming it while an action is pending.
    if (reload != null) {
        PracticeReloadNotice(snackbar, reload, owner.account, owner.grade, resolve)
    } else {
        PracticeRecoveryNotice(snackbar, recovery, owner.account, dismiss)
    }
}

@Composable
internal fun PracticeReloadNotice(
    snackbar: SnackbarHostState,
    pendingReload: PracticeReload<ProfileOwner>?,
    account: String?,
    grade: String?,
    resolve: (PracticeReload<ProfileOwner>, Boolean) -> Unit
) {
    LaunchedEffect(snackbar, pendingReload, account, grade) {
        val request = pendingReload ?: return@LaunchedEffect
        val sameProfile = request.owner.account == account && request.owner.grade == grade
        val retry = sameProfile && snackbar.showSnackbar(
            message = request.purchaseReceipt ?: "Práctica guardada. El perfil aún no se ha actualizado.",
            actionLabel = "Actualizar",
            withDismissAction = true,
            duration = SnackbarDuration.Indefinite
        ) == SnackbarResult.ActionPerformed
        resolve(request, retry)
    }
}

@Composable
internal fun PracticeRecoveryNotice(
    snackbar: SnackbarHostState,
    notice: RecoveryNotice?,
    account: String?,
    dismiss: (RecoveryNotice) -> Unit
) {
    LaunchedEffect(snackbar, notice, account) {
        if (notice == null || account == null) return@LaunchedEffect
        if (notice.account == account) {
            snackbar.showSnackbar(
                message = notice.message,
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
        }
        dismiss(notice)
    }
}
