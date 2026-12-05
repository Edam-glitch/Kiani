package com.example

import android.os.Bundle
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
import com.example.data.model.VirtualPet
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
import com.example.firebase.hasGoogleIdentity
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.integration.Mochi3dConnection
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DiagnosticBankLab
import com.example.data.preferences.LocalEducationStore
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
import com.example.ui.viewmodel.allowsProtectedLearning
import com.example.ui.viewmodel.opensProtectedLearningAutomatically
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import androidx.compose.material3.Button
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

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
            // A CI APK may compile without google-services.json. Never crash or simulate login.
            val firebaseConfigured = remember {
                FirebaseApp.getApps(applicationContext).any { it.name == FirebaseApp.DEFAULT_APP_NAME }
            }
            if (!firebaseConfigured) {
                MentiTheme(accessibility = accessibility) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("Kiani necesita la configuración de Firebase para conectar tu cuenta. Esta versión todavía no permite iniciar sesión.", textAlign = TextAlign.Center)
                        }
                    }
                }
                return@setContent
            }
            val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser
            )

            val accountModels: AccountViewModels = viewModel(factory = viewModelFactory {
                initializer { AccountViewModels() }
            })
            val user = currentUser
            val accountOwner = accountModels.forAccount(user?.uid)
            var verificationAttempt by remember(user?.uid) { mutableStateOf(0) }
            var offlineAccount by rememberSaveable(user?.uid) { mutableStateOf(false) }
            var verified by remember(user?.uid, verificationAttempt) { mutableStateOf(false) }
            var verificationError by remember(user?.uid, verificationAttempt) { mutableStateOf<ProfileSyncFailure?>(null) }
            LaunchedEffect(user?.uid, verificationAttempt) {
                if (user == null) return@LaunchedEffect
                try {
                    val isGoogle = user.hasVerifiedGoogleSession()
                    if (Firebase.auth.currentUser?.uid == user.uid) {
                        if (isGoogle) verified = true else Firebase.auth.signOut()
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    verificationError = ProfileSyncFailure.from(error)
                }
            }

            MentiTheme(accessibility = accessibility) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (user == null) {
                        AuthScreen(onAuthSuccess = {})
                    } else if (!verified) {
                        val scope = rememberCoroutineScope()
                        val context = LocalContext.current
                        val credentials = remember(context) { CredentialManager.create(context) }
                        val localAccess = verificationError == ProfileSyncFailure.NETWORK && user.hasGoogleIdentity() &&
                            remember(context, user.uid) { LocalEducationStore(context.applicationContext, user.uid).exists() }
                        if (localAccess && offlineAccount) {
                            key(user.uid) {
                                DiagnosticBankLab(onClose = { offlineAccount = false }, profileId = user.uid,
                                    personalize = true, onChangeAccount = { signOutUser(credentials, scope) })
                            }
                            return@Surface
                        }
                        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val failure = verificationError
                                Text(failure?.message ?: "Verificando sesión…", textAlign = TextAlign.Center)
                                if (failure != null && failure != ProfileSyncFailure.AUTH) {
                                    TextButton(onClick = { verificationAttempt++ }) { Text("Reintentar") }
                                }
                                if (localAccess) TextButton(onClick = { offlineAccount = true }) { Text("Abrir perfil en este dispositivo") }
                                TextButton(onClick = { signOutUser(credentials, scope) }) { Text("Cambiar cuenta") }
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
    var localLibraryOpen by rememberSaveable { mutableStateOf(false) }
    var protectedEntryDismissed by rememberSaveable { mutableStateOf(false) }
    var syncSetupOpen by rememberSaveable { mutableStateOf(false) }
    var localLevel by rememberSaveable { mutableStateOf<String?>(null) }
    val openSyncSetup = {
        localLevel = LocalEducationStore(context.applicationContext, currentUserId).load().level
        protectedEntryDismissed = true
        localLibraryOpen = false
        syncSetupOpen = true
    }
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
    val autoOpenLibrary = sync.opensProtectedLearningAutomatically() &&
        !protectedEntryDismissed && !syncSetupOpen
    if (sync.allowsProtectedLearning() && (localLibraryOpen || autoOpenLibrary)) {
        DiagnosticBankLab(
            onClose = {
                protectedEntryDismissed = true
                localLibraryOpen = false
            },
            profileId = currentUserId,
            personalize = true,
            onSyncProfile = if (sync is SyncState.Ready && sync.data.profile?.onboardingCompleted != true) openSyncSetup else null,
            onChangeAccount = changeAccount
        )
        return
    }

    when (sync) {
        is SyncState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Cargando tu espacio Kiani...", style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { localLibraryOpen = true }) { Text("Aprender sin conexión") }
                    TextButton(onClick = changeAccount) { Text("Cambiar cuenta") }
                }
            }
        }

        is SyncState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "No pudimos sincronizar tus datos",
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = sync.failure.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (sync.failure == ProfileSyncFailure.AUTH) {
                        Button(onClick = changeAccount) { Text("Volver a iniciar sesión") }
                    } else {
                        Button(onClick = { viewModel.retrySync() }) { Text("Reintentar sincronización") }
                        TextButton(onClick = { localLibraryOpen = true }) { Text("Aprender sin conexión") }
                        TextButton(onClick = changeAccount) { Text("Cambiar cuenta") }
                    }
                }
            }
        }

        is SyncState.Ready -> {
            val data = sync.data
            val profile = data.profile
            val pet = data.pet

            // 1. Onboarding Gate
            if (profile == null || !profile.onboardingCompleted) {
                if (!syncSetupOpen) {
                    ProtectedLearningEntry(
                        onOpenLibrary = { localLibraryOpen = true },
                        onConfigureProfile = openSyncSetup,
                        onChangeAccount = changeAccount
                    )
                    return
                }
                OnboardingScreen(
                    hapticsEnabled = accessibility.hapticsEnabled,
                    submitting = onboardingSaving,
                    saveError = registrationNotice,
                    onChangeAccount = changeAccount,
                    draft = profile,
                    localLevel = localLevel,
                    onOpenLibrary = { localLibraryOpen = true },
                    onComplete = { nick, age, gender, grade ->
                        viewModel.completeOnboarding(nick, age, gender, grade)
                    }
                )
                return
            }

            // 2. Viral Adaptive Learning Test Gate (initial or retake)
            if (!profile.testCompleted || retakingTest) {
                if (retakingTest && diagnosticState.completedAnalysis != null) {
                    retakingTest = false
                } else {
                    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            TextButton(onClick = { localLibraryOpen = true }) { Text("Biblioteca sin conexión") }
                            TextButton(onClick = changeAccount) { Text("Cambiar cuenta") }
                        }
                        Box(Modifier.weight(1f)) {
                            LearningTestScreen(
                                state = diagnosticState,
                                hapticsEnabled = accessibility.hapticsEnabled,
                                onStart = { viewModel.startOrResumeDiagnosticTest(forceRestart = retakingTest) },
                                onSelectOption = { viewModel.submitDiagnosticAnswer(it) },
                                onRetry = { viewModel.retryDiagnosticStep() }
                            )
                        }
                    }
                    return
                }
            }

            // 3. Profile Reveal + Mysterious Egg Hatching Ceremony Gate
            if (pet == null || !pet.hatched) {
                ProfileRevealAndHatchScreen(
                    profile = profile,
                    hapticsEnabled = accessibility.hapticsEnabled,
                    onHatchComplete = { chosenPetName ->
                        viewModel.hatchCompanionEgg(chosenPetName)
                    }
                )
                return
            }

            // 4 & 5. Persistent 5-Tab Main Shell with Non-Destructive Full-Screen Overlays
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
                    retakingTest = true
                    viewModel.startOrResumeDiagnosticTest(forceRestart = true)
                },
                onRetrySync = { viewModel.retrySync() },
                onSignOut = changeAccount
            )
        }
    }
}

@Composable
internal fun ProtectedLearningEntry(
    onOpenLibrary: () -> Unit,
    onConfigureProfile: () -> Unit,
    onChangeAccount: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Aprende con Kiani", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(
                "Tus clases y su progreso están disponibles en este dispositivo. Para sincronizar tu perfil, verifica tu edad y el consentimiento cuando corresponda.",
                textAlign = TextAlign.Center
            )
            Button(onClick = onOpenLibrary) { Text("Abrir biblioteca") }
            TextButton(onClick = onConfigureProfile) { Text("Configurar perfil sincronizado") }
            TextButton(onClick = onChangeAccount) { Text("Cambiar cuenta") }
        }
    }
}

/**
 * Main authenticated 5-tab navigation shell.
 * Keeps [NavHost] and [navController] mounted beneath full-screen overlays (LessonPlayer, Minigame) so opening and closing an overlay never destroys tab selection or saved screen state.
 */
@Composable
internal fun KianiMainShell(
    data: DashboardData,
    pet: VirtualPet,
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
    mochiCareFeedback: MochiCareFeedback? = null,
    onMochiClipComplete: (Long) -> Unit = {}
) {
    val profile = data.profile ?: return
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
                                HomeScreen(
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
                                LearnScreen(
                                    data = data,
                                    onStartLesson = onStartLesson,
                                    onStartMinigame = onStartMinigame,
                                    onDeleteTopic = onDeleteTopic,
                                    onOpenPetWorld = { navigateToTab(ROUTE_PET) },
                                    onGoHomeToAddTopics = { navigateToTab(ROUTE_HOME) }
                                )
                            }

                            composable(ROUTE_PET) {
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


                            composable(ROUTE_PROGRESS) {
                                ProgressScreen(data = data)
                            }

                            composable(ROUTE_PROFILE) {
                                ProfileScreen(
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
        if (showLessonOverlay) {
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
        } else if (showMinigameOverlay) {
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
