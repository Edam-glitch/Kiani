package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.model.InventoryItem
import com.example.data.model.LearningTopic
import com.example.data.model.PetStage
import com.example.data.model.ShopCatalog
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.data.model.VirtualPet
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
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val profile = data.profile ?: return
    val pet = data.pet ?: return

    var currentRoom by remember { mutableStateOf(PetRoom.CASA) }
    var selectedShopFilter by remember { mutableStateOf<ShopCategory?>(null) }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${pet.petStage.label} · ${if (pet.houseExpanded) "Casa con Mirador" else "Casa acogedora"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            StatPill(
                icon = Icons.Rounded.MonetizationOn,
                value = "${profile.eduCoins}",
                tint = MentiAmber,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
            )
        }

        // 7 Unlockable Rooms Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PetRoom.entries.forEach { room ->
                FilterChip(
                    selected = currentRoom == room,
                    onClick = { currentRoom = room },
                    label = { Text(room.label) },
                    leadingIcon = {
                        Icon(room.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier.testTag("pet_room_${room.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Pet Interactive Stage Hero
            item {
                PetStageHeroCard(
                    pet = pet,
                    room = currentRoom,
                    dialogueLoading = petDialogueLoading,
                    onTalk = { onAskPetToTalk("Estamos en el espacio: ${currentRoom.label}") }
                )
            }

            // Room-Specific Functional Activities
            item {
                when (currentRoom) {
                    PetRoom.CASA -> CasaRoomSection(
                        pet = pet,
                        foodInventory = data.inventory.filter { it.category == ShopCategory.COMIDA.key && it.quantity > 0L },
                        onCare = onCareAction
                    )
                    PetRoom.ESCUELA -> EscuelaRoomSection(
                        pet = pet,
                        topics = data.topics,
                        hasSchoolKit = data.inventory.any { it.catalogId == "material_escolar" && it.quantity > 0L },
                        onStudyTogether = { onCareAction("study_school", null) },
                        onAskReviewDialogue = { onAskPetToTalk("Estamos en la escuela repasando temas de clase") }
                    )
                    PetRoom.GIMNASIO -> GimnasioRoomSection(
                        pet = pet,
                        hasSportGear = data.inventory.any { it.catalogId == "accesorio_deportivo" && it.quantity > 0L },
                        onTrain = { onCareAction("train_gym", null) }
                    )
                    PetRoom.PARQUE -> ParqueRoomSection(
                        pet = pet,
                        hasToy = data.inventory.any { it.catalogId == "juguete_basico" && it.quantity > 0L },
                        onPlay = { onCareAction("play_park", null) },
                        onAffection = { onCareAction("hug", null) }
                    )
                    PetRoom.TIENDA -> TiendaRoomSection(
                        eduCoins = profile.eduCoins,
                        inventory = data.inventory,
                        selectedCategory = selectedShopFilter,
                        onSelectCategory = { selectedShopFilter = it },
                        onBuy = onBuyItem
                    )
                    PetRoom.SALA_JUEGOS -> SalaJuegosRoomSection(
                        topics = data.topics,
                        onLaunchMinigame = onLaunchMinigame
                    )
                    PetRoom.HABITACION -> HabitacionRoomSection(
                        pet = pet,
                        inventory = data.inventory,
                        onEquip = onEquipItem
                    )
                }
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
    onTalk: () -> Unit
) {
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
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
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

            Box(
                modifier = Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val wall = when(room) {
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
                    if(room == PetRoom.PARQUE) {
                        drawRect(Color(0xFFB9E2AC),Offset(0f,h*.65f),Size(w,h*.35f))
                        furniture(Color(0xFFB58B6C),.12f,.31f,.045f,.42f)
                        drawCircle(Color(0xFF8DCB9E),w*.13f,Offset(w*.14f,h*.29f))
                        drawCircle(Color(0xFFFFD78A),w*.065f,Offset(w*.83f,h*.15f))
                    } else {
                        furniture(Color.White,.08f,.09f,.29f,.34f)
                        furniture(Color(0xFFBFE3F6),.095f,.11f,.26f,.30f)
                        drawLine(Color.White,Offset(w*.225f,h*.11f),Offset(w*.225f,h*.41f),w*.012f)
                        drawLine(Color.White,Offset(w*.095f,h*.26f),Offset(w*.355f,h*.26f),w*.012f)
                        when(room) {
                            PetRoom.ESCUELA -> {
                                furniture(Color(0xFF699C8A),.55f,.10f,.36f,.29f)
                                furniture(Color(0xFFC59C83),.65f,.54f,.27f,.20f)
                            }
                            PetRoom.GIMNASIO -> {
                                furniture(Color(0xFF8C8AC4),.65f,.58f,.27f,.09f)
                                drawCircle(Color(0xFF6750C9),w*.045f,Offset(w*.67f,h*.62f))
                                drawCircle(Color(0xFF6750C9),w*.045f,Offset(w*.90f,h*.62f))
                            }
                            PetRoom.SALA_JUEGOS, PetRoom.TIENDA -> {
                                furniture(Color(0xFFC6A9E4),.65f,.12f,.27f,.55f)
                                repeat(3) { i -> furniture(Color(0xFFFFD59E),.69f,.17f+i*.16f,.18f,.09f) }
                            }
                            else -> {
                                furniture(Color(0xFFC4A7DB),.62f,.45f,.31f,.27f)
                                furniture(Color(0xFFFFF7E8),.64f,.48f,.27f,.12f)
                                furniture(Color(0xFFB6D9CF),.64f,.59f,.27f,.11f)
                            }
                        }
                    }
                }
                PetAvatarView(pet = pet, size = 152.dp, modifier = Modifier.padding(bottom = 12.dp))
            }
            Text("Toca a ${pet.name} para darle mimos", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)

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
                            imageVector = Icons.Rounded.AutoAwesome,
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
                LinearProgressIndicator(
                    progress = { evoProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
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

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onCare("feed_free", null) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pet_feed_free_button")
                ) {
                    Icon(Icons.Rounded.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Comida gratis")
                }
                OutlinedButton(
                    onClick = { onCare("bathe", null) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pet_bathe_button")
                ) {
                    Icon(Icons.Rounded.Shower, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bañar")
                }
            }

            OutlinedButton(
                onClick = { onCare("sleep", null) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pet_sleep_button")
            ) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (pet.houseExpanded) "Dormir en el Mirador (+40 Energía)" else "Acostar a dormir (+28 Energía)")
            }

            if (foodInventory.isNotEmpty()) {
                Text("Alimentos en tu despensa", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                                onClick = { onCare("feed_item", item) },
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
                    shape = RoundedCornerShape(14.dp),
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
                shape = RoundedCornerShape(16.dp),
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
                    shape = RoundedCornerShape(14.dp),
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
    eduCoins: Long,
    inventory: List<InventoryItem>,
    selectedCategory: ShopCategory?,
    onSelectCategory: (ShopCategory?) -> Unit,
    onBuy: (ShopItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MentiCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tienda EduCoins", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "Gana EduCoins aprendiendo de verdad. Sin dinero real, sin cajas aleatorias y sin comprar calificaciones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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

        val filtered = if (selectedCategory == null) {
            ShopCatalog.items
        } else {
            ShopCatalog.items.filter { it.category == selectedCategory }
        }

        filtered.forEach { item ->
            val owned = inventory.firstOrNull { it.catalogId == item.catalogId }
            val alreadyOwnedPermanent = !item.consumable && (owned?.quantity ?: 0L) > 0L
            val canAfford = eduCoins >= item.price

            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(item.effectSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Button(
                        onClick = { onBuy(item) },
                        enabled = canAfford && !alreadyOwnedPermanent,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("shop_buy_${item.catalogId}")
                    ) {
                        Text(
                            text = if (alreadyOwnedPermanent) "Tuyo" else "${item.price}",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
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
    onEquip: (InventoryItem) -> Unit
) {
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Habitación y colección", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = "Personaliza la apariencia de ${pet.name} y equipa objetos comprados con tus EduCoins.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val equippables = inventory.filter {
                it.category in listOf(ShopCategory.SKIN.key, ShopCategory.ROPA.key, ShopCategory.DECORACION.key) && it.quantity > 0L
            }
            if (equippables.isEmpty()) {
                Text(
                    text = "Aún no tienes skins, ropa ni decoración. Visita la Tienda para desbloquearlos estudiando.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                equippables.forEach { item ->
                    val equippedNow = pet.equippedSkin == item.catalogId ||
                        pet.equippedOutfit == item.catalogId ||
                        pet.equippedDecor == item.catalogId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (equippedNow) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = if (equippedNow) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(item.category.uppercase(), style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { onEquip(item) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (equippedNow) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Equipado")
                                } else {
                                    Text("Equipar")
                                }
                            }
                        }
                    }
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
