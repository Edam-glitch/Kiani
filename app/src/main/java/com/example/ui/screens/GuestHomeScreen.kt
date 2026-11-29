package com.example.ui.screens

import androidx.activity.compose.BackHandler
import com.example.KianiRouteHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.KianiNavigationFrame
import com.example.ui.components.LocalKianiMotionVisible
import com.example.ui.components.LocalEquippedMochiHair
import com.example.navigateKianiTab
import com.example.ROUTE_HOME
import com.example.ROUTE_LEARN
import com.example.ROUTE_PET
import com.example.ROUTE_TUTOR
import com.example.ROUTE_PROFILE
import com.example.ROUTE_PROGRESS
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.AnimatedKoinsCoin
import com.example.ui.components.KianiUiAudio
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import kotlinx.coroutines.launch
import com.example.data.preferences.LocalMochiActions
import com.example.data.preferences.LocalDailyKoins
import com.example.data.preferences.LocalStudyPlan
import com.example.domain.pet.MochiLocalDialogue
import com.example.data.preferences.GuestProgress
import com.example.data.ai.KnowledgeProgress
import com.example.data.preferences.GuestAcademicRewards
import com.example.data.preferences.GuestCosmetics
import com.example.domain.pedagogy.GuestDiagnostic
import com.example.ui.components.GuestFarmSection
import com.example.data.preferences.LocalProfileScope
import com.example.ui.components.OfflineLearningLibrary
import com.example.ui.components.KnowledgeLibraryPanel
import com.example.ui.components.OfflineLessonReader
import com.example.ui.components.PetAvatarView
import com.example.ui.components.manga.MangaStudioShelf
import com.example.ui.components.manga.StudioLearningContext
import com.example.ui.components.manga.StudioLibrary

/** Local learning shell. Identity selects a private storage namespace, not a different UI. */
@Composable
internal fun GuestHomeScreen(
    progress: GuestProgress,
    onChange: ((GuestProgress) -> GuestProgress) -> Unit,
    onExit: () -> Unit,
    onReset: () -> Unit,
    error: String?,
    onGuestEvidence: (KnowledgeProgress) -> Boolean = { false },
    onUseHint: (() -> Boolean)? = null,
    onPracticeResult: ((String,Int,Int,Boolean,Boolean) -> Boolean)? = null,
    onTutorResult: ((String,String) -> Boolean)? = null,
    onPurchase: ((ShopItem) -> String)? = null,
    profileScope: LocalProfileScope = LocalProfileScope.Guest,
    allowReset: Boolean = true,
    profileSettings: @Composable () -> Unit = {}
) {
    key(profileScope) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: ROUTE_HOME
    val snackbar = remember { SnackbarHostState() }
    val purchaseScope = rememberCoroutineScope()
    val currentPurchase by rememberUpdatedState(onPurchase)
    var lesson by rememberSaveable { mutableStateOf<String?>(null) }
    var studioOpen by rememberSaveable { mutableStateOf(false) }
    val currentProgress by rememberUpdatedState(progress)
    val currentChange by rememberUpdatedState(onChange)
    val currentExit by rememberUpdatedState(onExit)
    val currentReset by rememberUpdatedState(onReset)
    val currentError by rememberUpdatedState(error)
    val currentEvidence by rememberUpdatedState(onGuestEvidence)
    val currentTutorResult by rememberUpdatedState(onTutorResult)
    val currentSettings by rememberUpdatedState(profileSettings)
    var petReturnRoute by rememberSaveable { mutableStateOf(ROUTE_HOME) }
    fun navigate(destination: String) {
        val from = nav.currentDestination?.route ?: ROUTE_HOME
        if (from == destination || lesson != null || studioOpen) return
        if (destination == ROUTE_PET) petReturnRoute = from
        nav.navigateKianiTab(destination)
    }
    Box(Modifier.fillMaxSize()) {
    CompositionLocalProvider(LocalKianiMotionVisible provides (lesson == null && !studioOpen), LocalEquippedMochiHair provides (profileScope.profileId to currentProgress.equippedHair)) {
    KianiNavigationFrame(route, ::navigate, snackbar, overlayVisible = lesson != null || studioOpen) {
        KianiRouteHost(nav) { destination ->
            GuestDestination(destination, currentProgress, currentChange, currentExit, currentReset, currentError, currentEvidence, ::navigate, currentSettings, profileScope = profileScope, allowReset = allowReset,
                onOpenLesson = { lesson = it }, onOpenStudio = { studioOpen = true }, onPetBack = { navigate(petReturnRoute) }, onTutorResult = currentTutorResult,
                onBuy = { item ->
                    val handler = currentPurchase
                    if (handler == null) currentChange { LocalMochiActions.buy(it,item.catalogId) }
                    else {
                        val result = handler(item)
                        purchaseScope.launch { snackbar.showSnackbar(result) }
                    }
                })
        }
    }
    }
    if (studioOpen) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            MangaStudioShelf(profileScope.profileId, { studioOpen = false }, Modifier.safeDrawingPadding()) { chapter ->
                val id = OfflineLearningLibrary.cards.firstOrNull { StudioLibrary.forLesson(it.id) == chapter }?.id
                val recommendation = GuestDiagnostic.recommendation(currentProgress.diagnosticAnswers)
                StudioLearningContext(id, recommendation?.primaryApproach, recommendation?.secondaryApproaches?.firstOrNull(),
                    id?.let { LocalStudyPlan.suggestedFormat(currentProgress, it, LocalDailyKoins.today()) },
                    id?.let { currentProgress.lessonEvidence[it] }, currentProgress.student.age)
            }
        }
    }
    lesson?.let { activeLesson ->
        BackHandler { lesson = null }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
                TextButton(onClick = { lesson = null }) { Text("Volver a clases") }
                OfflineLessonReader(id = activeLesson, onExit = { lesson = null },
                    modifier = Modifier.weight(1f), hintsRemaining = currentProgress.hintsRemaining, onUseHint = onUseHint,
                    onPracticeResult = onPracticeResult, preferredApproach = GuestDiagnostic.recommendation(currentProgress.diagnosticAnswers)?.primaryApproach,
                    suggestedFormat = LocalStudyPlan.suggestedFormat(currentProgress, activeLesson, LocalDailyKoins.today()),
                    secondaryApproach = GuestDiagnostic.recommendation(currentProgress.diagnosticAnswers)?.secondaryApproaches?.firstOrNull(),
                    experimentalAge = currentProgress.student.age,
                    studioProfile = profileScope.profileId, studioEvidence = currentProgress.lessonEvidence[activeLesson],
                    onCompleted = { id -> currentChange { it.complete(id) } },
                    onIndependentSuccess = { id, reviewing -> currentChange { state ->
                        val rewarded = state.earnDaily(if (reviewing || id in state.completed) LocalDailyKoins.REVIEW else LocalDailyKoins.LESSON)
                        if (reviewing) rewarded else rewarded.complete(id)
                    } })
            }
        }
    }
    }
    }
}

@Composable
private fun GuestDestination(
    route: String,
    progress: GuestProgress,
    onChange: ((GuestProgress) -> GuestProgress) -> Unit,
    onExit: () -> Unit,
    onReset: () -> Unit,
    error: String?,
    onGuestEvidence: (KnowledgeProgress) -> Boolean,
    navigate: (String) -> Unit,
    profileSettings: @Composable () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenStudio: () -> Unit,
    onPetBack: () -> Unit,
    onBuy: (ShopItem) -> Unit,
    onTutorResult: ((String,String) -> Boolean)?,
    profileScope: LocalProfileScope,
    allowReset: Boolean
) {
    if (route == ROUTE_PET) {
        SharedMochiWorld(
            pet = progress.mochi.toPet(progress, profileScope), balance = progress.koins.toLong(),
            level = progress.studentLevel, profileId = profileScope.profileId,
            inventory = LocalMochiActions.inventory(progress,profileScope), transactions = LocalKoinsPresentation.transactions(progress), topics = emptyList(),
            completedLessons = progress.completed.size.toLong(), lastTopic = progress.lessonEvidence.maxByOrNull { it.value.lastDay }?.key?.let { OfflineLearningLibrary.open(it)?.card?.title }, petDialogueLoading = false,
            onCareAction = { action, item -> onChange { state ->
                val now = System.currentTimeMillis()
                val cared = LocalMochiActions.care(state, action, item?.catalogId, now)
                if (cared == state) state else cared.earnDaily(LocalDailyKoins.CARE, LocalDailyKoins.today(now))
            } },
            onAskPetToTalk = { room -> onChange { state -> state.copy(mochi = state.mochi.copy(dialogue = MochiLocalDialogue.answer(room, state.food.toLong(), state.mochi.energy, state.completed.size.toLong(), state.mochi.dialogue))) } },
            onBuyItem = onBuy,
            onEquipItem = { item -> onChange { state ->
                LocalMochiActions.equip(state, item.catalogId)
            } },
            onLaunchMinigame = {}, onBack = onPetBack,
            guestStorage = profileScope is LocalProfileScope.Guest,
            localLedger = true,
            onRename = { name -> onChange { it.copy(mochi = it.mochi.copy(name = name)) } },
            availableShopIds = LocalMochiActions.catalog.map { it.catalogId }.toSet(),
            extraShopItems = LocalMochiActions.catalog,
            extraRoomContent = {
                GuestFarmSection(progress, progress.mochi.toPet(progress,profileScope), onChange)
                Button(onClick = { navigate(ROUTE_LEARN) }, modifier = Modifier.fillMaxWidth()) { Text("Practicar con los temas de la biblioteca") }
            },
            extraWardrobeContent = { LegacyMochiCollection(progress, onChange, profileScope, onBuy) },
            storageError = error
        )
        return
    }
    var tab by rememberSaveable(route) { mutableStateOf(route) }
    var confirmReset by remember { mutableStateOf(false) }
    var onlyPending by rememberSaveable { mutableStateOf(false) }
    var onlyDue by rememberSaveable { mutableStateOf(false) }
    var selectedArea by rememberSaveable { mutableStateOf<String?>(null) }
    var lessonQuery by rememberSaveable { mutableStateOf("") }
    val pet = progress.mochi.toPet(progress,profileScope)
    val audioContext = LocalContext.current
    Column(Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (route != ROUTE_TUTOR) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(if (route == ROUTE_HOME) "Kiani" else when (route) {
                    ROUTE_LEARN -> "Aprender"
                    ROUTE_TUTOR -> "Tutor"
                    ROUTE_PROFILE -> "Perfil"
                    ROUTE_PROGRESS -> "Progreso"
                    else -> "Kiani"
                }, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (route == ROUTE_HOME) "Hola, ${progress.student.nickname.ifBlank { "estudiante" }}" else
                    when(route) { ROUTE_LEARN -> "Tu biblioteca"; ROUTE_TUTOR -> "Pregunta lo que quieras aprender"; ROUTE_PROFILE -> "Tu espacio"; ROUTE_PROGRESS -> "Cada paso cuenta"; else -> "Tu espacio" },
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnimatedKoinsCoin(Modifier.size(26.dp))
                    Text("${progress.koins} Koins", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        }
        if (route == ROUTE_PROFILE) TextButton(onClick = onExit, modifier = Modifier.testTag("guest_exit")) { Text("Cerrar sesión") }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Column(Modifier.weight(1f)) {
            if (route == ROUTE_LEARN) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = tab == "learn", onClick = { KianiUiAudio.play(audioContext, "select"); tab = "learn" }, label = { Text("Clases") })
                    FilterChip(selected = tab == "knowledge", onClick = { KianiUiAudio.play(audioContext, "select"); tab = "knowledge" }, label = { Text("Biblioteca") }, modifier = Modifier.testTag("guest_knowledge"))
                }
            }
            if (route == ROUTE_LEARN && tab == "learn") {
                    val pending = OfflineLearningLibrary.cards.filterNot { it.id in progress.completed }
                    val today = LocalDailyKoins.today()
                    val due = LocalStudyPlan.due(progress, today)
                    val recommended = LocalStudyPlan.next(progress,today)
                    val candidates = (when { onlyPending -> pending; onlyDue -> due; else -> OfflineLearningLibrary.cards })
                        .filter { selectedArea == null || it.area == selectedArea }
                    val visibleCards = remember(lessonQuery, candidates) {
                        OfflineLearningLibrary.searchCards(lessonQuery, candidates)
                    }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item(key = "learning_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Card(onClick = { KianiUiAudio.play(audioContext, "confirm"); onOpenStudio() },
                        modifier = Modifier.fillMaxWidth().testTag("guest_manga_studio"), shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            PetAvatarView(pet = pet, size = 76.dp, animateFloat = false)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Manga Studio", style = MaterialTheme.typography.headlineSmall)
                                Text("Explora clases en formato de historia", style = MaterialTheme.typography.bodyMedium)
                                Text("Abrir Manga Studio", style = MaterialTheme.typography.labelLarge)
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        }
                    }
                    Text("Nivel ${progress.studentLevel} · ${progress.studentXp} XP")
                    if (progress.multiplierRemaining > 0) Text("XP x2 activo: ${progress.multiplierRemaining} actividades restantes")
                    Text("${progress.completed.size} de ${OfflineLearningLibrary.cards.size} clases completadas",
                        style = MaterialTheme.typography.titleMedium)
                    LinearWavyProgressIndicator(progress = { progress.completed.size.toFloat() / OfflineLearningLibrary.cards.size }, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
                    recommended?.let { card ->
                        ElevatedCard(onClick = { KianiUiAudio.play(audioContext, "confirm"); onOpenLesson(card.id) }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                Text(if (card in due) "Repaso recomendado" else "Siguiente clase recomendada", style = MaterialTheme.typography.labelLarge)
                                Text(card.title, style = MaterialTheme.typography.titleMedium)
                                Text(LocalStudyPlan.reason(progress, card, today))
                            }
                        }
                    }
                    Button(onClick = { onOpenLesson((pending.ifEmpty { OfflineLearningLibrary.cards }).random().id) },
                        modifier = Modifier.fillMaxWidth().testTag("guest_discover")) { Text("Sorpréndeme · aprender algo útil") }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = onlyPending, onClick = { onlyPending = !onlyPending; onlyDue = false }, label = { Text("Sin completar (${pending.size})") })
                        FilterChip(selected = onlyDue, onClick = { onlyDue = !onlyDue; onlyPending = false }, label = { Text("Repasos (${due.size})") })
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = selectedArea == null, onClick = { selectedArea = null }, label = { Text("Todas las materias") })
                        OfflineLearningLibrary.cards.map { it.area }.distinct().forEach { area ->
                            FilterChip(selected = selectedArea == area, onClick = { selectedArea = area }, label = { Text(area) })
                        }
                    }
                    OutlinedTextField(
                        value = lessonQuery,
                        onValueChange = { lessonQuery = it.take(160) },
                        label = { Text("Buscar clases") },
                        placeholder = { Text("Ej. matemáticas, agua, porcentajes") },
                        singleLine = true,
                        trailingIcon = {
                            if (lessonQuery.isNotEmpty()) TextButton(onClick = { lessonQuery = "" }) { Text("Borrar") }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("guest_lesson_search")
                    )
                    if (lessonQuery.isNotBlank()) Text("Coincidencias: ${visibleCards.size}", style = MaterialTheme.typography.labelMedium)
                    if (visibleCards.isEmpty()) Text(
                        if (lessonQuery.isNotBlank() || selectedArea != null) "No encontramos clases con estos filtros. Prueba otra búsqueda o materia."
                        else if (onlyDue) "No tienes repasos pendientes por ahora."
                        else "¡Has completado todas las clases! Puedes repetirlas cuando quieras."
                    )
                        }
                    }
                    items(visibleCards, key = { it.id }) { card ->
                        val completed = card.id in progress.completed
                        Surface(onClick = { KianiUiAudio.play(audioContext, "confirm"); onOpenLesson(card.id) },
                            modifier = Modifier.fillMaxWidth().testTag("guest_lesson_${card.id}"),
                            shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text(card.area, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Text(card.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(card.summary, style = MaterialTheme.typography.bodyMedium)
                                    progress.lessonEvidence[card.id]?.let { e ->
                                        Text("Última práctica: ${e.lastCorrect}/${e.lastTotal} · ${e.attempts} intentos" + if (e.lastAssisted) " · con apoyo" else "", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(if (card in due) LocalStudyPlan.reason(progress, card, today) else if (completed) "Completada · repetir" else "Primera práctica: +${GuestProgress.KOINS_PER_LESSON} Koins", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                                Surface(shape = MaterialTheme.shapes.medium,
                                    color = if (completed) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer) {
                                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                        Icon(if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.MenuBook,
                                            contentDescription = if (completed) "Completada" else "Abrir clase")
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (tab == "tutor") {
                Box(Modifier.weight(1f).fillMaxWidth()) { GuestLocalTutorPanel(progress, onChange, onTutorResult, pet = pet) }
            } else Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (route == ROUTE_HOME) {
                    val today = LocalDailyKoins.today()
                    val nextLesson = LocalStudyPlan.next(progress, today)
                    com.example.ui.components.KianiStudyJourney(
                        pet = pet, title = nextLesson?.title ?: "Explora tus clases",
                        detail = nextLesson?.let { LocalStudyPlan.reason(progress, it, today) } ?: "Elige un tema de tu biblioteca.",
                        completed = progress.completed.size, total = OfflineLearningLibrary.cards.size,
                        onContinue = { KianiUiAudio.play(audioContext, "confirm"); navigate(ROUTE_LEARN) },
                        onVisit = { KianiUiAudio.play(audioContext, "select"); navigate(ROUTE_PET) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Tu avance", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("${progress.completed.size} clases completadas", style = MaterialTheme.typography.bodyMedium)
                        }
                        TextButton(onClick = { navigate(ROUTE_PROGRESS) }) { Text("Mi progreso") }
                    }
                    OutlinedButton(onClick = { navigate(ROUTE_TUTOR) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("guest_tutor")) { Icon(Icons.Rounded.Psychology, contentDescription = null)
                        Spacer(Modifier.width(8.dp)); Text("Consultar al tutor") }
                    LocalDailyMissionsCard(progress.dailyKoins, (progress.petPurchases[LocalMochiActions.STREAK_PROTECTOR] ?: 0) - (progress.petConsumed[LocalMochiActions.STREAK_PROTECTOR] ?: 0))
                } else if (route == ROUTE_PROGRESS) {
                    TextButton(onClick = { navigate(ROUTE_PROFILE) }) { Text("Volver al perfil") }
                    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Mi progreso", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("${progress.completed.size}", style = MaterialTheme.typography.displayMedium)
                            Text("Clases completadas de ${OfflineLearningLibrary.cards.size}")
                            LinearWavyProgressIndicator(progress = { progress.completed.size.toFloat() / OfflineLearningLibrary.cards.size.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
                            Text("Nivel ${progress.studentLevel} · ${progress.studentXp} XP", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Text("Clases con todas las preguntas acertadas sin ayuda: " + progress.lessonEvidence.count { (id,e) -> e.bestIndependent == OfflineLearningLibrary.open(id)?.questions?.size })
                    Text("Recompensas educativas desbloqueadas: ${progress.academicRewardIds.size}")
                    Text("Saldo disponible: ${progress.koins} Koins")
                    Text("Nivel ${progress.studentLevel} · ${progress.studentXp} XP")
                    Text("Pistas adicionales: ${progress.hintsRemaining} · XP x2: ${progress.multiplierRemaining} usos")
                    LocalDailyMissionsCard(progress.dailyKoins, (progress.petPurchases[LocalMochiActions.STREAK_PROTECTOR] ?: 0) - (progress.petConsumed[LocalMochiActions.STREAK_PROTECTOR] ?: 0))
                    Text("Emotes desbloqueados: ${progress.unlockedEmotes().size}")
                    Button(onClick = { navigate(ROUTE_LEARN) }, modifier = Modifier.fillMaxWidth()) { Text("Seguir aprendiendo") }
                } else if (tab == "knowledge") {
                    KnowledgeLibraryPanel(ownerId = profileScope.ownerId, preferredApproach = GuestDiagnostic.recommendation(progress.diagnosticAnswers)?.primaryApproach, onGuestEvidence = onGuestEvidence)
                } else if (tab == "profile") {
                    profileSettings()
                    GuestProfilePanel(progress, onChange, onOpenLearning = { navigate(ROUTE_LEARN) }, cloudBackupAvailable = profileScope.mayUseCloudBackup, pet = pet)
                    OutlinedButton(onClick = { navigate(ROUTE_PROGRESS) }, modifier = Modifier.fillMaxWidth()) { Text("Ver mi progreso") }
                }
                if (route == ROUTE_PROFILE) Text(if (profileScope.mayUseCloudBackup) "El progreso se guarda en este dispositivo. Consulta y confirma las copias desde tu perfil." else "Tu progreso se guarda solo en este celular. Si borras los datos de Kiani, desinstalas la aplicación o cambias de celular, perderás tu avance.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("guest_storage_warning"))
                if (route == ROUTE_PROFILE && allowReset) TextButton(onClick = { confirmReset = true }) { Text("Borrar progreso local") }
            }
        }
    }
    if (confirmReset) AlertDialog(onDismissRequest = { confirmReset = false },
        title = { Text("¿Borrar tus avances locales?") },
        text = { Text("Se borrarán el perfil, diagnóstico, historial del tutor, clases, prácticas, Koins, ropa, colores y accesorios desbloqueados, granja, récords de arte, partidas 3D y estado de Mochi. No afecta los datos de otros perfiles.") },
        confirmButton = { TextButton(onClick = { confirmReset = false; onReset() }) { Text("Borrar") } },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancelar") } })
}

/** Retain earned cosmetics from earlier offline beta; not a second pet world. */
@Composable
private fun LegacyMochiCollection(progress: GuestProgress, onChange: ((GuestProgress) -> GuestProgress) -> Unit, profileScope: LocalProfileScope, onBuy: (ShopItem) -> Unit) {
    var colorPage by rememberSaveable(profileScope.profileId) { mutableIntStateOf(0) }
    var accessoryPage by rememberSaveable(profileScope.profileId) { mutableIntStateOf(0) }
    var ownedAccessoriesOnly by rememberSaveable(profileScope.profileId) { mutableStateOf(false) }
    var outfitPage by rememberSaveable(profileScope.profileId) { mutableIntStateOf(0) }
    var ownedOutfitsOnly by rememberSaveable(profileScope.profileId) { mutableStateOf(false) }
    var confirmOutfit by remember(profileScope) { mutableStateOf<String?>(null) }
    var confirmColor by remember(profileScope) { mutableStateOf<String?>(null) }
    var confirmAccessory by remember(profileScope) { mutableStateOf<String?>(null) }
    var rewardReplay by remember(profileScope) { mutableIntStateOf(0) }
    var selectedEmote by remember(profileScope) { mutableStateOf<String?>(null) }
    val pet = progress.mochi.toPet(progress,profileScope)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PetAvatarView(pet = pet, size = 104.dp, animateFloat = selectedEmote?.let { progress.canPlayEmote(it) } == true,
            previewEmoteId = selectedEmote?.takeIf { progress.canPlayEmote(it) },
            previewReplay = rewardReplay, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text("Mis emotes · ${progress.unlockedEmotes().size}/${GuestProgress.EMOTES.size}",
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Colección local. Desbloquea animaciones aprendiendo o jugando, sin gastar Koins.",
            style = MaterialTheme.typography.bodySmall)
        GuestProgress.EMOTES.forEach { reward ->
            val unlocked = progress.canPlayEmote(reward.id)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(reward.title, fontWeight = FontWeight.Medium)
                    Text(reward.requirement, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    onClick = { selectedEmote = reward.id; rewardReplay++ },
                    enabled = unlocked,
                    modifier = Modifier.testTag("guest_emote_${reward.id}")
                ) { Text(if (unlocked) "Reproducir" else "Bloqueado") }
            }
        }
        Text("Personaliza a Mochi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Koins locales: ${progress.koins}. Gana ${GuestProgress.KOINS_PER_LESSON} al completar cada clase por primera vez. También ganas ${GuestAcademicRewards.CONCEPT_REWARD} por concepto sin ayuda y ${GuestAcademicRewards.ROUTE_REWARD} por ruta completada, una sola vez. No se transfieren a cuentas Google.", style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = { onChange { it.equipColor("skin_default") } },
            enabled = progress.equippedColor != "skin_default", modifier = Modifier.fillMaxWidth()) { Text("Color original") }
        val colorEntries = GuestProgress.COLORS.entries.toList()
        val colorPageSize = 6
        val colorPageCount = ((colorEntries.size - 1).coerceAtLeast(0) / colorPageSize) + 1
        val visibleColorPage = colorPage.coerceIn(0, colorPageCount - 1)
        Text("Colores disponibles: ${colorEntries.size + 1} · Incluye el original", style = MaterialTheme.typography.bodySmall)
        colorEntries.drop(visibleColorPage * colorPageSize).take(colorPageSize).forEach { (id, item) ->
            val owned = id in progress.ownedColors
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PetAvatarView(pet = pet.copy(equippedSkin = id), size = 48.dp, animateFloat = false)
                Text(item.title, modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = { if (owned) onChange { it.equipColor(id) } else confirmColor = id },
                    enabled = if (owned) progress.equippedColor != id else progress.koins >= item.price,
                    modifier = Modifier.testTag("guest_color_$id")
                ) { Text(if (progress.equippedColor == id) "Equipado" else if (owned) "Equipar" else "${item.price} Koins") }
            }
        }
        if (colorPageCount > 1) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(enabled = visibleColorPage > 0, onClick = { colorPage = visibleColorPage - 1 }) { Text("Anterior") }
            Text("${visibleColorPage + 1}/$colorPageCount")
            TextButton(enabled = visibleColorPage + 1 < colorPageCount, onClick = { colorPage = visibleColorPage + 1 }) { Text("Siguiente") }
        }
        Text("Vestuario", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = { onChange { it.copy(equippedOutfit = "") } },
            enabled = progress.equippedOutfit.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Sin ropa adicional") }
        FilterChip(selected = ownedOutfitsOnly, onClick = { ownedOutfitsOnly = !ownedOutfitsOnly; outfitPage = 0 }, label = { Text("Solo mis prendas") })
        val outfits = GuestCosmetics.items.filter { it.category == ShopCategory.ROPA && (!ownedOutfitsOnly || GuestCosmetics.owns(progress, it.catalogId)) }
        val outfitPageCount = ((outfits.size - 1).coerceAtLeast(0) / 6) + 1
        val visibleOutfitPage = outfitPage.coerceIn(0, outfitPageCount - 1)
        Text("${outfits.size} prendas", style = MaterialTheme.typography.bodySmall)
        outfits.drop(visibleOutfitPage * 6).take(6).forEach { item ->
            val owned = GuestCosmetics.owns(progress, item.catalogId)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PetAvatarView(pet = pet.copy(equippedOutfit = item.catalogId), size = 48.dp, animateFloat = false)
                Text(item.name, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = {
                    if (owned) onChange { it.equipSharedCosmetic(item.catalogId) } else confirmOutfit = item.catalogId
                }, enabled = if (owned) progress.equippedOutfit != item.catalogId else progress.mochi.hatched && progress.koins.toLong() >= item.price,
                    modifier = Modifier.testTag("local_outfit_${item.catalogId}")) {
                    Text(if (progress.equippedOutfit == item.catalogId) "Equipado" else if (owned) "Equipar" else "${item.price} Koins")
                }
            }
        }
        if (outfitPageCount > 1) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(enabled = visibleOutfitPage > 0, onClick = { outfitPage = visibleOutfitPage - 1 }) { Text("Anterior") }
            Text("${visibleOutfitPage + 1}/$outfitPageCount")
            TextButton(enabled = visibleOutfitPage + 1 < outfitPageCount, onClick = { outfitPage = visibleOutfitPage + 1 }) { Text("Siguiente") }
        }
        Text("Cabello", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("El peinado es independiente de la ropa y los accesorios. Puedes cambiarlo en la tienda.", style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = { onChange { it.copy(equippedHair = "") } },
            enabled = progress.equippedHair.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Quitar peinado") }
        Text("Accesorios", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = { onChange { it.equipAccessory("") } },
            enabled = progress.equippedAccessory.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Sin accesorio") }
        FilterChip(selected = ownedAccessoriesOnly, onClick = { ownedAccessoriesOnly = !ownedAccessoriesOnly; accessoryPage = 0 }, label = { Text("Solo mis accesorios") })
        val accessories = GuestProgress.ACCESSORIES.filterKeys { id ->
            (id !in GuestCosmetics.legacyAliases.values || progress.ownsAccessory(id)) &&
                (!ownedAccessoriesOnly || progress.ownsAccessory(id))
        }.entries.toList()
        val accessoryPageSize = 6
        val accessoryPageCount = ((accessories.size - 1).coerceAtLeast(0) / accessoryPageSize) + 1
        val visibleAccessoryPage = accessoryPage.coerceIn(0, accessoryPageCount - 1)
        Text("${accessories.size} accesorios disponibles", style = MaterialTheme.typography.bodySmall)
        accessories.drop(visibleAccessoryPage * accessoryPageSize).take(accessoryPageSize).forEach { (id, item) ->
            val owned = progress.ownsAccessory(id)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PetAvatarView(pet = pet.copy(equippedAccessory = id), size = 48.dp, animateFloat = false)
                Text(item.title, modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = { if (owned) onChange { it.equipAccessory(id) } else confirmAccessory = id },
                    enabled = if (owned) progress.equippedAccessory != id else progress.koins >= item.price,
                    modifier = Modifier.testTag("guest_accessory_$id")
                ) { Text(if (progress.equippedAccessory == id) "Equipado" else if (owned) "Equipar" else "${item.price} Koins") }
            }
        }
        if (accessoryPageCount > 1) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(enabled = visibleAccessoryPage > 0, onClick = { accessoryPage = visibleAccessoryPage - 1 }) { Text("Anterior") }
            Text("${visibleAccessoryPage + 1}/$accessoryPageCount")
            TextButton(enabled = visibleAccessoryPage + 1 < accessoryPageCount, onClick = { accessoryPage = visibleAccessoryPage + 1 }) { Text("Siguiente") }
        }
    }
    confirmOutfit?.let { id ->
        val item = GuestCosmetics.byId(id)
        if (item != null && item.category == ShopCategory.ROPA) AlertDialog(
            onDismissRequest = { confirmOutfit = null },
            title = { Text("¿Desbloquear ${item.name}?") },
            text = { Text("Usarás ${item.price} Koins locales una sola vez. La prenda se guardará en tu colección.") },
            confirmButton = { TextButton(onClick = { confirmOutfit = null; LocalMochiActions.byId(id)?.let(onBuy) }, enabled = progress.mochi.hatched && !GuestCosmetics.owns(progress, id) && progress.koins.toLong() >= item.price) { Text("Desbloquear") } },
            dismissButton = { TextButton(onClick = { confirmOutfit = null }) { Text("Cancelar") } }
        )
    }
    confirmColor?.let { id ->
        val item = GuestProgress.COLORS.getValue(id)
        AlertDialog(
            onDismissRequest = { confirmColor = null },
            title = { Text("¿Desbloquear ${item.title}?") },
            text = { Text("Usarás ${item.price} Koins locales. El color será tuyo en este dispositivo. No es dinero real.") },
            confirmButton = { TextButton(onClick = { confirmColor = null; LocalMochiActions.byId(id)?.let(onBuy) },
                enabled = progress.koins >= item.price && id !in progress.ownedColors) { Text("Desbloquear") } },
            dismissButton = { TextButton(onClick = { confirmColor = null }) { Text("Cancelar") } }
        )
    }
    confirmAccessory?.let { id ->
        val item = GuestProgress.ACCESSORIES.getValue(id)
        AlertDialog(onDismissRequest = { confirmAccessory = null },
            title = { Text("¿Desbloquear ${item.title}?") },
            text = { Text("Usarás ${item.price} Koins locales una sola vez. No es dinero real.") },
            confirmButton = { TextButton(onClick = { confirmAccessory = null; LocalMochiActions.byId(id)?.let(onBuy) },
                enabled = !progress.ownsAccessory(id) && progress.koins >= item.price) { Text("Desbloquear") } },
            dismissButton = { TextButton(onClick = { confirmAccessory = null }) { Text("Cancelar") } })
    }
}
