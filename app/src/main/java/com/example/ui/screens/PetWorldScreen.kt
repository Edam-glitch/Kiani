package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.rotate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.MochiAudio
import com.example.ui.components.KoinsWalletButton
import com.example.ui.components.KoinsWalletDialog
import com.example.ui.components.KoinsCoin
import com.example.ui.components.MochiWardrobeGallery
import com.example.ui.components.MochiCareMotion
import com.example.ui.components.Arcade3DSection
import com.example.ui.components.MochiArcadeSection
import com.example.ui.components.LocalTopicArcade
import com.example.ui.components.MochiArtStudioSection
import com.example.ui.components.rememberLightweightGraphics
import com.example.ui.components.kianiAmbientMotionVisible
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CoinTransaction
import com.example.data.model.InventoryItem
import com.example.data.model.LearningTopic
import com.example.data.model.PetStage
import com.example.data.model.ShopCatalog
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.data.model.VirtualPet
import com.example.data.security.PrivacySanitizer
import com.example.ui.components.MentiCard
import com.example.ui.components.NeedMeterRow
import com.example.ui.components.PetAvatarView
import com.example.ui.components.StatPill
import com.example.ui.theme.MentiAmber
import com.example.ui.theme.MentiCoral
import com.example.ui.theme.MentiEmerald
import com.example.ui.theme.MentiIndigo
import com.example.ui.theme.MentiMint
import com.example.ui.theme.MentiSky
import com.example.ui.viewmodel.DashboardData

private enum class PetRoom(val label: String, val icon: ImageVector) {
    CASA("Casa", Icons.Rounded.Home),
    BANO("Baño", Icons.Rounded.Shower),
    ESCUELA("Escuela", Icons.Rounded.School),
    GIMNASIO("Gimnasio", Icons.Rounded.FitnessCenter),
    PARQUE("Parque", Icons.Rounded.Park),
    TIENDA("Tienda", Icons.Rounded.Storefront),
    SALA_JUEGOS("Sala juegos", Icons.Rounded.SportsEsports),
    HABITACION("Habitación", Icons.Rounded.Chair)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PetWorldScreen(
    data: DashboardData,
    petDialogueLoading: Boolean,
    onCareAction: (action: String, consumeItem: InventoryItem?) -> Unit,
    onAskPetToTalk: (contextHint: String) -> Unit,
    onBuyItem: (ShopItem) -> Unit,
    onEquipItem: (InventoryItem) -> Unit,
    onLaunchMinigame: (LearningTopic) -> Unit,
    onBack: () -> Unit,
    onRename: ((String) -> Unit)? = null
) {
    val profile = data.profile ?: return
    val pet = data.pet ?: return
    SharedMochiWorld(pet, profile.eduCoins, profile.level, profile.userId,
        data.inventory, data.transactions, data.topics,
        data.topics.sumOf { it.completedLessons.coerceAtLeast(0L) },
        data.evaluations.filter {
            it.evaluationType == com.example.data.model.EvaluationType.QUIZ_LECCION.key && it.createdAt != null
        }.maxByOrNull { it.createdAt?.seconds ?: Long.MIN_VALUE }?.topicTitle,
        petDialogueLoading, onCareAction, onAskPetToTalk, onBuyItem, onEquipItem, onLaunchMinigame, onBack, onRename = onRename)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SharedMochiWorld(
    pet: VirtualPet,
    balance: Long,
    level: Long,
    profileId: String,
    inventory: List<InventoryItem>,
    transactions: List<CoinTransaction>,
    topics: List<LearningTopic>,
    completedLessons: Long,
    lastTopic: String?,
    petDialogueLoading: Boolean,
    onCareAction: (String, InventoryItem?) -> Unit,
    onAskPetToTalk: (String) -> Unit,
    onBuyItem: (ShopItem) -> Unit,
    onEquipItem: (InventoryItem) -> Unit,
    onLaunchMinigame: (LearningTopic) -> Unit,
    onBack: () -> Unit,
    guestStorage: Boolean = false,
    localLedger: Boolean = guestStorage,
    onRename: ((String) -> Unit)? = null,
    availableShopIds: Set<String>? = null,
    extraShopItems: List<ShopItem> = emptyList(),
    extraRoomContent: @Composable () -> Unit = {},
    extraWardrobeContent: @Composable () -> Unit = {},
    storageError: String? = null
) {
    val visibleCatalog = remember(availableShopIds, extraShopItems) {
        (ShopCatalog.items + extraShopItems).distinctBy { it.catalogId }
            .filter { availableShopIds == null || it.catalogId in availableShopIds }
    }
    BackHandler { onBack() }
    val gameAudioContext = LocalContext.current
    LaunchedEffect(gameAudioContext) { MochiAudio.preload(gameAudioContext) }

    var renameOpen by rememberSaveable(pet.userId) { mutableStateOf(false) }
    var draftName by rememberSaveable(pet.userId) { mutableStateOf(pet.name) }
    if (renameOpen && onRename != null) {
        val clean = PrivacySanitizer.redactPersonalData(draftName).trim().take(30)
        AlertDialog(onDismissRequest = { renameOpen = false }, title = { Text("Nombre de tu compañero") },
            text = { OutlinedTextField(value = draftName, onValueChange = { draftName = it.take(30) },
                label = { Text("Nombre") }, singleLine = true) },
            confirmButton = { TextButton(enabled = clean.isNotBlank() && clean == draftName.trim(), onClick = {
                onRename(clean); renameOpen = false
            }) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { renameOpen = false }) { Text("Cancelar") } })
    }
    var walletOpen by rememberSaveable(pet.userId) { mutableStateOf(false) }
    if (walletOpen) KoinsWalletDialog(balance) { walletOpen = false }
    var currentRoom by rememberSaveable(pet.userId) { mutableStateOf(PetRoom.CASA) }
    var selectedShopFilter by rememberSaveable(pet.userId) { mutableStateOf<ShopCategory?>(null) }
    var requestedActivity by remember(currentRoom) { mutableStateOf<String?>(null) }
    var activityRequestId by remember(currentRoom) { mutableStateOf(0) }
    val roomListState = rememberLazyListState()
    val roomScope = rememberCoroutineScope()
    fun equipment(action: String): InventoryItem? {
        val id = when (action) { "study_school" -> "material_escolar"; "train_gym" -> "accesorio_deportivo"; else -> return null }
        return inventory.firstOrNull { it.catalogId == id && it.quantity > 0 }
    }
    fun requestActivity(action: String) {
        roomScope.launch {
            roomListState.scrollToItem(0)
            requestedActivity = action
            activityRequestId++
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("pet_world_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.a11y_back))
                }
                Column {
                    Text(
                        text = "Mundo de ${pet.name}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${pet.petStage.label} · ${if (pet.houseExpanded) "Casa con Mirador" else "Casa acogedora"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            KoinsWalletButton(balance = balance, onClick = {
                MochiAudio.play(gameAudioContext, "tap")
                walletOpen = true
            })
        }

        storageError?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp)) }

        // Shared room strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PetRoom.entries.forEach { room ->
                Surface(
                    onClick = {
                        if (currentRoom != room) com.example.ui.components.KianiUiAudio.play(gameAudioContext, "select")
                        currentRoom = room
                    },
                    shape = MaterialTheme.shapes.extraLarge,
                    color = if (currentRoom == room) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.width(104.dp).heightIn(min = 82.dp).testTag("pet_room_${room.name.lowercase()}")
                ) {
                    Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(room.icon, contentDescription = null, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(5.dp))
                        Text(room.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }

        LazyColumn(
            state = roomListState,
            modifier = Modifier.fillMaxSize().testTag("pet_room_scroll"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // The pet stage belongs to interactive rooms, not catalog or arcade browsing.
            if (currentRoom !in setOf(PetRoom.TIENDA, PetRoom.SALA_JUEGOS)) item {
                PetStageHeroCard(
                    pet = pet,
                    room = currentRoom,
                    dialogueLoading = petDialogueLoading,
                    onTalk = { onAskPetToTalk("Estamos en el espacio: ${currentRoom.label}") },
                    onActivity = { action -> onCareAction(action, equipment(action)) },
                    requestedActivity = requestedActivity,
                    activityRequestId = activityRequestId,
                    onActivityRequestConsumed = { requestedActivity = null }
                )
            }

            // Room-Specific Functional Activities
            item {
                when (currentRoom) {
                    PetRoom.CASA -> CasaRoomSection(
                        pet = pet,
                        foodInventory = inventory.filter { it.category in setOf(ShopCategory.COMIDA.key, ShopCategory.REGALO.key) && it.quantity > 0L },
                        onCare = onCareAction
                    )
                    PetRoom.BANO -> Text("Toca la tina para bañar a ${pet.name}.", style = MaterialTheme.typography.bodyMedium)
                    PetRoom.ESCUELA -> EscuelaRoomSection(
                        pet = pet,
                        topics = topics,
                        hasSchoolKit = inventory.any { it.catalogId == "material_escolar" && it.quantity > 0L },
                        onStudyTogether = { onCareAction("study_school", equipment("study_school")) },
                        onAskReviewDialogue = { onAskPetToTalk("Estamos en la escuela repasando temas de clase") }
                    )
                    PetRoom.GIMNASIO -> GimnasioRoomSection(
                        pet = pet,
                        hasSportGear = inventory.any { it.catalogId == "accesorio_deportivo" && it.quantity > 0L },
                        onTrain = { requestActivity("train_gym") }
                    )
                    PetRoom.PARQUE -> ParqueRoomSection(
                        pet = pet,
                        hasToy = inventory.any { it.catalogId == "juguete_basico" && it.quantity > 0L },
                        onPlay = { requestActivity("play_park") },
                        onAffection = { onCareAction("hug", null) }
                    )
                    PetRoom.TIENDA -> TiendaRoomSection(
                        pet = pet,
                        eduCoins = balance,
                        transactions = transactions,
                        inventory = inventory,
                        selectedCategory = selectedShopFilter,
                        onSelectCategory = { selectedShopFilter = it },
                        onBuy = onBuyItem,
                        onEquip = onEquipItem,
                        catalog = visibleCatalog,
                        localHistory = localLedger
                    )
                    PetRoom.SALA_JUEGOS -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Arcade3DSection(profileId = profileId, guest = guestStorage)
                        MochiArcadeSection(lessons = completedLessons, level = level, profileId = profileId, guest = guestStorage, pet = pet)
                        MochiArtStudioSection(userId = profileId, lastTopic = lastTopic, guest = guestStorage,
                            specialMission = inventory.any { it.catalogId == "ventaja_mision_especial" && it.quantity > 0 })
                        inventory.firstOrNull { it.catalogId == "juguete_basico" && it.quantity > 0 }?.let { toy ->
                            OutlinedButton(onClick = { onCareAction("play_toy", toy) }, modifier = Modifier.fillMaxWidth()) { Text("Jugar con el cubo luminoso") }
                        }
                        LocalTopicArcade(profileId = profileId, guest = guestStorage)
                        extraRoomContent()
                        if (topics.isNotEmpty()) SalaJuegosRoomSection(topics = topics, onLaunchMinigame = onLaunchMinigame)
                    }
                    PetRoom.HABITACION -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (onRename != null) OutlinedButton(onClick = { draftName = pet.name; renameOpen = true }, modifier = Modifier.fillMaxWidth()) { Text("Cambiar nombre") }
                        HabitacionRoomSection(pet = pet, inventory = inventory, onEquip = onEquipItem, catalog = visibleCatalog)
                        MochiWardrobeGallery(pet = pet)
                        com.example.ui.components.MochiGoalEmote(pet,profileId,guestStorage,
                            starDanceUnlocked = inventory.any { it.catalogId == "ventaja_animacion_mascota" && it.quantity > 0L })
                        if (com.example.BuildConfig.DEBUG) MochiAnimationPreviewLab(pet = pet, inventory = inventory)
                        extraWardrobeContent()
                    }
                }
            }

            if (currentRoom in setOf(PetRoom.TIENDA, PetRoom.SALA_JUEGOS)) item {
                PetStageHeroCard(
                    pet = pet,
                    room = currentRoom,
                    dialogueLoading = petDialogueLoading,
                    onTalk = { onAskPetToTalk("Estamos en el espacio: ${currentRoom.label}") },
                    onActivity = { action -> onCareAction(action, equipment(action)) },
                    requestedActivity = requestedActivity,
                    activityRequestId = activityRequestId,
                    onActivityRequestConsumed = { requestedActivity = null }
                )
            }

            // All 8 Care Needs + 5 Attributes Overview
            if (currentRoom != PetRoom.TIENDA) {
                item {
                    PetNeedsAndAttributesCard(pet = pet)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PetStageHeroCard(
    pet: VirtualPet,
    room: PetRoom,
    dialogueLoading: Boolean,
    onTalk: () -> Unit,
    onActivity: (String) -> Unit,
    requestedActivity: String?,
    activityRequestId: Int,
    onActivityRequestConsumed: () -> Unit
) {
    val audioContext = LocalContext.current
    var soundEnabled by remember { mutableStateOf(!MochiAudio.muted(audioContext)) }
    var soundVolume by remember { mutableStateOf(MochiAudio.volume(audioContext)) }
    var activeObject by remember(pet.userId, room) { mutableStateOf("") }
    var fruitReady by rememberSaveable(pet.userId, room) { mutableStateOf(false) }
    var dragOffset by remember(pet.userId, room) { mutableStateOf(Offset.Zero) }
    fun beginAction(action: String) {
        if (activeObject.isNotEmpty()) return
        activeObject = action
        fruitReady = false
        dragOffset = Offset.Zero
        MochiAudio.play(audioContext, when(action) {
            "feed_free" -> "eat"
            "sleep" -> "sleep"
            "bathe" -> "bath"
            "play_park" -> "swing"
            "train_gym" -> "gym"
            "preview_play" -> "play"
            else -> "pet"
        })
        if (action != "preview_play" && action != "touch") onActivity(action)
    }
    LaunchedEffect(activityRequestId) {
        if (activityRequestId > 0) requestedActivity?.let {
            onActivityRequestConsumed()
            beginAction(it)
        }
    }
    LaunchedEffect(pet.userId, room, activeObject) {
        if (activeObject.isNotEmpty()) {
            delay(MochiCareMotion.duration(activeObject).coerceAtLeast(1).toLong())
            activeObject = ""
        }
    }
    val objectMotion by animateFloatAsState(if (activeObject.isEmpty()) 0f else 1f, spring(), label = "object motion")
    val nextStage = PetStage.entries.firstOrNull { it.order == pet.petStage.order + 1 }
    val evoProgress = if (nextStage == null) {
        1f
    } else {
        val prevMin = pet.petStage.minXp.toFloat()
        val span = (nextStage.minXp - pet.petStage.minXp).coerceAtLeast(1L).toFloat()
        ((pet.petXp - prevMin) / span).coerceIn(0f, 1f)
    }

    MentiCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                    Text(
                        text = room.label,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        text = "${pet.petXp} XP Mascota",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (room == PetRoom.CASA) {
                // Keep the accessible action above the illustration so short viewports can reach it.
                OutlinedButton(
                    onClick = {
                        if (fruitReady) beginAction("feed_free")
                        else { fruitReady = true; MochiAudio.play(audioContext, "tap") }
                    },
                    enabled = activeObject.isEmpty(),
                    modifier = Modifier.fillMaxWidth().testTag(if (fruitReady) "mochi_feed_accessible" else "pet_feed_free_button")
                ) {
                    Text(if (fruitReady) "Dar fruta" else "Preparar fruta gratis")
                }
                if (fruitReady && activeObject.isEmpty()) {
                    Text("Arrastra la fruta en el escenario o usa Dar fruta.", style = MaterialTheme.typography.bodySmall)
                }
            }
            val lightweight = rememberLightweightGraphics()
            // Only the park uses wind; keep the swing moving during active play even in lightweight mode.
            val motionVisible = kianiAmbientMotionVisible()
            val breeze = if (motionVisible && room == PetRoom.PARQUE && (!lightweight || activeObject == "play_park")) {
                val scenery = rememberInfiniteTransition(label = "scenery")
                val wind by scenery.animateFloat(-1f,1f,infiniteRepeatable(tween(2400),RepeatMode.Reverse),label="breeze")
                wind
            } else 0f
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().height(350.dp).clip(MaterialTheme.shapes.extraLarge),
                contentAlignment = Alignment.TopStart
            ) {
                val sceneW = maxWidth
                val sceneH = maxHeight
                val density = LocalDensity.current
                val avatarSize = minOf(124.dp, sceneW * .42f)
                val idleY = .76f
                val targetX = when(activeObject) {
                    "hug" -> .205f
                    "sleep" -> .815f
                    "play_park" -> .80f
                    "bathe" -> .50f
                    else -> .50f
                }
                val targetY = when(activeObject) {
                    "hug" -> .48f
                    "sleep" -> .55f
                    "play_park" -> .40f
                    "bathe" -> .59f
                    "train_gym" -> .71f
                    "touch" -> .70f
                    else -> idleY
                }
                val baseX by animateFloatAsState(targetX, tween(420), label = "pet position x")
                val petY by animateFloatAsState(targetY, tween(420), label = "pet position y")
                val scale by animateFloatAsState(if (activeObject in listOf("hug","sleep","play_park","bathe")) .72f else 1f, tween(420), label = "pet scale")
                val tilt by animateFloatAsState(if (activeObject == "sleep") 75f else 0f, tween(420), label = "pet tilt")
                val petX = baseX + if (activeObject == "play_park") -breeze * .085f * objectMotion else 0f
                val petSize = avatarSize * scale
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val wall = when(room) {
                        PetRoom.BANO -> Color(0xFFDDF4F8)
                        PetRoom.PARQUE -> Color(0xFFDDF4F1)
                        PetRoom.ESCUELA -> Color(0xFFFFEACB)
                        PetRoom.GIMNASIO -> Color(0xFFDDE9FF)
                        PetRoom.SALA_JUEGOS -> Color(0xFFE9DFFF)
                        PetRoom.TIENDA -> Color(0xFFFFE2E9)
                        else -> Color(0xFFF4E9FF)
                    }
                    drawRect(wall)
                    drawRect(Color(0xFFE1C9B7), Offset(0f,h*.73f), Size(w,h*.27f))
                    drawOval(Color(0xFFCEB9E9), Offset(w*.23f,h*.78f), Size(w*.54f,h*.18f))
                    fun furniture(c: Color,x:Float,y:Float,ww:Float,hh:Float) =
                        drawRoundRect(c,Offset(w*x,h*y),Size(w*ww,h*hh),CornerRadius(w*.025f))
                    fun line(c:Color,x:Float,y:Float,xx:Float,yy:Float,t:Float=.012f) =
                        drawLine(c,Offset(w*x,h*y),Offset(w*xx,h*yy),w*t)
                    fun dot(c:Color,x:Float,y:Float,r:Float) = drawCircle(c,w*r,Offset(w*x,h*y))
                    val wood=Color(0xFFB78E75)
                    val purple=Color(0xFF8C78C8)
                    val mint=Color(0xFF9AD6BD)
                    val cream=Color(0xFFFFF6E6)
                    when(room) {
                        PetRoom.BANO -> {
                            repeat(5) { i -> line(Color.White.copy(alpha = .55f), i*.22f, 0f, i*.22f, .73f, .003f) }
                            repeat(4) { i -> line(Color.White.copy(alpha = .55f), 0f, i*.19f, 1f, i*.19f, .003f) }
                            furniture(Color(0xFF80C4DB),.22f,.55f,.56f,.23f)
                            furniture(Color(0xFFB9EAF5),.20f,.52f,.60f,.09f)
                            line(Color(0xFF8199B7),.71f,.52f,.71f,.38f,.025f)
                            line(Color(0xFF8199B7),.71f,.38f,.62f,.38f,.025f)
                            furniture(Color(0xFF88B4CB),.10f,.22f,.14f,.20f)
                            furniture(Color(0xFFFFC79F),.10f,.42f,.14f,.05f)
                        }
                        PetRoom.PARQUE -> {
                            drawRect(Color(0xFFB9E2AC),Offset(0f,h*.60f),Size(w,h*.40f))
                            drawOval(Color(0xFFF2D6AC),Offset(w*.12f,h*.76f),Size(w*.76f,h*.30f))
                            dot(Color(0xFFFFD78A),.83f,.14f,.065f+breeze*.004f)
                            repeat(8){ i ->
                                val angle=i*Math.PI/4+breeze*.08
                                line(Color(0xFFFFD78A),.83f+kotlin.math.cos(angle).toFloat()*.08f,.14f+kotlin.math.sin(angle).toFloat()*.10f,.83f+kotlin.math.cos(angle).toFloat()*.105f,.14f+kotlin.math.sin(angle).toFloat()*.13f,.006f)
                            }
                            furniture(wood,.12f,.29f,.045f,.42f)
                            withTransform({rotate(breeze*4f,Offset(w*.14f,h*.40f))}){
                                dot(Color(0xFF8DCB9E),.14f,.25f,.13f)
                                dot(Color(0xFFA4D8A3),.06f,.30f,.085f)
                                dot(Color(0xFF76BC91),.23f,.30f,.09f)
                            }
                            line(purple,.66f,.64f,.73f,.27f,.018f)
                            line(purple,.94f,.64f,.87f,.27f,.018f)
                            line(purple,.73f,.27f,.87f,.27f,.018f)
                            withTransform({rotate(breeze*12f,Offset(w*.80f,h*.27f))}){
                                line(wood,.77f,.28f,.77f,.52f,.006f)
                                line(wood,.83f,.28f,.83f,.52f,.006f)
                                furniture(wood,.75f,.52f,.10f,.035f)
                            }
                            repeat(6){i -> dot(Color(0xFFFFB6C9),.05f+i*.15f,.89f,.012f)}
                        }
                        PetRoom.GIMNASIO -> {
                            furniture(Color(0xFFB8D8EB),.06f,.08f,.88f,.31f)
                            repeat(3){i -> line(Color.White,.08f+i*.29f,.09f,.08f+i*.29f,.38f,.006f)}
                            furniture(Color(0xFF646681),.05f,.63f,.29f,.10f)
                            line(Color(0xFF646681),.28f,.64f,.34f,.42f,.025f)
                            furniture(purple,.27f,.39f,.13f,.055f)
                            line(purple,.70f,.68f,.70f,.39f,.025f)
                            line(purple,.92f,.68f,.92f,.39f,.025f)
                            line(Color(0xFF646681),.66f,.43f,.96f,.43f,.015f)
                            dot(Color(0xFF646681),.69f,.43f,.04f)
                            dot(Color(0xFF646681),.93f,.43f,.04f)
                            furniture(purple,.73f,.59f,.16f,.06f)
                            line(wood,.76f,.65f,.76f,.73f)
                            line(wood,.86f,.65f,.86f,.73f)
                            furniture(mint,.04f,.82f,.25f,.12f)
                            repeat(2){i -> line(purple,.77f,.83f+i*.08f,.91f,.83f+i*.08f);dot(purple,.77f,.83f+i*.08f,.027f);dot(purple,.91f,.83f+i*.08f,.027f)}
                        }
                        PetRoom.ESCUELA -> {
                            furniture(wood,.18f,.07f,.64f,.34f)
                            furniture(Color(0xFF699C8A),.20f,.09f,.60f,.30f)
                            repeat(3){i -> line(cream,.27f,.17f+i*.07f,.61f-i*.05f,.17f+i*.07f,.006f)}
                            dot(cream,.90f,.13f,.055f)
                            line(wood,.90f,.13f,.90f,.09f,.005f)
                            line(wood,.90f,.13f,.93f,.14f,.005f)
                            for(x in listOf(.07f,.70f)){
                                furniture(wood,x,.57f,.23f,.065f)
                                line(wood,x+.03f,.63f,x+.03f,.75f)
                                line(wood,x+.20f,.63f,x+.20f,.75f)
                                furniture(Color(0xFF9CBCE5),x+.04f,.48f,.12f,.07f)
                                furniture(mint,x+.15f,.51f,.06f,.04f)
                            }
                            furniture(purple,.04f,.10f,.09f,.29f)
                        }
                        PetRoom.SALA_JUEGOS -> {
                            for(x in listOf(.06f,.70f)){
                                furniture(purple,x,.13f,.24f,.53f)
                                furniture(Color(0xFF403952),x+.025f,.19f,.19f,.21f)
                                dot(mint,x+.12f,.28f,.045f)
                                furniture(Color(0xFFF5B2C5),x+.02f,.42f,.20f,.08f)
                                dot(cream,x+.06f,.45f,.018f)
                                dot(Color(0xFFFFD59E),x+.17f,.45f,.018f)
                            }
                            furniture(Color(0xFF514767),.37f,.08f,.26f,.20f)
                            furniture(Color(0xFF9AD6BD),.39f,.10f,.22f,.16f)
                            furniture(Color(0xFFFFD59E),.40f,.78f,.20f,.10f)
                            dot(purple,.43f,.82f,.018f);dot(purple,.57f,.82f,.018f)
                        }
                        PetRoom.TIENDA -> {
                            furniture(Color(0xFFFFF5E6),.04f,.04f,.92f,.13f)
                            repeat(8){i -> furniture(if(i%2==0) Color(0xFFF2A6BA) else cream,.04f+i*.115f,.12f,.115f,.10f)}
                            furniture(wood,.04f,.29f,.30f,.42f)
                            repeat(3){i -> 
                                line(cream,.05f,.40f+i*.13f,.33f,.40f+i*.13f)
                                furniture(if(i%2==0) mint else purple,.08f,.31f+i*.13f,.09f,.08f)
                                furniture(Color(0xFFFFD59E),.21f,.31f+i*.13f,.09f,.08f)
                            }
                            furniture(Color(0xFFE8B0C5),.67f,.49f,.30f,.24f)
                            furniture(cream,.65f,.47f,.34f,.06f)
                            furniture(Color(0xFF514767),.76f,.38f,.13f,.09f)
                            furniture(mint,.78f,.39f,.09f,.05f)
                        }
                        else -> {
                            furniture(cream,.06f,.08f,.30f,.34f)
                            furniture(Color(0xFFBFE3F6),.08f,.10f,.26f,.30f)
                            line(Color.White,.21f,.10f,.21f,.40f)
                            line(Color.White,.08f,.25f,.34f,.25f)
                            furniture(Color(0xFFE6B6CE),.04f,.10f,.055f,.34f)
                            furniture(Color(0xFFE6B6CE),.33f,.10f,.055f,.34f)
                            furniture(purple,.05f,.48f,.31f,.23f)
                            furniture(Color(0xFFBCA8E0),.06f,.43f,.29f,.17f)
                            furniture(cream,.08f,.49f,.10f,.09f)
                            furniture(mint,.23f,.49f,.10f,.09f)
                            furniture(wood,.69f,.43f,.25f,.30f)
                            furniture(cream,.70f,.45f,.23f,.10f)
                            furniture(mint,.70f,.55f,.23f,.16f)
                            furniture(wood,.56f,.56f,.10f,.15f)
                            line(wood,.61f,.56f,.61f,.37f)
                            furniture(Color(0xFFFFD59E),.55f,.32f,.12f,.09f)
                            furniture(wood,.48f,.08f,.17f,.16f)
                            furniture(cream,.49f,.09f,.15f,.14f)
                            dot(mint,.565f,.16f,.045f)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .offset(x = sceneW * petX - petSize / 2, y = sceneH * petY - petSize / 2)
                        .size(petSize)
                        .rotate(tilt + if (activeObject == "play_park") breeze * 12f * objectMotion else 0f)
                        .testTag("mochi_interactive_avatar")
                ) {
                    PetAvatarView(pet = pet, size = petSize, sceneAction = activeObject,
                        onSceneTap = if (activeObject.isEmpty()) ({ beginAction("touch") }) else null)
                }
                if (activeObject == "bathe" || room == PetRoom.BANO) {
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width; val h = size.height
                        drawRoundRect(Color(0xFF6FB6D1), Offset(w*.20f,h*.62f), Size(w*.60f,h*.16f), CornerRadius(w*.06f))
                        drawRoundRect(Color(0xFFB9EAF5), Offset(w*.20f,h*.61f), Size(w*.60f,h*.045f), CornerRadius(w*.025f))
                        if (activeObject == "bathe") repeat(14) { n ->
                            val x = w*(.23f+(n%7)*.085f)
                            val y = h*(.56f-(n/7)*.075f+breeze*.025f)
                            drawCircle(Color.White.copy(alpha=.88f), w*(.025f+(n%3)*.009f), Offset(x,y))
                            drawCircle(Color(0xFFB5E4FF), w*.011f, Offset(x-w*.006f,y-h*.008f))
                        }
                    }
                }
                if (room == PetRoom.BANO && activeObject.isEmpty()) {
                    Box(Modifier.offset(x = sceneW*.20f, y = sceneH*.62f)
                        .size(width = sceneW*.60f, height = sceneH*.16f)
                        .clickable { beginAction("bathe") }.testTag("mochi_tub"))
                }
                if (activeObject == "feed_free") {
                    Text("¡Ñam!", color = Color(0xFF824C24), style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.offset(x = sceneW*.38f, y = sceneH*.36f))
                }
                if (activeObject == "sleep") {
                    Text("Z z z", color = Color(0xFF6552A0), style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.offset(x = sceneW*.64f, y = sceneH*.30f))
                }

                if (room == PetRoom.CASA || room == PetRoom.HABITACION) {
                    if (activeObject.isEmpty()) {
                        Box(Modifier.offset(x = sceneW*.05f, y = sceneH*.43f)
                            .size(width = sceneW*.31f, height = sceneH*.28f)
                            .clickable(onClickLabel = "Sentarse en el sofá") { beginAction("hug") })
                        Box(Modifier.offset(x = sceneW*.69f, y = sceneH*.43f)
                            .size(width = sceneW*.25f, height = sceneH*.30f)
                            .clickable(onClickLabel = "Acostarse en la cama") { beginAction("sleep") })
                    }
                }
                val objects = when(room) {
                    PetRoom.CASA -> listOf("Sofá" to "hug", "Cama" to "sleep")
                    PetRoom.BANO -> listOf("Entrar a la tina" to "bathe")
                    PetRoom.HABITACION -> listOf("Cama" to "sleep")
                    PetRoom.ESCUELA -> listOf("Pupitre" to "study_school")
                    PetRoom.GIMNASIO -> listOf("Levantar pesas" to "train_gym")
                    PetRoom.PARQUE -> listOf("Columpio" to "play_park")
                    PetRoom.SALA_JUEGOS -> listOf("Juguetes" to "preview_play")
                    PetRoom.TIENDA -> emptyList()
                }
                Row(Modifier.align(Alignment.TopEnd).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    objects.forEach { (label, action) ->
                        FilterChip(selected = activeObject == action, enabled = activeObject.isEmpty(),
                            onClick = { beginAction(action) }, label = { Text(label) },
                            modifier = Modifier.testTag(if (action == "bathe") "pet_bathe_button" else if(action == "sleep") "pet_sleep_button" else "scene_$action"))
                    }
                }
                if (room == PetRoom.CASA && activeObject.isEmpty()) {
                    if (!fruitReady) {
                        Surface(
                            onClick = { fruitReady = true; MochiAudio.play(audioContext, "tap") },
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFFFFF5DA),
                            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp).testTag("pet_feed_scene_tile")
                        ) {
                            Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🍎", style = MaterialTheme.typography.headlineMedium)
                                Text("Comida gratis", color = Color(0xFF684B2E), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    } else {
                        val startX = sceneW*.14f
                        val startY = sceneH*.77f
                        val startPx = with(density) { Offset(startX.toPx(), startY.toPx()) }
                        val mouthPx = with(density) { Offset((sceneW*.5f).toPx(), (sceneH*.76f + avatarSize*.09f).toPx()) }
                        val radiusPx = with(density) { (avatarSize*.28f).toPx() }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFFF5DA),
                            modifier = Modifier
                                .offset(x = startX-26.dp, y = startY-26.dp)
                                .offset { IntOffset(dragOffset.x.roundToInt(),dragOffset.y.roundToInt()) }
                                .size(52.dp)
                                .pointerInput(startPx, mouthPx, radiusPx) {
                                    detectDragGestures(
                                        onDragStart = { MochiAudio.play(audioContext, "drag_start") },
                                        onDragEnd = {
                                            if ((startPx + dragOffset - mouthPx).getDistance() <= radiusPx) beginAction("feed_free")
                                            else dragOffset = Offset.Zero
                                        },
                                        onDragCancel = { dragOffset = Offset.Zero }
                                    ) { change, delta ->
                                        change.consume()
                                        dragOffset += delta
                                    }
                                }
                                .testTag("mochi_draggable_fruit")
                        ) {
                            Box(contentAlignment = Alignment.Center) { Text("🍎", style = MaterialTheme.typography.headlineMedium) }
                        }
                        Text("Arrastra la fruta a su boca", color = Color(0xFF513C70), style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
                    }
                }
            }
            Text("Toca a ${pet.name} para darle mimos", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Sonidos del juego", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = soundEnabled, onCheckedChange = {
                    soundEnabled = it
                    MochiAudio.setMuted(audioContext, !it)
                })
            }
            if (soundEnabled) {
                Text("Volumen de efectos", style = MaterialTheme.typography.labelMedium)
                Slider(value = soundVolume, onValueChange = {
                    soundVolume = it
                    MochiAudio.setVolume(audioContext, it)
                })
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (dialogueLoading) "Pensando..." else "“${pet.lastDialogue}”",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onTalk,
                        enabled = !dialogueLoading,
                        modifier = Modifier.testTag("pet_talk_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = "Escuchar diálogo IA de tu mascota",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Evolución permanente: ${pet.petStage.label}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = nextStage?.let { "Próx: ${it.label}" } ?: "Etapa máxima",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearWavyProgressIndicator(
                    progress = { evoProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun CasaRoomSection(
    pet: VirtualPet,
    foodInventory: List<InventoryItem>,
    onCare: (String, InventoryItem?) -> Unit
) {
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Casa · Cuidados y descanso", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = "Los cuidados básicos son siempre gratuitos. Tu mascota descansa tranquila cuando no estás y nunca corre peligro.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("Usa los objetos del escenario para alimentar, descansar o jugar. El baño tiene su propio espacio.",
                style = MaterialTheme.typography.bodyMedium)

            if (foodInventory.isNotEmpty()) {
                Text("Alimentos y regalos disponibles", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                foodInventory.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${item.name} (x${item.quantity})", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Button(
                                onClick = { onCare(if (item.category == ShopCategory.REGALO.key) "give_gift" else "feed_item", item) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Dar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EscuelaRoomSection(
    pet: VirtualPet,
    topics: List<LearningTopic>,
    hasSchoolKit: Boolean,
    onStudyTogether: () -> Unit,
    onAskReviewDialogue: () -> Unit
) {
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Escuela · Desarrollo intelectual", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = if (hasSchoolKit) "¡Tienes tu Kit Escolar activo! Estudiar juntos impulsa la inteligencia y curiosidad de ${pet.name}." else "Envía a ${pet.name} a leer contigo sobre tus temas de 10.° y 11.°.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onStudyTogether,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pet_school_study_button")
                ) {
                    Text("Estudiar juntos (+8 Int)")
                }
                OutlinedButton(
                    onClick = onAskReviewDialogue,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Preguntar")
                }
            }
            if (pet.memories.isNotEmpty()) {
                Text("Recuerdos académicos de ${pet.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                pet.memories.takeLast(4).reversed().forEach { mem ->
                    Text("• $mem", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (topics.isNotEmpty()) {
                Text(
                    text = "Temas activos juntos: ${topics.take(3).joinToString(", ") { it.title }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun GimnasioRoomSection(
    pet: VirtualPet,
    hasSportGear: Boolean,
    onTrain: () -> Unit
) {
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Gimnasio · Energía y movimiento", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = if (hasSportGear) "Set deportivo equipado: ¡${pet.name} entrena con toda la actitud!" else "Entrena junto a ${pet.name} para subir su actividad física, fuerza y agilidad.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onTrain,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pet_gym_train_button")
            ) {
                Icon(Icons.Rounded.FitnessCenter, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hacer circuito deportivo (+8 Fuerza, +8 Agilidad)")
            }
        }
    }
}

@Composable
private fun ParqueRoomSection(
    pet: VirtualPet,
    hasToy: Boolean,
    onPlay: () -> Unit,
    onAffection: () -> Unit
) {
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Parque · Exploración y diversión", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = if (hasToy) "¡Jueguen con el Cubo Luminoso en el parque!" else "Salir a jugar despeja la mente y aumenta la creatividad y el afecto.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onPlay,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pet_park_play_button")
                ) {
                    Text("Jugar y explorar")
                }
                OutlinedButton(
                    onClick = onAffection,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("pet_affection_button")
                ) {
                    Text("Dar afecto")
                }
            }
        }
    }
}

@Composable
private fun TiendaRoomSection(
    pet: VirtualPet,
    eduCoins: Long,
    transactions: List<CoinTransaction>,
    inventory: List<InventoryItem>,
    selectedCategory: ShopCategory?,
    onSelectCategory: (ShopCategory?) -> Unit,
    onBuy: (ShopItem) -> Unit,
    onEquip: (InventoryItem) -> Unit,
    catalog: List<ShopItem>,
    localHistory: Boolean = false
) {
    val shopContext = LocalContext.current
    var search by rememberSaveable(pet.userId) { mutableStateOf("") }
    var onlyOwned by rememberSaveable(pet.userId) { mutableStateOf(false) }
    var onlyAffordable by rememberSaveable(pet.userId) { mutableStateOf(false) }
    var wishId by rememberSaveable(pet.userId) { mutableStateOf<String?>(null) }
    var confirmId by rememberSaveable(pet.userId) { mutableStateOf<String?>(null) }
    var detailId by rememberSaveable(pet.userId) { mutableStateOf<String?>(null) }
    var page by rememberSaveable(pet.userId) { mutableStateOf(0) }
    LaunchedEffect(search, onlyOwned, onlyAffordable, selectedCategory) { page = 0 }
    val detail = catalog.firstOrNull { it.catalogId == detailId }
    if (detail != null) {
        val ownedItem = inventory.firstOrNull { it.catalogId == detail.catalogId && it.quantity > 0L }
        val owned = !detail.consumable && ownedItem != null
        val equipable = detail.category in setOf(ShopCategory.SKIN, ShopCategory.ROPA, ShopCategory.ACCESORIO, ShopCategory.DECORACION)
        AlertDialog(onDismissRequest = { detailId = null }, title = { Text(detail.name) }, text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ShopItemArt(pet, detail, Modifier.size(146.dp))
                Text(detail.description)
                Text(detail.effectSummary, style = MaterialTheme.typography.bodySmall)
                Text(if (owned) "En tu colección" else if (detail.price == 0L) "Recompensa: ${detail.effectSummary}" else "${detail.price} Koins", fontWeight = FontWeight.Bold)
            }
        }, confirmButton = { if (owned && equipable) TextButton(onClick = { com.example.ui.components.KianiUiAudio.play(shopContext, "select"); ownedItem?.let(onEquip); detailId = null }) { Text("Equipar") }
            else TextButton(enabled = !owned && detail.price > 0L && eduCoins >= detail.price, onClick = {
                detailId = null; confirmId = detail.catalogId
            }) { Text("Comprar") } }, dismissButton = { TextButton(onClick = { detailId = null }) { Text("Cerrar") } })
    }
    val wish = catalog.firstOrNull { it.catalogId == wishId }
    val wishOwned = wish?.let { item -> !item.consumable && inventory.any { it.catalogId == item.catalogId && it.quantity > 0L } } == true
    val confirmation = catalog.firstOrNull { it.catalogId == confirmId }
    if (confirmation != null) {
        val owned = inventory.any { it.catalogId == confirmation.catalogId && it.quantity > 0L }
        val eligible = confirmation.price > 0L && eduCoins >= confirmation.price && (confirmation.consumable || !owned)
        AlertDialog(
            onDismissRequest = { confirmId = null },
            title = { Text("Confirmar compra") },
            text = { Text("${confirmation.name} · ${confirmation.price} Koins. El saldo se actualizará cuando se confirme la operación.") },
            confirmButton = { TextButton(enabled = eligible, onClick = { confirmId = null; com.example.ui.components.KianiUiAudio.play(shopContext, "confirm"); onBuy(confirmation) }) { Text("Comprar") } },
            dismissButton = { TextButton(onClick = { confirmId = null }) { Text("Cancelar") } }
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MentiCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tienda Koins", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "Gana Koins aprendiendo de verdad. Sin dinero real, sin cajas aleatorias y sin comprar calificaciones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.ui.components.AnimatedKoinsCoin(Modifier.size(44.dp))
                    Text("$eduCoins Koins disponibles", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(value = search, onValueChange = { search = it.take(120) }, label = { Text("Buscar artículos") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = onlyOwned, onClick = { onlyOwned = !onlyOwned }, label = { Text("Mis artículos") })
                    FilterChip(selected = onlyAffordable, onClick = { onlyAffordable = !onlyAffordable }, label = { Text("A mi alcance") })
                }
                if (wish != null) {
                    Text("Mi objetivo: ${wish.name}", fontWeight = FontWeight.Bold)
                    LinearWavyProgressIndicator(progress = { if (wishOwned || wish.price <= 0L) 1f else (eduCoins.toDouble() / wish.price).coerceIn(0.0, 1.0).toFloat() }, modifier = Modifier.fillMaxWidth())
                    Text(if (wishOwned) "¡Meta alcanzada! Ya está en tu colección." else if (eduCoins >= wish.price) "¡Ya tienes suficientes Koins!" else "Te faltan ${(wish.price - eduCoins).coerceAtLeast(0L)} Koins")
                    if (!wishOwned && eduCoins >= wish.price) OutlinedButton(onClick = { detailId = wish.catalogId }) { Text("Ver mi objetivo") }
                    TextButton(onClick = { wishId = null }) { Text(if (wishOwned) "Elegir otro objetivo" else "Quitar objetivo") }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("Todos") }
                    )
                    ShopCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(cat) },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        }


        fun normalized(value: String): String = java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase(java.util.Locale.ROOT).trim()
        val terms = normalized(search).split(Regex("\\s+")).filter { it.isNotBlank() }
        val filtered = catalog.filter { item ->
            (selectedCategory == null || item.category == selectedCategory) &&
                (terms.all { it in normalized(listOf(item.name, item.category.label, item.description, item.effectSummary).joinToString(" ")) }) &&
                (!onlyOwned || inventory.any { it.catalogId == item.catalogId && it.quantity > 0L }) &&
                (!onlyAffordable || item.price > 0L && eduCoins >= item.price || inventory.any { it.catalogId == item.catalogId && it.quantity > 0L })
        }
        if (filtered.isEmpty()) Text("No hay artículos con estos filtros.")

        val pageCount = ((filtered.size - 1).coerceAtLeast(0) / 8) + 1
        val visiblePage = page.coerceIn(0, pageCount - 1)
        Text("Artículos disponibles · ${filtered.size}", fontWeight = FontWeight.Bold)
        for (group in filtered.drop(visiblePage*8).take(8).chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                group.forEach { item ->
                    val owned = !item.consumable && inventory.any { it.catalogId == item.catalogId && it.quantity > 0L }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.fillMaxWidth().height(136.dp).clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .clickable { com.example.ui.components.KianiUiAudio.play(shopContext, "select"); detailId = item.catalogId }, contentAlignment = Alignment.Center) {
                                ShopItemArt(pet, item, Modifier.size(124.dp))
                            }
                            Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                modifier = Modifier.heightIn(min = 42.dp), textAlign = TextAlign.Center)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!owned) KoinsCoin(Modifier.size(20.dp))
                                Text(if (owned) "Tuyo" else if (item.price == 0L) "Por logro" else "${item.price} Koins", style = MaterialTheme.typography.labelMedium)
                            }
                            com.example.ui.components.KianiActionButton(onClick = { com.example.ui.components.KianiUiAudio.play(shopContext, "select"); detailId = item.catalogId }, modifier = Modifier.fillMaxWidth().testTag("shop_buy_${item.catalogId}")) {
                                Text("Ver artículo", style = MaterialTheme.typography.labelMedium)
                            }
                            if (!owned && item.price > 0L) TextButton(onClick = { wishId = item.catalogId }) {
                                Text(if (wishId == item.catalogId) "Guardado" else "Guardar objetivo", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                if (group.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (pageCount > 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(enabled = visiblePage > 0, onClick = { page = visiblePage - 1 }) { Text("Anterior") }
            Text("${visiblePage + 1}/$pageCount")
            TextButton(enabled = visiblePage < pageCount - 1, onClick = { page = visiblePage + 1 }) { Text("Siguiente") }
        }
        MochiWardrobeGallery(pet)
        PointsHistorySection(transactions, localHistory)
        MochiCollectionsPreview()
    }
}

@Composable
private fun ShopItemArt(pet: VirtualPet, item: ShopItem, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        val hair = item.catalogId.takeIf { it.startsWith("v2_cabello_") }
        val styled = if (hair != null) pet else when(item.category) {
            ShopCategory.SKIN -> pet.copy(equippedSkin = item.catalogId)
            ShopCategory.ROPA -> pet.copy(equippedOutfit = item.catalogId)
            ShopCategory.ACCESORIO -> pet.copy(equippedAccessory = item.catalogId)
            else -> null
        }
        if (styled != null) PetAvatarView(pet = styled, size = 100.dp, animateFloat = false, previewHairId = hair)
        else Icon(when(item.category) {
            ShopCategory.COMIDA -> Icons.Rounded.Restaurant
            ShopCategory.DECORACION -> Icons.Rounded.Chair
            else -> Icons.Rounded.Category
        }, contentDescription = item.name, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SalaJuegosRoomSection(
    topics: List<LearningTopic>,
    onLaunchMinigame: (LearningTopic) -> Unit
) {
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Sala de juegos adaptativa", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = "Elige uno de tus temas académicos y la IA generará un minijuego adaptado a tu mejor estrategia de aprendizaje.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (topics.isEmpty()) {
                Text(
                    text = "Primero agrega un tema en la pantalla de Inicio para desbloquear minijuegos personalizados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                topics.forEach { topic ->
                    Surface(
                        onClick = { onLaunchMinigame(topic) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sala_minigame_${topic.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(topic.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(topic.subject, style = MaterialTheme.typography.labelSmall)
                            }
                            Icon(Icons.Rounded.SportsEsports, contentDescription = "Jugar", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitacionRoomSection(
    pet: VirtualPet,
    inventory: List<InventoryItem>,
    onEquip: (InventoryItem) -> Unit,
    catalog: List<ShopItem>
) {
    val categories = listOf(ShopCategory.SKIN, ShopCategory.ROPA, ShopCategory.ACCESORIO, ShopCategory.DECORACION)
    var category by rememberSaveable(pet.userId) { mutableStateOf(ShopCategory.SKIN) }
    var previewId by rememberSaveable(pet.userId) { mutableStateOf<String?>(null) }
    var wardrobePage by rememberSaveable(pet.userId, category) { mutableStateOf(0) }
    val categoryItems = catalog.filter { it.category == category && !it.consumable }
    val pageCount = ((categoryItems.size - 1).coerceAtLeast(0) / 6) + 1
    val visiblePage = wardrobePage.coerceIn(0, pageCount - 1)
    val owned = inventory.filter { it.quantity > 0L && it.category in categories.map { c -> c.key } }
    val preview = catalog.firstOrNull { it.catalogId == previewId && it.category == category && !it.consumable }
    val previewHair = preview?.catalogId?.takeIf { it.startsWith("v2_cabello_") }
    val previewPet = when { 
        previewHair != null -> pet
        else -> when (preview?.category) {
        ShopCategory.SKIN -> pet.copy(equippedSkin = preview.catalogId)
        ShopCategory.ROPA -> pet.copy(equippedOutfit = preview.catalogId)
        ShopCategory.ACCESORIO -> pet.copy(equippedAccessory = preview.catalogId)
        else -> pet
    } }
    val selectedOwned = owned.firstOrNull { it.catalogId == previewId }
    val equipped = if (previewHair != null) com.example.ui.components.LocalEquippedMochiHair.current?.takeIf { it.first == pet.userId }?.second.orEmpty() else when (category) {
        ShopCategory.SKIN -> pet.equippedSkin
        ShopCategory.ROPA -> pet.equippedOutfit
        ShopCategory.ACCESORIO -> pet.equippedAccessory
        else -> pet.equippedDecor
    }
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Vestidor de ${pet.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(12.dp), contentAlignment = Alignment.Center) {
                PetAvatarView(pet = previewPet, size = 190.dp, animateFloat = false, previewHairId = previewHair)
            }
            Text(if (preview == null) "Aspecto actual" else "Prueba: ${preview.name}", fontWeight = FontWeight.Medium)
            Text("Vista previa provisional. No cambia tu mascota ni consume Koins.", style = MaterialTheme.typography.bodySmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat; previewId = null }, label = { Text(cat.label) })
                }
            }
            if (category == ShopCategory.DECORACION) Text("La decoración se aplica a la habitación, no al cuerpo de Mochi.", style = MaterialTheme.typography.bodySmall)
            categoryItems.drop(visiblePage * 6).take(6).forEach { item ->
                val isOwned = owned.any { it.catalogId == item.catalogId }
                Surface(onClick = { previewId = item.catalogId }, modifier = Modifier.fillMaxWidth().testTag("wardrobe_preview_${item.catalogId}"), shape = RoundedCornerShape(14.dp), color = if (previewId == item.catalogId) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.Bold)
                            Text(if ((if (item.catalogId.startsWith("v2_cabello_")) com.example.ui.components.LocalEquippedMochiHair.current?.takeIf { it.first == pet.userId }?.second else if (category == ShopCategory.ACCESORIO) pet.equippedAccessory else equipped) == item.catalogId) "Equipado" else if (isOwned) "En tu colección" else if (item.price == 0L) item.effectSummary else "${item.price} Koins · No adquirido", style = MaterialTheme.typography.labelSmall)
                        }
                        Text("Probar")
                    }
                }
            }
            if (pageCount > 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(enabled = visiblePage > 0, onClick = { wardrobePage = visiblePage - 1 }) { Text("Anterior") }
                Text("${visiblePage + 1}/$pageCount")
                TextButton(enabled = visiblePage + 1 < pageCount, onClick = { wardrobePage = visiblePage + 1 }) { Text("Siguiente") }
            }
            if (preview != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { previewId = null }) { Text("Cancelar prueba") }
                    Button(enabled = selectedOwned != null && equipped != previewId, onClick = { selectedOwned?.let(onEquip); previewId = null }) { Text("Equipar") }
                }
                if (selectedOwned == null) Text(if (preview.price == 0L) preview.effectSummary else "Puedes adquirir este artículo en la tienda.", style = MaterialTheme.typography.bodySmall)
            }
            Text("El cabello se equipa por separado en Accesorios. Las formas corporales y las demás capas aún están en preparación.", style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Local-only playback lab. Never grants, buys, or equips emotes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MochiAnimationPreviewLab(pet: VirtualPet, inventory: List<InventoryItem>) {
    val titles = listOf("Saludo", "Sonrisa", "Sacar lengua", "Corazones", "Baile gracioso", "Baile robot", "Breakdance", "Baile futurista", "Transformación legendaria", "Baile de constancia", "Abrazo", "Risa", "Sorpresa", "Timidez", "Guiño", "Aplauso", "Salto", "Giro", "Reverencia", "Siesta", "Bostezo", "Confeti", "Victoria", "Dibujo", "Meditación", "Baile lunar", "Baile disco", "Baile salsa", "Baile cumbia", "Baile estelar")
    var selected by rememberSaveable(pet.userId) { mutableStateOf(0) }
    var clothingPreview by rememberSaveable(pet.userId) { mutableStateOf<String?>(null) }
    var replay by rememberSaveable(pet.userId) { mutableStateOf(0) }
    var scrubMode by rememberSaveable(pet.userId) { mutableStateOf(false) }
    var slowMotion by rememberSaveable(pet.userId) { mutableStateOf(false) }
    var showRigGuides by rememberSaveable(pet.userId) { mutableStateOf(false) }
    var scrubProgress by rememberSaveable(pet.userId) { mutableStateOf(0f) }
    val emoteId = "v2_emote_" + (selected + 1).toString().padStart(2, '0')
    val audits = remember { (1..30).map { number ->
        com.example.ui.components.MochiMotionAudit.inspect(
            "v2_emote_" + number.toString().padStart(2, '0')
        )
    } }
    val audit = audits[selected]
    val flaggedEmotes = audits.count { it.warnings.isNotEmpty() }
    val ownedClothes = inventory.filter { it.quantity > 0L && it.category == ShopCategory.ROPA.key }
    val validClothingPreview = clothingPreview?.takeIf { id -> ownedClothes.any { it.catalogId == id } }
    val previewPet = pet.copy(equippedOutfit = validClothingPreview ?: pet.equippedOutfit)
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Laboratorio de animaciones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Vista de desarrollo: no compra ni desbloquea emotes. Los movimientos aún requieren revisión artística.", style = MaterialTheme.typography.bodySmall)
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer).padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                PetAvatarView(
                    pet = previewPet,
                    size = 210.dp,
                    previewEmoteId = emoteId,
                    previewReplay = replay,
                    previewScrub = if (scrubMode) scrubProgress else null,
                    previewSpeed = if (slowMotion) .5f else 1f,
                    previewRigGuides = showRigGuides,
                    modifier = Modifier.testTag("mochi_emote_preview")
                )
            }
            Text(titles[selected], style = MaterialTheme.typography.titleMedium)
            Text(
                "Control de movimientos: ${audits.size - flaggedEmotes}/30 sin alertas numéricas · ${flaggedEmotes} por revisar",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("emote_audit_overview")
            )
            Text(
                if (audit.warnings.isEmpty()) "Revisión numérica: sin saltos bruscos detectados en ${audit.samples} fotogramas de referencia"
                else "Revisión numérica: ${audit.warnings.size} alerta(s) en ${audit.samples} fotogramas de referencia",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.testTag("emote_motion_audit_summary")
            )
            audit.worstFrameProgress?.let { warningProgress ->
                OutlinedButton(
                    onClick = {
                        scrubMode = true
                        scrubProgress = warningProgress
                    },
                    modifier = Modifier.testTag("emote_jump_to_warning")
                ) {
                    Text("Examinar el fotograma señalado")
                }
            }
            if (audit.warnings.isNotEmpty()) {
                Text(
                    "Revisar: ${audit.warnings.joinToString(" · ")}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("emote_motion_audit_warnings")
                )
            }
            Text(
                "Esta comprobación busca saltos en datos de movimiento; no sustituye revisar la animación y el vestuario en un dispositivo.",
                style = MaterialTheme.typography.bodySmall
            )
            Text("Prueba de superposición con vestuario adquirido", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = validClothingPreview == null, onClick = { clothingPreview = null },
                    label = { Text("Vestuario actual") }, modifier = Modifier.testTag("emote_outfit_current"))
                ownedClothes.forEach { owned ->
                    val outfit = ShopCatalog.items.firstOrNull { it.catalogId == owned.catalogId }
                    FilterChip(
                        selected = validClothingPreview == owned.catalogId,
                        onClick = { clothingPreview = owned.catalogId },
                        label = { Text(outfit?.name ?: owned.catalogId) },
                        modifier = Modifier.testTag("emote_outfit_${owned.catalogId}")
                    )
                }
            }
            Text("Solo se muestran prendas de tu inventario. Esta prueba no equipa ni modifica artículos.",
                style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Switch(checked = scrubMode, onCheckedChange = {
                    scrubMode = it
                    scrubProgress = 0f
                    if (!it) replay++
                }, modifier = Modifier.testTag("emote_scrub_toggle"))
                Text("Revisión fotograma a fotograma", style = MaterialTheme.typography.bodyMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Switch(checked = slowMotion, onCheckedChange = { slowMotion = it },
                    modifier = Modifier.testTag("emote_slow_motion_toggle"))
                Text("Cámara lenta 0,5×", style = MaterialTheme.typography.bodyMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Switch(
                    checked = showRigGuides,
                    onCheckedChange = { showRigGuides = it },
                    modifier = Modifier.testTag("emote_rig_guides_toggle")
                )
                Text("Mostrar pivotes de hombros, manos y pies", style = MaterialTheme.typography.bodyMedium)
            }
            if (scrubMode) {
                Slider(value = scrubProgress, onValueChange = { scrubProgress = it },
                    valueRange = 0f..1f, modifier = Modifier.testTag("emote_scrub_slider"))
                Text("Tiempo: ${(com.example.ui.components.MochiEmoteMotion.duration(emoteId) * scrubProgress).toInt()} ms",
                    style = MaterialTheme.typography.labelSmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { selected = (selected + titles.size - 1) % titles.size; scrubProgress = 0f; replay++ },
                    modifier = Modifier.testTag("emote_previous")
                ) { Text("Anterior") }
                Button(onClick = { scrubMode = false; scrubProgress = 0f; replay++ }, modifier = Modifier.testTag("emote_replay")) {
                    Text("Reproducir")
                }
                OutlinedButton(
                    onClick = { selected = (selected + 1) % titles.size; scrubProgress = 0f; replay++ },
                    modifier = Modifier.testTag("emote_next")
                ) { Text("Siguiente") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                titles.forEachIndexed { index, name ->
                    FilterChip(
                        selected = selected == index,
                        onClick = { selected = index; scrubProgress = 0f; replay++ },
                        label = { Text(name) },
                        modifier = Modifier.testTag("emote_select_${index + 1}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PetNeedsAndAttributesCard(pet: VirtualPet) {
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Bienestar de ${pet.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeedMeterRow("Alimentación", pet.food, MentiAmber)
                    NeedMeterRow("Felicidad", pet.happiness, MentiEmerald)
                    NeedMeterRow("Energía", pet.energy, MentiIndigo)
                    NeedMeterRow("Higiene", pet.hygiene, MentiSky)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeedMeterRow("Actividad física", pet.fitness, MentiCoral)
                    NeedMeterRow("Educación", pet.education, MentiMint)
                    NeedMeterRow("Descanso", pet.rest, MentiIndigo)
                    NeedMeterRow("Afecto", pet.affection, MentiCoral)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text("Atributos de evolución", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AttributeChip("Inteligencia", pet.intelligence)
                AttributeChip("Fuerza", pet.strength)
                AttributeChip("Creatividad", pet.creativity)
                AttributeChip("Agilidad", pet.agility)
                AttributeChip("Curiosidad", pet.curiosity)
            }
        }
    }
}

@Composable
private fun AttributeChip(label: String, value: Long) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = "$label: $value",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PointsHistorySection(transactions: List<CoinTransaction>, localHistory: Boolean = false) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf("all") }
    var limit by rememberSaveable { mutableStateOf(20) }
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Historial de Koins", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Ocultar movimientos" else "Ver movimientos") }
            if (expanded) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "Todos", "earn" to "Ganancias", "spend" to "Gastos").forEach { (key, label) ->
                        FilterChip(selected = filter == key, onClick = { filter = key; limit = 20 }, label = { Text(label) })
                    }
                }
                val matching = transactions.filter { filter == "all" || it.txType == filter }
                val visible = if (localHistory) matching else matching.sortedByDescending { it.createdAt?.seconds ?: Long.MIN_VALUE }
                if (visible.isEmpty()) Text("No hay movimientos disponibles para este filtro.")
                visible.take(limit).forEach { tx ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(tx.reason.ifBlank { "Movimiento de Koins" }, fontWeight = FontWeight.Medium)
                            Text(tx.createdAt?.toDate()?.let { java.text.DateFormat.getDateTimeInstance().format(it) } ?: if (tx.txType == "opening") "Fecha no disponible" else "Fecha pendiente", style = MaterialTheme.typography.bodySmall)
                            Text("Saldo posterior: ${tx.balanceAfter} Koins", style = MaterialTheme.typography.labelSmall)
                        }
                        Text(when (tx.txType) { "earn" -> "+${tx.amount} Koins"; "spend" -> "−${kotlin.math.abs(tx.amount)} Koins"; else -> "${tx.amount} Koins" }, fontWeight = FontWeight.Bold)
                    }
                }
                if (visible.size > limit) TextButton(onClick = { limit += 20 }) { Text("Ver más") }
                Text(if (localHistory) "Últimos 250 movimientos de este perfil; los anteriores se resumen en el saldo inicial." else "Movimientos disponibles en la sincronización actual.", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun MochiCollectionsPreview() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf(0) }
    val collections = listOf(
        "Exploración espacial" to listOf("Galaxia", "Traje espacial", "Casco espacial", "Nave espacial", "Telescopio", "Baile lunar"),
        "Aventura anime" to listOf("Traje ninja", "Traje samurái", "Puntas anime", "Cuernos dragón", "Dragón"),
        "Vida estudiantil" to listOf("Chaqueta universitaria", "Uniforme escolar", "Mochila escolar", "Escritorio", "Pizarra", "Atlas"),
        "Mochi deportivo" to listOf("Camiseta deportiva", "Pantalón corto", "Atlético", "Bicicleta", "Pesas", "Casco bicicleta"),
        "Reino encantado" to listOf("Capa mago", "Alas hada", "Tiara cristal", "Cristal", "Cabello cristal"),
        "Hogar acogedor" to listOf("Pijama nube", "Cama nube", "Planta", "Sofá", "Cojín", "Peluchito"),
        "Festival musical" to listOf("Piano", "Guitarra", "Tambor", "Baile disco", "Baile salsa", "Baile cumbia"),
        "Futuro robótico" to listOf("Traje robot", "Baile robot", "Mochi Toilet", "Robot juguete", "Voz robot"),
        "Reino lunar" to listOf("Mochi lunar", "Capa lunar", "Cabello lunar", "Corona lunar", "Nave lunar", "Cama lunar"),
        "Exploradores" to listOf("Capa aventurera", "Chaleco explorador", "Sombrero pescador", "Bicicleta montaña", "Casa árbol")
    )
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Colecciones temáticas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Próximamente · Catálogo nuevo en preparación", style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Ocultar colecciones" else "Explorar colecciones") }
            if (expanded) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    collections.forEachIndexed { index, collection ->
                        FilterChip(selected = selected == index, onClick = { selected = index }, label = { Text(collection.first) })
                    }
                }
                collections[selected].second.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Text("Vista previa; estos artículos todavía no están disponibles para compra.", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
