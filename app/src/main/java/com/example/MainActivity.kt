package com.example

import android.os.Bundle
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.components.LocalKianiMotionVisible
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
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
import com.example.data.preferences.GuestProgress
import com.example.data.preferences.LocalMochiActions
import com.example.data.preferences.GuestCosmetics
import com.example.data.preferences.GuestProgressStore
import com.example.data.preferences.GuestGameStorage
import com.example.data.preferences.KnowledgeProgressStore
import com.example.ui.screens.GuestHomeScreen
import com.example.ui.screens.LocalEntryPhase
import com.example.ui.screens.localEntryPhase
import com.example.ui.screens.LocalEntrySetupScreen
import com.example.ui.screens.LocalAccountPilot
import com.example.ui.screens.ProfileAccessibilityCard
import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.FontStyleOption
import com.example.data.preferences.SessionRecoveryStore
import com.example.data.preferences.ThemeMode
import com.example.data.repository.GeminiAiRepository
import com.example.data.ai.selectLearningGateway
import com.example.data.ai.HybridLearningGateway
import com.example.data.ai.createExperimentalLocalTutor
import com.example.data.repository.MentiFirestoreRepository
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.googleWebClientId
import com.example.firebase.signOutUser
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.components.manga.MangaStudioShelf
import com.example.ui.components.manga.StudioLearningContext
import com.example.ui.screens.LearningTestScreen
import com.example.ui.screens.LessonPlayerScreen
import com.example.ui.screens.MinigameScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PetWorldScreen
import com.example.ui.screens.ProfileRevealAndHatchScreen
import com.example.ui.screens.EggHatchingContent
import com.example.data.preferences.LocalMochiState
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.TutorScreen
import com.example.ui.theme.MentiTheme
import com.example.ui.viewmodel.DashboardData
import com.example.ui.viewmodel.LessonSessionUiState
import com.example.ui.viewmodel.MentiViewModel
import com.example.ui.viewmodel.MinigameUiState
import com.example.ui.viewmodel.SyncState
import com.example.ui.viewmodel.TutorUiState
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import androidx.compose.material3.Button
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

internal const val ROUTE_HOME = "home"
internal const val ROUTE_LEARN = "learn"
internal const val ROUTE_TUTOR = "tutor"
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
    TUTOR(ROUTE_TUTOR, R.string.nav_tutor, Icons.Rounded.Psychology, Icons.Outlined.Psychology),
    PROFILE(ROUTE_PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person)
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
            val settingsScope = rememberCoroutineScope()
            var settingsError by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(a11yPrefs) { a11yPrefs.errors.collect { settingsError = it } }
            if (settingsError != null) MentiTheme(accessibility = accessibility) {
                androidx.compose.material3.AlertDialog(onDismissRequest = { settingsError = null },
                    title = { Text("Ajustes del dispositivo") }, text = { Text(settingsError.orEmpty()) },
                    confirmButton = { androidx.compose.material3.TextButton(onClick = { settingsError = null }) { Text("Aceptar") } })
            }
            val guestStore = remember { GuestProgressStore(applicationContext) }
            val guestKnowledgeStore = remember { KnowledgeProgressStore(applicationContext, null) }
            val initialGuest = remember { guestStore.load() }
            var guest by remember { mutableStateOf(initialGuest.getOrElse { GuestProgress() }) }
            var guestError by remember { mutableStateOf(if (initialGuest.isFailure) "No se pudo leer el progreso local." else null) }
            var guestReadFailed by remember { mutableStateOf(initialGuest.isFailure) }
            var confirmGuestRecovery by remember { mutableStateOf(false) }
            fun saveGuest(next: GuestProgress): Boolean {
                if (next == guest && !guestReadFailed) return true
                if (guestStore.save(next).isSuccess) {
                    guest = next
                    guestError = null
                    return true
                }
                guestError = "No se pudo guardar el progreso local. Intenta de nuevo."
                return false
            }
            fun updateGuest(change: (GuestProgress) -> GuestProgress): Boolean {
                if (guestReadFailed) return false
                val result = guestStore.update(change)
                val next = result.getOrNull()
                if (next == null) {
                    guestError = "No se pudo actualizar el progreso local. Conservamos tus datos."
                    return false
                }
                guest = next
                guestError = null
                return true
            }
            fun enterGuest() {
                if (guestReadFailed) {
                    val recovered = guestStore.load().getOrNull()
                    if (recovered == null) confirmGuestRecovery = true
                    else {
                        guest = recovered
                        guestReadFailed = false
                        updateGuest { it.copy(active = true) }
                    }
                } else updateGuest { it.copy(active = true) }
            }
            if (confirmGuestRecovery) {
                MentiTheme(accessibility = accessibility) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { confirmGuestRecovery = false },
                        title = { Text("No pudimos leer tu progreso") },
                        text = { Text("Puedes conservar los datos actuales y volver a intentar más tarde, o iniciar de nuevo. Iniciar de nuevo eliminará el avance local anterior.\n" + guestError.orEmpty()) },
                        confirmButton = {
                            androidx.compose.material3.TextButton(onClick = {
                                val fresh = GuestProgress(active = true, mochi = LocalMochiState(hatched = false))
                                if (GuestGameStorage.reset(applicationContext).isSuccess && guestKnowledgeStore.reset().isSuccess && guestStore.save(fresh).isSuccess) {
                                    guestReadFailed = false
                                    guest = fresh
                                    guestError = null
                                    confirmGuestRecovery = false
                                } else guestError = "No se pudo restablecer el progreso."
                            }) { Text("Iniciar de nuevo") }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = { confirmGuestRecovery = false }) { Text("Cancelar") }
                        }
                    )
                }
            }
            if (guest.active && localEntryPhase(guest) in setOf(LocalEntryPhase.PROFILE, LocalEntryPhase.DIAGNOSTIC)) {
                MentiTheme(accessibility = accessibility) {
                    Surface(Modifier.fillMaxSize()) {
                        LocalEntrySetupScreen(guest, accessibility.hapticsEnabled, guestError,
                            onChange = { change -> updateGuest(change) },
                            onExit = { updateGuest { it.copy(active = false) } })
                    }
                }
                return@setContent
            }
            if (guest.active && !guest.mochi.hatched) {
                MentiTheme(accessibility = accessibility) {
                    Surface(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                            guestError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            androidx.compose.material3.TextButton(onClick = { updateGuest { it.copy(active = false) } }) { Text("Volver al inicio") }
                            EggHatchingContent(studentNickname = guest.student.nickname.ifBlank { "estudiante" },
                                hapticsEnabled = accessibility.hapticsEnabled,
                                onFinishHatch = { name -> updateGuest { LocalMochiActions.hatch(it, name, System.currentTimeMillis()) } })
                        }
                    }
                }
                return@setContent
            }
            if (guest.active) {
                LaunchedEffect(Unit) { updateGuest { LocalMochiActions.welcome(it, System.currentTimeMillis()) } }
                MentiTheme(accessibility = accessibility) {
                    Surface(Modifier.fillMaxSize()) {
                        GuestHomeScreen(progress = guest, onChange = { change -> updateGuest(change) },
                            onExit = { updateGuest { it.copy(active = false) } },
                            onReset = {
                                if (GuestGameStorage.reset(applicationContext).isSuccess && guestKnowledgeStore.reset().isSuccess) saveGuest(GuestProgress(active = true, mochi = LocalMochiState(hatched = false)))
                                else guestError = "No se pudo borrar todo el progreso local. Intenta de nuevo."
                            },
                            error = guestError,
                            onGuestEvidence = { evidence -> updateGuest { it.reconcileAcademicRewards(evidence) } },
                            onTutorResult = { question,answer -> updateGuest { it.recordTutor(question,answer) } },
                            onPracticeResult = { id,correct,total,assisted,reviewing ->
                                updateGuest { it.finishPractice(id,correct,total,assisted,reviewing) }
                            },
                            onPurchase = { item ->
                                var rejection: String? = null
                                val saved = updateGuest { state ->
                                    rejection = LocalMochiActions.purchaseFailure(state,item.catalogId)
                                    if (rejection != null) state else LocalMochiActions.buy(state,item.catalogId)
                                }
                                if (!saved) "No se pudo guardar la compra. Intenta de nuevo." else rejection ?: "Compraste ${item.name} por ${item.price} Koins."
                            },
                            onUseHint = {
                                var consumed = false
                                val saved = updateGuest { state -> state.useHint().also { consumed = it != state } }
                                saved && consumed
                            },
                            profileSettings = {
                                ProfileAccessibilityCard(accessibility, unlockedCustomThemes = GuestCosmetics.owns(guest, GuestCosmetics.PALETTE_ID),
                                    onSetThemeMode = { mode -> settingsScope.launch { a11yPrefs.setThemeMode(mode) } },
                                    onSetHighContrast = { enabled -> settingsScope.launch { a11yPrefs.setHighContrast(enabled) } },
                                    onSetFontStyle = { style -> settingsScope.launch { a11yPrefs.setFontStyle(style) } },
                                    onSetFontScale = { scale -> settingsScope.launch { a11yPrefs.setFontScale(scale) } },
                                    onSetHaptics = { enabled -> settingsScope.launch { a11yPrefs.setHapticsEnabled(enabled) } },
                                    onSetAccentTheme = { theme -> settingsScope.launch { a11yPrefs.setAccentTheme(theme) } },
                                    onReset = { settingsScope.launch { a11yPrefs.reset() } })
                            })
                    }
                }
                return@setContent
            }
            // A CI APK may compile without google-services.json. Never crash or simulate login.
            val firebaseConfigured = remember {
                FirebaseApp.getApps(applicationContext).any { it.name == FirebaseApp.DEFAULT_APP_NAME }
            }
            if (!firebaseConfigured) {
                MentiTheme(accessibility = accessibility) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Column(Modifier.fillMaxSize()) {
                            guestError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            AuthScreen(onAuthSuccess = {}, onGuest = ::enterGuest, googleAvailable = false)
                        }
                    }
                }
                return@setContent
            }
            val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser
            )

            MentiTheme(accessibility = accessibility) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val user = currentUser
                    if (user == null) {
                        Column(Modifier.fillMaxSize()) {
                            guestError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            AuthScreen(onAuthSuccess = {}, onGuest = ::enterGuest,
                                googleAvailable = remember { applicationContext.googleWebClientId() != null })
                        }
                    } else {
                        key(user.uid) {
                            if (BuildConfig.DEBUG && BuildConfig.KIANI_LOCAL_ACCOUNT_PILOT) {
                                val credentialManager = remember { CredentialManager.create(this@MainActivity) }
                                val db = remember { FirebaseFirestore.getInstance(getString(R.string.firestore_database_id)) }
                                LocalAccountPilot(user.uid,Firebase.auth,db,accessibility,a11yPrefs,
                                    onExit = { signOutUser(credentialManager,settingsScope) }) {
                                    AuthenticatedMentiApp(user.uid,accessibility,a11yPrefs)
                                }
                            } else AuthenticatedMentiApp(user.uid,accessibility,a11yPrefs)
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
    accessibility: AccessibilitySettings,
    a11yPrefs: AccessibilityPreferences
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MentiViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MentiViewModel(
                    repository = MentiFirestoreRepository(db, expectedUserId = currentUserId),
                    aiRepository = GeminiAiRepository(
                        gateway = selectLearningGateway(
                            endpoint = BuildConfig.KIANI_AI_GATEWAY_URL,
                            allowPrivateLegacy = BuildConfig.DEBUG && BuildConfig.KIANI_PRIVATE_LEGACY_AI
                         )?.let { gateway ->
                            HybridLearningGateway(gateway, experimentalTutor = createExperimentalLocalTutor(
                                app, BuildConfig.KIANI_AI_GATEWAY_URL.isNotBlank()
                            ))
                        }
                    ),
                    currentUserId = currentUserId,
                    sessionRecoveryStore = SessionRecoveryStore(app.applicationContext)
                )
            }
        }
    )

    val onboardingSaving by viewModel.onboardingSaving.collectAsStateWithLifecycle()
    val onboardingError by viewModel.onboardingError.collectAsStateWithLifecycle()
    val dashboardSync by viewModel.dashboardState.collectAsStateWithLifecycle()
    val diagnosticState by viewModel.diagnosticState.collectAsStateWithLifecycle()
    val lessonState by viewModel.lessonState.collectAsStateWithLifecycle()
    val minigameState by viewModel.minigameState.collectAsStateWithLifecycle()
    val tutorState by viewModel.tutorState.collectAsStateWithLifecycle()
    val generatingTopics by viewModel.generatingTopics.collectAsStateWithLifecycle()
    val petDialogueLoading by viewModel.petDialogueLoading.collectAsStateWithLifecycle()
    val surpriseDismissed by viewModel.surpriseDismissed.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var retakingTest by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val message = snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeSnackbar()
        }
    }

    when (val sync = dashboardSync) {
        is SyncState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Cargando tu espacio Kiani...", style = MaterialTheme.typography.bodyLarge)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Si no tienes una copia local, necesitas conexión para recuperar tu perfil.", textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
                    Button(onClick = { viewModel.retrySync() }) { Text("Reintentar conexión") }
                    Button(onClick = { signOutUser(credentialManager, scope) }) { Text("Cerrar sesión") }
                }
            }
        }

        is SyncState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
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
                        text = "Comprueba tu conexión e intenta sincronizar de nuevo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(onClick = { viewModel.retrySync() }) { Text("Reintentar conexión") }
                    Button(onClick = { signOutUser(credentialManager, scope) }) { Text("Cerrar sesión") }
                }
            }
        }

        is SyncState.Ready -> {
            val data = sync.data
            val profile = data.profile
            val pet = data.pet

            // 1. Onboarding Gate
            if (profile == null || !profile.onboardingCompleted) {
                OnboardingScreen(
                    hapticsEnabled = accessibility.hapticsEnabled,
                    submitting = onboardingSaving,
                    saveError = onboardingError,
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
                    LearningTestScreen(
                        state = diagnosticState,
                        hapticsEnabled = accessibility.hapticsEnabled,
                        onStart = { viewModel.startOrResumeDiagnosticTest(forceRestart = retakingTest) },
                        onSelectOption = { viewModel.submitDiagnosticAnswer(it) },
                        onRetry = { viewModel.retryDiagnosticStep() }
                    )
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
            KianiMainShell(
                data = data,
                pet = pet,
                lessonState = lessonState,
                minigameState = minigameState,
                tutorState = tutorState,
                accessibility = accessibility,
                generatingTopics = generatingTopics,
                petDialogueLoading = petDialogueLoading,
                surpriseDismissed = surpriseDismissed,
                snackbarHostState = snackbarHostState,
                onGenerateTopics = { input, onDone ->
                    viewModel.generateLearningPathForTopics(input, onDone)
                },
                onRefreshPetDialogue = { hint -> viewModel.askPetToTalk(hint) },
                onStartLesson = { topic, idx, type ->
                    viewModel.startLessonOrAssessment(topic, idx, type)
                },
                onStartMinigame = { topic -> viewModel.startAdaptiveMinigame(topic) },
                onDeleteTopic = { id -> viewModel.deleteTopic(id) },
                onDismissEvolution = { viewModel.dismissEvolutionBanner() },
                onPostponeSurprise = { viewModel.postponeSurpriseChallenge() },
                onSelectTutorTopicContext = { viewModel.setTutorTopicContext(it) },
                onSendTutorMessage = { viewModel.sendTutorMessage(it) },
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
                onRenamePet = { name -> viewModel.renamePet(name) },
                onBuyShopItem = { item -> viewModel.buyShopItem(item) },
                onEquipItem = { item -> viewModel.equipItem(item) },
                onSetThemeMode = { mode -> scope.launch { a11yPrefs.setThemeMode(mode) } },
                onSetHighContrast = { enabled -> scope.launch { a11yPrefs.setHighContrast(enabled) } },
                onSetFontStyle = { style -> scope.launch { a11yPrefs.setFontStyle(style) } },
                onSetFontScale = { scale -> scope.launch { a11yPrefs.setFontScale(scale) } },
                onSetHaptics = { enabled -> scope.launch { a11yPrefs.setHapticsEnabled(enabled) } },
                onSetAccentTheme = { theme -> scope.launch { a11yPrefs.setAccentTheme(theme) } },
                onResetAccessibility = { scope.launch { a11yPrefs.reset() } },
                onSaveProfileSettings = { nick, grade, goal, pass ->
                    viewModel.updateSettings(nick, grade, goal, pass)
                },
                onRetakeTest = {
                    retakingTest = true
                    viewModel.startOrResumeDiagnosticTest(forceRestart = true)
                },
                onRetrySync = { viewModel.retrySync() },
                onSignOut = {
                    signOutUser(credentialManager, scope)
                }
            )
        }
    }
}

/** Identical top-level tab behavior for both session types. */
internal fun NavHostController.navigateKianiTab(route: String) {
    if (currentDestination?.route == route) return
    navigate(route) {
        popUpTo(ROUTE_HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Shared five-tab adaptive navigation chrome for every local or authenticated profile. */
@Composable
internal fun KianiNavigationFrame(
    currentRoute: String,
    navigateToTab: (String) -> Unit,
    snackbarHostState: SnackbarHostState,
    overlayVisible: Boolean = false,
    content: @Composable () -> Unit
) {
    val audioContext = LocalContext.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize().then(if (overlayVisible) Modifier.clearAndSetSemantics {} else Modifier)) {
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
                                onClick = { if (!overlayVisible) {
                                    if (!selected) com.example.ui.components.KianiUiAudio.play(audioContext, "select")
                                    navigateToTab(tab.route)
                                } },
                                enabled = !overlayVisible,
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) },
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
                                onClick = { if (!overlayVisible) {
                                    if (!selected) com.example.ui.components.KianiUiAudio.play(audioContext, "select")
                                    navigateToTab(tab.route)
                                } },
                                enabled = !overlayVisible,
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) },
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
                    content()
                }
            }
        }
    }
}

/** One route graph for both session adapters. Route state survives adaptive layout changes. */
@Composable
internal fun KianiRouteHost(
    navController: NavHostController,
    destination: @Composable (String) -> Unit
) {
    val currentDestination by androidx.compose.runtime.rememberUpdatedState(destination)
    NavHost(navController = navController, startDestination = ROUTE_HOME,
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)) {
        (MainTab.entries.map { it.route } + ROUTE_PROGRESS).forEach { route ->
            composable(route) { currentDestination(route) }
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
    tutorState: TutorUiState,
    accessibility: AccessibilitySettings,
    generatingTopics: Boolean,
    petDialogueLoading: Boolean,
    surpriseDismissed: Boolean,
    snackbarHostState: SnackbarHostState,
    onGenerateTopics: (String, () -> Unit) -> Unit,
    onRefreshPetDialogue: (String) -> Unit,
    onStartLesson: (LearningTopic, Int, EvaluationType) -> Unit,
    onStartMinigame: (LearningTopic) -> Unit,
    onDeleteTopic: (String) -> Unit,
    onDismissEvolution: () -> Unit,
    onPostponeSurprise: () -> Unit,
    onSelectTutorTopicContext: (String) -> Unit,
    onSendTutorMessage: (String) -> Unit,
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
    onResetAccessibility: (() -> Unit)? = null,
    onRenamePet: ((String) -> Unit)? = null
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
        navController.navigateKianiTab(route)
    }

    var showMangaStudio by rememberSaveable(pet.userId) { mutableStateOf(false) }
    val showLessonOverlay = lessonState.loading || lessonState.lesson != null ||
        lessonState.error != null || lessonState.outcome != null
    val showMinigameOverlay = !showLessonOverlay && (minigameState.loading || minigameState.game != null ||
        minigameState.error != null || minigameState.outcome != null)

    Box(modifier = Modifier.fillMaxSize()) {
        // Base layer: Adaptive 5-Tab Shell (stays mounted to preserve tab & screen state across overlays)
        CompositionLocalProvider(LocalKianiMotionVisible provides !(showLessonOverlay || showMinigameOverlay || showMangaStudio)) {
        KianiNavigationFrame(currentRoute, ::navigateToTab, snackbarHostState, overlayVisible = showLessonOverlay || showMinigameOverlay || showMangaStudio) {
            KianiRouteHost(navController) { route ->
                when (route) {
                ROUTE_HOME -> {
                    HomeScreen(
                        data = data,
                        generatingTopics = generatingTopics,
                        petDialogueLoading = petDialogueLoading,
                        surpriseDismissed = surpriseDismissed,
                        onGenerateTopics = { input ->
                            onGenerateTopics(input) {
                                navigateToTab(ROUTE_LEARN)
                            }
                        },
                        onOpenPetWorld = { navigateToTab(ROUTE_PET) },
                        onRefreshPetDialogue = { onRefreshPetDialogue("Saludos desde la pantalla de inicio") },
                        onOpenProgress = { navigateToTab(ROUTE_PROGRESS) },
                        onStartLesson = onStartLesson,
                        onStartMinigame = onStartMinigame,
                        onDismissEvolution = onDismissEvolution,
                        onPostponeSurprise = onPostponeSurprise,
                        onRetrySync = onRetrySync
                    )
                }

                ROUTE_LEARN -> {
                    LearnScreen(
                        data = data,
                        onStartLesson = onStartLesson,
                        onStartMinigame = onStartMinigame,
                        onDeleteTopic = onDeleteTopic,
                        onOpenPetWorld = { navigateToTab(ROUTE_PET) },
                        onGoHomeToAddTopics = { navigateToTab(ROUTE_HOME) },
                        onOpenMangaStudio = { showMangaStudio = true }
                    )
                }

                ROUTE_PET -> {
                    PetWorldScreen(
                        data = data,
                        petDialogueLoading = petDialogueLoading,
                        onCareAction = onCareForPet,
                        onAskPetToTalk = onRefreshPetDialogue,
                        onBuyItem = onBuyShopItem,
                        onEquipItem = onEquipItem,
                        onLaunchMinigame = onStartMinigame,
                        onBack = { navigateToTab(petReturnRoute) },
                        onRename = onRenamePet
                    )
                }

                ROUTE_TUTOR -> {
                    TutorScreen(
                        data = data,
                        tutorState = tutorState,
                        onSelectTopicContext = onSelectTutorTopicContext,
                        onSendMessage = onSendTutorMessage
                    )
                }

                ROUTE_PROGRESS -> {
                    ProgressScreen(data = data)
                }

                ROUTE_PROFILE -> {
                    ProfileScreen(
                        data = data,
                        accessibility = accessibility,
                        onSetThemeMode = onSetThemeMode,
                        onSetHighContrast = onSetHighContrast,
                        onSetFontStyle = onSetFontStyle,
                        onSetFontScale = onSetFontScale,
                        onSetHaptics = onSetHaptics,
                        onSetAccentTheme = onSetAccentTheme,
                        onResetAccessibility = onResetAccessibility,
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

        // Top Layer: Full-screen Active Overlays (preserving NavHost state underneath)
        if (showMangaStudio) {
            MangaStudioShelf(pet.userId, { showMangaStudio = false }, Modifier.safeDrawingPadding()) { chapter ->
                StudioLearningContext(primary = profile.primaryApproach)
            }
        } else if (showLessonOverlay) {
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
