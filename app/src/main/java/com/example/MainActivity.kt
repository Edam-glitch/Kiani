package com.example

import android.os.Bundle
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.CancellationException
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.EvaluationType
import com.example.data.model.InventoryItem
import com.example.data.model.LearningTopic
import com.example.data.model.ShopItem
import com.example.data.model.StudentProfile
import com.example.data.model.VirtualPet
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.KaleMethod
import com.example.data.preferences.AccessibilityPreferences
import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.FontStyleOption
import com.example.data.preferences.SessionRecoveryStore
import com.example.data.preferences.ThemeMode
import com.example.data.repository.GeminiAiRepository
import com.example.data.ai.KianiHttpsLearningGateway
import com.example.data.repository.MentiFirestoreRepository
import com.example.firebase.authStateFlow
import com.example.firebase.hasVerifiedGoogleSession
import com.example.firebase.hasActiveElectronicConsent
import com.example.firebase.consentExchangeInProgress
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.integration.Mochi3dConnection
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.LearningTestScreen
import com.example.ui.screens.LessonPlayerScreen
import com.example.ui.screens.MinigameScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PetWorldScreen
import com.example.ui.screens.ProfileRevealAndHatchScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.theme.MentiTheme
import com.example.ui.viewmodel.DashboardData
import com.example.ui.viewmodel.LessonSessionUiState
import com.example.ui.viewmodel.MentiViewModel
import com.example.ui.viewmodel.MochiCareFeedback
import com.example.ui.viewmodel.MinigameUiState
import com.example.ui.viewmodel.SyncState
import com.example.ui.viewmodel.ProfileSyncFailure
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import androidx.compose.material3.Button
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal const val ROUTE_HOME = "home"
internal const val ROUTE_LEARN = "learn"
internal const val ROUTE_PROGRESS = "progress"
internal const val ROUTE_PROFILE = "profile"
internal const val ROUTE_PET = "pet"

private enum class MainTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    LEARN(ROUTE_LEARN, R.string.nav_learn, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    PET(ROUTE_PET, R.string.nav_pet, Icons.Rounded.Pets, Icons.Outlined.Pets),
    PROFILE(ROUTE_PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person)
}

internal class AccountViewModels : ViewModel() {
    private var uid: String? = null
    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    fun forAccount(nextUid: String?): ViewModelStoreOwner {
        if (uid != nextUid) {
            owner.viewModelStore.clear()
            uid = nextUid
        }
        return owner
    }

    override fun onCleared() = owner.viewModelStore.clear()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val a11yPrefs = AccessibilityPreferences(applicationContext)

        setContent {
            val accessibility by a11yPrefs.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AccessibilitySettings()
            )
            val internet by rememberValidatedInternet()
            val firebaseConfigured = remember {
                FirebaseApp.getApps(applicationContext).any { it.name == FirebaseApp.DEFAULT_APP_NAME }
            }
            MentiTheme(accessibility = accessibility) {
                KianiOnlineGate(internet, firebaseConfigured) {
            val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser
            )

            val accountModels: AccountViewModels = viewModel(factory = viewModelFactory {
                initializer { AccountViewModels() }
            })
            val consentPending by consentExchangeInProgress.collectAsStateWithLifecycle()
            val user = currentUser
            val accountOwner = accountModels.forAccount(user?.uid)
            var verificationAttempt by remember(user?.uid) { mutableStateOf(0) }
            var verified by remember(user?.uid, verificationAttempt) { mutableStateOf(false) }
            var verificationError by remember(user?.uid, verificationAttempt) { mutableStateOf<ProfileSyncFailure?>(null) }
            var consentUnavailable by remember(user?.uid, verificationAttempt) { mutableStateOf(false) }
            LaunchedEffect(user?.uid, verificationAttempt, consentPending) {
                if (user == null || consentPending) return@LaunchedEffect
                try {
                    val isGoogle = withTimeoutOrNull(15_000) { user.hasVerifiedGoogleSession() }
                    if (isGoogle == null) {
                        verificationError = ProfileSyncFailure.NETWORK
                        return@LaunchedEffect
                    }
                    if (Firebase.auth.currentUser?.uid == user.uid) {
                        if (!isGoogle) Firebase.auth.signOut() else {
                            val consent = withTimeoutOrNull(15_000) { user.hasActiveElectronicConsent(applicationContext) }
                            if (Firebase.auth.currentUser?.uid == user.uid) {
                                when (consent) {
                                    true -> verified = true
                                    false -> consentUnavailable = true
                                    null -> verificationError = ProfileSyncFailure.NETWORK
                                }
                            }
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    verificationError = ProfileSyncFailure.from(error)
                }
            }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (user == null || consentPending) {
                        AuthScreen(onAuthSuccess = {})
                    } else if (!verified) {
                        val scope = rememberCoroutineScope()
                        val context = LocalContext.current
                        val credentials = remember(context) { CredentialManager.create(context) }
                        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val failure = verificationError
                                Text(
                                    if (consentUnavailable) "No encontramos una autorización vigente en Kiani. Vuelve a iniciar sesión para comprobarla."
                                    else failure?.message ?: "Verificando sesión…",
                                    textAlign = TextAlign.Center
                                )
                                if (consentUnavailable || (failure != null && failure != ProfileSyncFailure.AUTH)) {
                                    TextButton(onClick = { verificationAttempt++ }) { Text("Reintentar") }
                                }
                                TextButton(onClick = { signOutUser(credentials, scope) }) {
                                    Text(if (consentUnavailable) "Volver a iniciar sesión" else "Cambiar cuenta")
                                }
                            }
                        }
                    } else {
                        key(user.uid) {
                            AuthenticatedMentiApp(
                                currentUserId = user.uid,
                                accountOwner = accountOwner,
                                accessibility = accessibility,
                                a11yPrefs = a11yPrefs
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedMentiApp(
    currentUserId: String,
    accountOwner: ViewModelStoreOwner,
    accessibility: AccessibilitySettings,
    a11yPrefs: AccessibilityPreferences
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var signingOut by remember { mutableStateOf(false) }
    val changeAccount: () -> Unit = {
        if (!signingOut) {
            signingOut = true
            signOutUser(credentialManager, scope)
        }
    }

    val viewModel: MentiViewModel = viewModel(
        viewModelStoreOwner = accountOwner,
        factory = viewModelFactory {
            initializer {
                val app = context.applicationContext
                MentiViewModel(
                    repository = MentiFirestoreRepository(app, currentUserId),
                    aiRepository = GeminiAiRepository(
                        accountUid = currentUserId,
                        gateway = BuildConfig.KIANI_AI_GATEWAY_URL.takeIf { it.isNotBlank() }
                            ?.let { KianiHttpsLearningGateway(it, currentUserId) }
                    ),
                    currentUserId = currentUserId,
                    sessionRecoveryStore = SessionRecoveryStore(app.applicationContext)
                )
            }
        }
    )

    val onboardingSaving by viewModel.onboardingSaving.collectAsStateWithLifecycle()
    val registrationNotice by viewModel.registrationNotice.collectAsStateWithLifecycle()
    val dashboardSync by viewModel.dashboardState.collectAsStateWithLifecycle()
    val diagnosticState by viewModel.diagnosticState.collectAsStateWithLifecycle()
    val lessonState by viewModel.lessonState.collectAsStateWithLifecycle()
    val minigameState by viewModel.minigameState.collectAsStateWithLifecycle()
    val generatingTopics by viewModel.generatingTopics.collectAsStateWithLifecycle()
    val surpriseDismissed by viewModel.surpriseDismissed.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var retakingTest by rememberSaveable { mutableStateOf(false) }
    var p1Open by rememberSaveable { mutableStateOf(true) }
    var diagnosticLookup by remember { mutableStateOf(0) }
    var showBackup by rememberSaveable { mutableStateOf(false) }
    val recoveryStore = remember(context) { SessionRecoveryStore(context.applicationContext) }
    if (signingOut) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Cerrando sesión…")
        }
        return
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val message = snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeSnackbar()
        }
    }

    val sync = dashboardSync
    if (sync !is SyncState.Ready) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (sync) {
                is SyncState.Loading -> {
                    CircularProgressIndicator()
                    Text("Cargando tu perfil…", Modifier.padding(top = 16.dp))
                }
                is SyncState.Error -> {
                    Text(sync.failure.message, textAlign = TextAlign.Center)
                    if (sync.failure != ProfileSyncFailure.AUTH) {
                        Button(onClick = { viewModel.retrySync() }) { Text("Reintentar") }
                    }
                    TextButton(onClick = changeAccount) { Text("Cambiar cuenta") }
                }
                else -> Unit
            }
        }
        return
    }
    run {
            val originalData = classicDashboard(sync)
            val data = originalData.copy(hasEducationalProfile =
                originalData.profile?.profileExplanation?.startsWith("Perfil educativo P1:") == true)
            val profile = data.profile
            val pet = data.pet

            // A new online account must finish registration before entering Kiani.
            if (shouldShowRegistration(profile)) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) {
                OnboardingScreen(
                    hapticsEnabled = accessibility.hapticsEnabled,
                    submitting = onboardingSaving,
                    saveError = registrationNotice,
                    onChangeAccount = changeAccount,
                    draft = profile,
                    onComplete = { nick, age, gender, grade ->
                        viewModel.completeOnboarding(nick, age, gender, grade)
                    }
                )
                    }
                }
                return
            }

            var autoErrorBypass by remember(profile?.userId, profile?.grade) { mutableStateOf(false) }
            // Android restores logical P1 records before application startup. Adopt only
            // the matching grade/UID after verifying Google and current server consent.
            if (profile != null) {
                var autoRetry by remember(profile.userId, profile.grade) { mutableStateOf(0) }
                var restored by remember(profile.userId, profile.grade, autoRetry) {
                    mutableStateOf<com.example.ui.pedagogy.profile.AutomaticProfileRestore?>(null)
                }
                var autoError by remember(profile.userId, profile.grade, autoRetry) { mutableStateOf(false) }
                var verifyingBackupExit by remember(profile.userId, profile.grade, autoRetry) { mutableStateOf(false) }
                var conflictAcknowledged by remember(profile.userId, profile.grade, autoRetry) { mutableStateOf(false) }
                LaunchedEffect(profile.userId, profile.grade, autoRetry) {
                    try {
                        ConnectedProfileAccess(context, currentUserId, profile.grade).use { access ->
                            restored = access.restoreAutomatic()
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        autoError = true
                    }
                }
                if (!showBackup && !autoErrorBypass && (restored == null ||
                    (restored == com.example.ui.pedagogy.profile.AutomaticProfileRestore.CONFLICT && !conflictAcknowledged))) {
                    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        when {
                            autoError -> {
                                Text("No pudimos comprobar tu copia automática. Tus datos no se han borrado.")
                                Button(enabled = !verifyingBackupExit, onClick = { autoRetry++ }) { Text("Reintentar") }
                                TextButton(enabled = !verifyingBackupExit, onClick = { showBackup = true }) { Text("Recuperación manual") }
                                if (profile.testCompleted) {
                                    TextButton(enabled = !verifyingBackupExit, onClick = {
                                        verifyingBackupExit = true
                                        scope.launch {
                                            try {
                                                ConnectedProfileAccess(context, currentUserId, profile.grade).use { access ->
                                                    if (access.consentActive()) autoErrorBypass = true
                                                }
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (_: Exception) {
                                                // Still fail closed on authorization errors.
                                            } finally {
                                                verifyingBackupExit = false
                                            }
                                        }
                                    }) { Text("Continuar con mi perfil sincronizado") }
                                }
                            }
                            restored == com.example.ui.pedagogy.profile.AutomaticProfileRestore.CONFLICT -> {
                                Text("Encontramos una copia automática diferente. Se conservó sin sustituir tu progreso.")
                                Button(onClick = { conflictAcknowledged = true }) { Text("Continuar sin reemplazar") }
                                TextButton(onClick = { showBackup = true }) { Text("Copia manual") }
                            }
                            else -> {
                                CircularProgressIndicator()
                                Text("Comprobando tu copia de seguridad…", Modifier.padding(top = 16.dp))
                            }
                        }
                        TextButton(onClick = changeAccount) { Text("Cambiar cuenta") }
                    }
                    return
                }
            }

            if (showBackup && profile != null) {
                ConnectedDiagnosticBackupScreen(
                    userId = currentUserId,
                    grade = profile.grade,
                    store = recoveryStore,
                    onClose = { showBackup = false },
                    onRestored = {
                        // An explicitly selected, successfully restored manual copy is safe
                        // to open. Preserve any damaged automatic staging file for recovery.
                        autoErrorBypass = true
                        retakingTest = profile.testCompleted
                        showBackup = false
                        p1Open = true
                        diagnosticLookup++
                        viewModel.resetDiagnosticForRoute()
                    }
                )
                return
            }

            // A classic draft retains its existing meaning. New diagnostics use P1,
            // through the same authorized Google registration flow.
            if (profile != null && profile.entryStep(retakingTest) == ClassicEntry.DIAGNOSTIC) {
                var legacyDraft by remember(profile.userId, profile.grade, diagnosticLookup) { mutableStateOf<Boolean?>(null) }
                var lookupError by remember(profile.userId, profile.grade, diagnosticLookup) { mutableStateOf(false) }
                LaunchedEffect(profile.userId, profile.grade, diagnosticLookup) {
                    try {
                        legacyDraft = recoveryStore.loadDiagnosticCheckpoint(currentUserId, profile.grade) != null
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        lookupError = true
                    }
                }
                if (legacyDraft == null) {
                    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        if (lookupError) {
                            Text("No pudimos recuperar el diagnóstico existente.")
                            Button(onClick = { diagnosticLookup++ }) { Text("Reintentar") }
                        } else CircularProgressIndicator()
                        TextButton(onClick = changeAccount) { Text("Cambiar cuenta") }
                    }
                    return
                }
                if (legacyDraft == false) {
                    if (p1Open) {
                        ConnectedProfileScreen(profile, viewModel, accessibility,
                            onExit = {
                                if (profile.testCompleted) retakingTest = false
                                else p1Open = false
                            },
                            onBackup = { showBackup = true },
                            onSaved = { retakingTest = false },
                            onChangeAccount = changeAccount)
                    } else {
                        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Completa tu diagnóstico educativo para continuar.")
                            Button(onClick = { p1Open = true }) { Text("Abrir diagnóstico") }
                            TextButton(onClick = { showBackup = true }) { Text("Copia de seguridad") }
                            TextButton(onClick = changeAccount) { Text("Cambiar cuenta") }
                        }
                    }
                    return
                }
                if (retakingTest && diagnosticState.completedAnalysis != null) {
                    retakingTest = false
                } else {
                    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            TextButton(onClick = changeAccount) { Text("Cambiar cuenta") }
                            TextButton(enabled = !diagnosticState.loading && !diagnosticState.analyzing,
                                onClick = { showBackup = true }) { Text("Copia de seguridad") }
                        }
                        Box(Modifier.weight(1f)) {
                            LearningTestScreen(
                                state = diagnosticState,
                                hapticsEnabled = accessibility.hapticsEnabled,
                                onStart = { viewModel.startOrResumeDiagnosticTest() },
                                onSelectOption = { viewModel.submitDiagnosticAnswer(it) },
                                onRetry = { viewModel.retryDiagnosticStep() }
                            )
                        }
                    }
                    return
                }
            }

            val mochiCareFeedback by viewModel.mochiCareFeedback.collectAsStateWithLifecycle()
            KianiMainShell(
                data = data,
                pet = pet,
                lessonState = lessonState,
                minigameState = minigameState,
                accessibility = accessibility,
                generatingTopics = generatingTopics,
                surpriseDismissed = surpriseDismissed,
                snackbarHostState = snackbarHostState,
                onGenerateTopics = { input, onDone ->
                    viewModel.generateLearningPathForTopics(input, onDone)
                },
                onStartLesson = { topic, idx, type ->
                    viewModel.startLessonOrAssessment(topic, idx, type)
                },
                onStartMinigame = { topic -> viewModel.startAdaptiveMinigame(topic) },
                onDeleteTopic = { id -> viewModel.deleteTopic(id) },
                onDismissEvolution = { viewModel.dismissEvolutionBanner() },
                onPostponeSurprise = { viewModel.postponeSurpriseChallenge() },
                onBeginLessonActivities = { viewModel.beginLessonActivities() },
                onRequestLessonHint = { viewModel.requestLessonHint() },
                onToggleAlternativeExample = { viewModel.toggleAlternativeExample() },
                onEvaluateOpenAnswer = { viewModel.evaluateOpenActivityAnswer(it) },
                onAdvanceLessonActivity = { right, scoreFrac, weak ->
                    viewModel.advanceLessonActivity(right, scoreFrac, weak)
                },
                onCloseLesson = { viewModel.clearLessonSession() },
                onAdvanceMinigameRound = { won -> viewModel.advanceMinigameRound(won) },
                onCloseMinigame = { viewModel.clearMinigame() },
                onCareForPet = { action, item -> viewModel.careForPet(action, item) },
                onBuyShopItem = { item -> viewModel.buyShopItem(item) },
                onEquipItem = { item -> viewModel.equipItem(item) },
                mochiCareFeedback = mochiCareFeedback,
                onMochiClipComplete = viewModel::onMochiAnimationCompleted,
                onOpenMochi3d = if (remember(context) { Mochi3dConnection.available(context) }) {
                    { Mochi3dConnection.open(context, scope, viewModel) }
                } else null,
                onSetThemeMode = { mode -> scope.launch { a11yPrefs.setThemeMode(mode) } },
                onSetHighContrast = { enabled -> scope.launch { a11yPrefs.setHighContrast(enabled) } },
                onSetFontStyle = { style -> scope.launch { a11yPrefs.setFontStyle(style) } },
                onSetFontScale = { scale -> scope.launch { a11yPrefs.setFontScale(scale) } },
                onSetHaptics = { enabled -> scope.launch { a11yPrefs.setHapticsEnabled(enabled) } },
                onSetAccentTheme = { theme -> scope.launch { a11yPrefs.setAccentTheme(theme) } },
                onSaveProfileSettings = { nick, grade, goal, pass ->
                    viewModel.updateSettings(nick, grade, goal, pass)
                },
                onRetakeTest = {
                    viewModel.resetDiagnosticForRoute()
                    diagnosticLookup++
                    p1Open = true
                    retakingTest = true
                },
                onRetrySync = { viewModel.retrySync() },
                onHatchMochi = viewModel::hatchCompanionEgg,
                onOpenBackup = { showBackup = true },
                connectedRecommendation = { courseId ->
                    val course = PracticeCourse.entries.firstOrNull { it.id == courseId }
                    if (profile == null || course == null || !profile.testCompleted || profile.userId != currentUserId) null
                    else ConnectedProfileAccess(context, currentUserId, profile.grade).use { access ->
                        access.store.recommendedMethod(access.lease, course)?.key
                    }
                },
                onRecordVerifiedPractice = { course, method, correct, total, attemptId ->
                    viewModel.recordVerifiedPractice(course, method, correct, total, attemptId)
                },
                onSignOut = changeAccount
            )
    }
}

internal fun classicDashboard(sync: SyncState<DashboardData>): DashboardData =
    (sync as? SyncState.Ready)?.data ?: DashboardData()

internal fun shouldShowRegistration(profile: StudentProfile?): Boolean =
    profile?.onboardingCompleted != true

internal enum class ClassicEntry { REGISTRATION, DIAGNOSTIC, HOME }

internal fun StudentProfile?.entryStep(retakingTest: Boolean = false): ClassicEntry = when {
    this?.onboardingCompleted != true -> ClassicEntry.REGISTRATION
    !testCompleted || retakingTest -> ClassicEntry.DIAGNOSTIC
    else -> ClassicEntry.HOME
}

/**
 * Main authenticated 5-tab navigation shell.
 * Keeps [NavHost] and [navController] mounted beneath full-screen overlays (LessonPlayer, Minigame) so opening and closing an overlay never destroys tab selection or saved screen state.
 */
@Composable
internal fun KianiMainShell(
    data: DashboardData,
    pet: VirtualPet?,
    lessonState: LessonSessionUiState,
    minigameState: MinigameUiState,
    accessibility: AccessibilitySettings,
    generatingTopics: Boolean,
    surpriseDismissed: Boolean,
    snackbarHostState: SnackbarHostState,
    onGenerateTopics: (String, () -> Unit) -> Unit,
    onStartLesson: (LearningTopic, Int, EvaluationType) -> Unit,
    onStartMinigame: (LearningTopic) -> Unit,
    onDeleteTopic: (String) -> Unit,
    onDismissEvolution: () -> Unit,
    onPostponeSurprise: () -> Unit,
    onBeginLessonActivities: () -> Unit,
    onRequestLessonHint: () -> Unit,
    onToggleAlternativeExample: () -> Unit,
    onEvaluateOpenAnswer: (String) -> Unit,
    onAdvanceLessonActivity: (Boolean, Double, String?) -> Unit,
    onCloseLesson: () -> Unit,
    onAdvanceMinigameRound: (Boolean) -> Unit,
    onCloseMinigame: () -> Unit,
    onCareForPet: (String, InventoryItem?) -> Unit,
    onBuyShopItem: (ShopItem) -> Unit,
    onEquipItem: (InventoryItem) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    onSetFontStyle: (FontStyleOption) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetAccentTheme: (String) -> Unit,
    onSaveProfileSettings: (String, String, Int, Double) -> Unit,
    onRetakeTest: () -> Unit,
    onSignOut: () -> Unit,
    onRetrySync: () -> Unit = {},
    onOpenMochi3d: (() -> Unit)? = null,
    onHatchMochi: (String) -> Unit = {},
    mochiCareFeedback: MochiCareFeedback? = null,
    onMochiClipComplete: (Long) -> Unit = {},
    onConfigureRegistration: () -> Unit = {},
    basicSyncMessage: String? = null,
    enrollmentGrade: String? = null,
    onOpenBackup: (() -> Unit)? = null,
    connectedRecommendation: (suspend (String) -> String?)? = null,
    onRecordVerifiedPractice: (suspend (PracticeCourse, KaleMethod, Int, Int, String) -> Result<Unit>)? = null
) {
    val profile = data.profile?.takeIf { it.onboardingCompleted }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

    var petReturnRoute by rememberSaveable { mutableStateOf(ROUTE_HOME) }
    fun navigateToTab(route: String) {
        val from = navController.currentDestination?.route ?: ROUTE_HOME
        if (from == route) return
        if (route == ROUTE_PET) petReturnRoute = from
        navController.navigate(route) {
            popUpTo(ROUTE_HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showLessonOverlay = lessonState.loading || lessonState.lesson != null ||
        lessonState.error != null || lessonState.outcome != null
    val showMinigameOverlay = !showLessonOverlay && (minigameState.loading || minigameState.game != null ||
        minigameState.error != null || minigameState.outcome != null)

    Box(modifier = Modifier.fillMaxSize()) {
        // Base layer: Adaptive 5-Tab Shell (stays mounted to preserve tab & screen state across overlays)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route || (currentRoute == ROUTE_PROGRESS && tab.route == ROUTE_PROFILE)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route || (currentRoute == ROUTE_PROGRESS && tab.route == ROUTE_PROFILE)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                        ) {
                            composable(ROUTE_HOME) {
                                if (profile == null) {
                                    BasicClassicPanel("Inicio", basicSyncMessage ?: "Configura tu perfil cuando dispongas de la autorización necesaria.", onConfigureRegistration, onSignOut, onRetrySync, { navigateToTab(ROUTE_LEARN) })
                                } else HomeScreen(
                                    data = data,
                                    generatingTopics = generatingTopics,
                                    surpriseDismissed = surpriseDismissed,
                                    onGenerateTopics = { input ->
                                        onGenerateTopics(input) {
                                            navigateToTab(ROUTE_LEARN)
                                        }
                                    },
                                    onOpenPetWorld = { navigateToTab(ROUTE_PET) },
                                    onOpenProgress = { navigateToTab(ROUTE_PROGRESS) },
                                    onStartLesson = onStartLesson,
                                    onStartMinigame = onStartMinigame,
                                    onDismissEvolution = onDismissEvolution,
                                    onPostponeSurprise = onPostponeSurprise,
                                    onRetrySync = onRetrySync
                                )
                            }

                            composable(ROUTE_LEARN) {
                                if (profile == null) {
                                    com.example.ui.screens.DiagnosticBankLab(onClose = { navigateToTab(ROUTE_HOME) }, profileId = "", persistReading = false, educationGrade = enrollmentGrade)
                                } else LearnScreen(
                                    data = data,
                                    onStartLesson = onStartLesson,
                                    onStartMinigame = onStartMinigame,
                                    onDeleteTopic = onDeleteTopic,
                                    onOpenPetWorld = { navigateToTab(ROUTE_PET) },
                                    onGoHomeToAddTopics = { navigateToTab(ROUTE_HOME) },
                                    connectedRecommendation = connectedRecommendation,
                                    onRecordVerifiedPractice = onRecordVerifiedPractice
                                )
                            }

                            composable(ROUTE_PET) {
                                if (profile == null) {
                                    BasicClassicPanel("Mochi", "El estado de Mochi requiere un perfil autorizado.", onConfigureRegistration, onSignOut)
                                } else if (data.pet == null) {
                                    Column(
                                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text("Mochi todavía no está disponible.")
                                        TextButton(onClick = onRetrySync) { Text("Reintentar sincronización") }
                                    }
                                } else if (!data.pet.hatched) {
                                    ProfileRevealAndHatchScreen(
                                        profile = profile,
                                        hapticsEnabled = accessibility.hapticsEnabled,
                                        profileAlreadyShown = data.hasEducationalProfile,
                                        onHatchComplete = onHatchMochi
                                    )
                                } else {
                                    PetWorldScreen(
                                        data = data,
                                        onCareAction = onCareForPet,
                                        onBuyItem = onBuyShopItem,
                                        onEquipItem = onEquipItem,
                                        onLaunchMinigame = onStartMinigame,
                                        onBack = { navigateToTab(petReturnRoute) },
                                        onOpenMochi3d = onOpenMochi3d,
                                        mochiCareFeedback = mochiCareFeedback,
                                        onMochiClipComplete = onMochiClipComplete
                                    )
                                }
                            }


                            composable(ROUTE_PROGRESS) {
                                if (profile == null) BasicClassicPanel("Progreso", "La sincronización requiere un perfil autorizado.", onConfigureRegistration, onSignOut)
                                else ProgressScreen(data = data)
                            }

                            composable(ROUTE_PROFILE) {
                                if (profile == null) {
                                    BasicClassicPanel("Perfil", basicSyncMessage ?: "Completa tu registro cuando dispongas de autorización.", onConfigureRegistration, onSignOut, onRetrySync)
                                } else ProfileScreen(
                                    data = data,
                                    accessibility = accessibility,
                                    onSetThemeMode = onSetThemeMode,
                                    onSetHighContrast = onSetHighContrast,
                                    onSetFontStyle = onSetFontStyle,
                                    onSetFontScale = onSetFontScale,
                                    onSetHaptics = onSetHaptics,
                                    onSetAccentTheme = onSetAccentTheme,
                                    onSaveProfileSettings = onSaveProfileSettings,
                                    onOpenProgress = { navigateToTab(ROUTE_PROGRESS) },
                                    onOpenBackup = onOpenBackup,
                                    onRetakeTest = onRetakeTest,
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Layer: Full-screen Active Overlays (preserving NavHost state underneath)
        if (profile != null && showLessonOverlay) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                LessonPlayerScreen(
                    state = lessonState,
                    pet = pet,
                    extraHintsAvailable = profile.extraHints,
                    passingGrade = profile.passingGrade,
                    hapticsEnabled = accessibility.hapticsEnabled,
                    onBeginActivities = onBeginLessonActivities,
                    onRequestHint = onRequestLessonHint,
                    onToggleAlternativeExample = onToggleAlternativeExample,
                    onEvaluateOpenAnswer = onEvaluateOpenAnswer,
                    onAdvanceActivity = onAdvanceLessonActivity,
                    onClose = onCloseLesson
                )
            }
        } else if (profile != null && showMinigameOverlay) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                MinigameScreen(
                    state = minigameState,
                    pet = pet,
                    passingGrade = profile.passingGrade,
                    hapticsEnabled = accessibility.hapticsEnabled,
                    onAdvanceRound = onAdvanceMinigameRound,
                    onClose = onCloseMinigame
                )
            }
        }
    }
}

@Composable
private fun BasicClassicPanel(title: String, message: String, onConfigure: () -> Unit, onSignOut: () -> Unit, onRetry: (() -> Unit)? = null, onLearn: (() -> Unit)? = null) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge)
        Text(message)
        if (onLearn != null) Button(onClick = onLearn) { Text("Explorar clases y manga") }
        if (onRetry != null) TextButton(onClick = onRetry) { Text("Reintentar sincronización") }
        Button(onClick = onConfigure, modifier = Modifier.testTag("configure_registration")) { Text("Configurar perfil") }
        TextButton(onClick = onSignOut) { Text("Cambiar cuenta") }
    }
}
