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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.BarChart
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.preferences.AccessibilityPreferences
import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.SessionRecoveryStore
import com.example.data.repository.GeminiAiRepository
import com.example.data.repository.MentiFirestoreRepository
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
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
import com.example.ui.screens.TutorScreen
import com.example.ui.theme.MentiTheme
import com.example.ui.viewmodel.MentiViewModel
import com.example.ui.viewmodel.SyncState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_LEARN = "learn"
private const val ROUTE_TUTOR = "tutor"
private const val ROUTE_PROGRESS = "progress"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_PET = "pet"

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
                        AuthScreen(onAuthSuccess = {})
                    } else {
                        key(user.uid) {
                            AuthenticatedMentiApp(
                                currentUserId = user.uid,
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
                    repository = MentiFirestoreRepository(db),
                    aiRepository = GeminiAiRepository(),
                    currentUserId = currentUserId,
                    sessionRecoveryStore = SessionRecoveryStore(app.applicationContext)
                )
            }
        }
    )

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
    val navController = rememberNavController()
    val shellStateHolder = rememberSaveableStateHolder()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage!!)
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
                        text = sync.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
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

            // 4. Full-screen Active Overlays (Lesson Player, Adaptive Minigame, Pet World)
            if (lessonState.loading || lessonState.lesson != null || lessonState.error != null || lessonState.outcome != null) {
                LessonPlayerScreen(
                    state = lessonState,
                    pet = pet,
                    extraHintsAvailable = profile.extraHints,
                    passingGrade = profile.passingGrade,
                    hapticsEnabled = accessibility.hapticsEnabled,
                    onBeginActivities = { viewModel.beginLessonActivities() },
                    onRequestHint = { viewModel.requestLessonHint() },
                    onToggleAlternativeExample = { viewModel.toggleAlternativeExample() },
                    onEvaluateOpenAnswer = { viewModel.evaluateOpenActivityAnswer(it) },
                    onAdvanceActivity = { right, scoreFrac, weak ->
                        viewModel.advanceLessonActivity(right, scoreFrac, weak)
                    },
                    onClose = { viewModel.clearLessonSession() }
                )
                return
            }

            if (minigameState.loading || minigameState.game != null || minigameState.error != null || minigameState.outcome != null) {
                MinigameScreen(
                    state = minigameState,
                    pet = pet,
                    passingGrade = profile.passingGrade,
                    hapticsEnabled = accessibility.hapticsEnabled,
                    onAdvanceRound = { won -> viewModel.advanceMinigameRound(won) },
                    onClose = { viewModel.clearMinigame() }
                )
                return
            }

            // 5. Main Adaptive 5-Tab Shell (NavigationBar on Compact, NavigationRail on Expanded/Tablets)
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

            fun navigateToTab(route: String) {
                if (navController.currentDestination?.route == route) return
                navController.navigate(route) {
                    popUpTo(ROUTE_HOME) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            shellStateHolder.SaveableStateProvider("main_shell") {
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
                                        petDialogueLoading = petDialogueLoading,
                                        surpriseDismissed = surpriseDismissed,
                                        onGenerateTopics = { input ->
                                            viewModel.generateLearningPathForTopics(input) {
                                                navigateToTab(ROUTE_LEARN)
                                            }
                                        },
                                        onOpenPetWorld = { navigateToTab(ROUTE_PET) },
                                        onRefreshPetDialogue = { viewModel.askPetToTalk("Saludos desde la pantalla de inicio") },
                                        onOpenProgress = { navigateToTab(ROUTE_PROGRESS) },
                                        onStartLesson = { topic, idx, type ->
                                            viewModel.startLessonOrAssessment(topic, idx, type)
                                        },
                                        onStartMinigame = { topic ->
                                            viewModel.startAdaptiveMinigame(topic)
                                        },
                                        onDismissEvolution = { viewModel.dismissEvolutionBanner() },
                                        onPostponeSurprise = { viewModel.postponeSurpriseChallenge() }
                                    )
                                }

                                composable(ROUTE_LEARN) {
                                    LearnScreen(
                                        data = data,
                                        onStartLesson = { topic, idx, type ->
                                            viewModel.startLessonOrAssessment(topic, idx, type)
                                        },
                                        onStartMinigame = { topic ->
                                            viewModel.startAdaptiveMinigame(topic)
                                        },
                                        onDeleteTopic = { id -> viewModel.deleteTopic(id) },
                                        onOpenPetWorld = { navigateToTab(ROUTE_PET) },
                                        onGoHomeToAddTopics = { navigateToTab(ROUTE_HOME) }
                                    )
                                }

                                composable(ROUTE_PET) {
                PetWorldScreen(
                    data = data,
                    petDialogueLoading = petDialogueLoading,
                    onCareAction = { action, item -> viewModel.careForPet(action, item) },
                    onAskPetToTalk = { hint -> viewModel.askPetToTalk(hint) },
                    onBuyItem = { item -> viewModel.buyShopItem(item) },
                    onEquipItem = { item -> viewModel.equipItem(item) },
                    onLaunchMinigame = { topic ->
                        viewModel.startAdaptiveMinigame(topic)
                    },
                    onBack = { navigateToTab(ROUTE_HOME) }
                )
            }

                                composable(ROUTE_TUTOR) {
                                    TutorScreen(
                                        data = data,
                                        tutorState = tutorState,
                                        onSelectTopicContext = { viewModel.setTutorTopicContext(it) },
                                        onSendMessage = { viewModel.sendTutorMessage(it) }
                                    )
                                }

                                composable(ROUTE_PROGRESS) {
                                    ProgressScreen(data = data)
                                }

                                composable(ROUTE_PROFILE) {
                                    ProfileScreen(
                                        data = data,
                                        accessibility = accessibility,
                                        onSetThemeMode = { mode -> scope.launch { a11yPrefs.setThemeMode(mode) } },
                                        onSetHighContrast = { enabled -> scope.launch { a11yPrefs.setHighContrast(enabled) } },
                                        onSetFontStyle = { style -> scope.launch { a11yPrefs.setFontStyle(style) } },
                                        onSetFontScale = { scale -> scope.launch { a11yPrefs.setFontScale(scale) } },
                                        onSetHaptics = { enabled -> scope.launch { a11yPrefs.setHapticsEnabled(enabled) } },
                                        onSetAccentTheme = { theme -> scope.launch { a11yPrefs.setAccentTheme(theme) } },
                                        onSaveProfileSettings = { nick, grade, goal, pass ->
                                            viewModel.updateSettings(nick, grade, goal, pass)
                                        },
                                        onOpenProgress = { navigateToTab(ROUTE_PROGRESS) },
                                        onRetakeTest = {
                                            retakingTest = true
                                            viewModel.startOrResumeDiagnosticTest(forceRestart = true)
                                        },
                                        onSignOut = {
                                            signOutUser(credentialManager, scope)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}
