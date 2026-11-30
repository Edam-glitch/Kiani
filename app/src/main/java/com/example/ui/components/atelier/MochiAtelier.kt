package com.example.ui.components.atelier

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.InventoryItem
import com.example.data.model.PetStage
import com.example.data.model.ShopItem
import com.example.data.model.VirtualPet
import com.example.ui.components.LocalEquippedMochiHair
import com.example.ui.components.MochiAudio
import com.example.ui.components.PetAvatarView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val palette = darkColorScheme(
    background = Color(0xFF17172B), surface = Color(0xFF22233C),
    onSurface = Color(0xFFFCF1E5), surfaceVariant = Color(0xFF333451),
    onSurfaceVariant = Color(0xFFE1DCF2), primary = Color(0xFFF2C787),
    onPrimary = Color(0xFF362640), secondaryContainer = Color(0xFF3E635D),
)

@Composable
internal fun MochiAtelier(
    pet: VirtualPet, profileId: String, balance: Long,
    official: List<ShopItem>, inventory: List<InventoryItem>,
    onBuy: (ShopItem) -> Unit, onEquip: (InventoryItem) -> Unit, onClose: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val store = remember(context, profileId) { AtelierLooksStore(context, profileId) }
    val scope = rememberCoroutineScope()
    val currentHair = LocalEquippedMochiHair.current?.takeIf { it.first == pet.userId }?.second
    val officialById = remember(official) { official.filterNot { it.consumable }.associateBy { it.catalogId } }
    val owned = remember(inventory, profileId) {
        inventory.filter { it.userId == profileId && it.quantity > 0 }.associateBy { it.catalogId }
    }
    var catalog by remember { mutableStateOf<AtelierCatalog?>(null) }
    var looks by remember { mutableStateOf<List<AtelierLook>>(emptyList()) }
    var draft by remember { mutableStateOf(AtelierLook()) }
    var initialized by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var saveDialog by rememberSaveable { mutableStateOf(false) }
    var lookPicker by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var slot by rememberSaveable { mutableStateOf<AtelierSlot?>(null) }
    var collectionId by rememberSaveable { mutableStateOf<String?>(null) }
    var ownedOnly by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableStateOf(AtelierSort.RELEVANCE) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmingId by rememberSaveable { mutableStateOf<String?>(null) }
    var replay by remember { mutableIntStateOf(0) }
    val scene = catalog

    fun equippedLook(source: AtelierCatalog): AtelierLook {
        val candidates = listOfNotNull(pet.equippedSkin, pet.equippedOutfit, pet.equippedAccessory, currentHair)
        return candidates.mapNotNull(source.byId::get).fold(AtelierLook()) { look, item -> look.tryOn(item) }
    }

    LaunchedEffect(official, store) {
        val loaded = withContext(Dispatchers.IO) { atelierAttempt { readAtelierCatalog(context, official) } }.getOrNull()
        catalog = loaded
        if (loaded != null) {
            val persisted = withContext(Dispatchers.IO) { atelierAttempt { store.read(loaded) } }
            looks = persisted.getOrDefault(emptyList())
            if (persisted.isFailure) feedback = "No se pudieron abrir los conjuntos guardados."
            if (!initialized) draft = equippedLook(loaded)
        } else feedback = "No se pudo abrir el catálogo local."
        initialized = true
    }

    fun persist(newLooks: List<AtelierLook>) {
        if (working || scene == null) return
        working = true
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { atelierAttempt { store.write(newLooks, scene) } }
                if (result.isSuccess) {
                    looks = newLooks
                    feedback = "Conjuntos guardados en este dispositivo."
                    MochiAudio.play(context, "gift")
                } else feedback = "No se pudieron guardar los conjuntos."
            } finally { working = false }
        }
    }

    fun tryOn(item: AtelierItem) {
        draft = draft.tryOn(item)
        if (item.slot == AtelierSlot.EMOTE) replay++
        MochiAudio.play(context, "pet")
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        MaterialTheme(colorScheme = palette) {
            Surface(modifier = Modifier.fillMaxSize().testTag("mochi_atelier"), color = palette.background) {
                BoxWithConstraints(Modifier.safeDrawingPadding()) {
                    val compact = maxHeight < 500.dp
                    Column {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onClose) { Text("Cerrar") }
                            Column(Modifier.weight(1f)) {
                                Text("Atelier Mochi", style = MaterialTheme.typography.headlineSmall,
                                    fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                                Text("$balance Koins", color = palette.primary, style = MaterialTheme.typography.labelLarge)
                            }
                            TextButton(onClick = { lookPicker = true }, enabled = scene != null) { Text("Conjuntos") }
                        }
                        if (scene == null) {
                            if (!initialized) LinearProgressIndicator(Modifier.fillMaxWidth())
                            else Text(feedback.orEmpty(), Modifier.padding(24.dp))
                        } else {
                            AtelierStage(pet, draft, replay, animate = true, large = !compact)
                            val filtered = remember(scene, query, slot, collectionId, owned.keys, ownedOnly, sort) {
                                scene.search(query, slot, scene.collections.firstOrNull { it.id == collectionId },
                                    owned.keys, ownedOnly, sort)
                            }
                            LazyVerticalGrid(GridCells.Adaptive(144.dp), Modifier.weight(1f).testTag("atelier_grid"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            TextButton(onClick = { draft = equippedLook(scene) }) { Text("Aspecto actual") }
                                            TextButton(onClick = { saveDialog = true }, enabled = draft.layers.isNotEmpty() && !working) {
                                                Text("Guardar conjunto")
                                            }
                                        }
                                        if (draft.layers.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            draft.layers.entries.sortedBy { it.key.ordinal }.forEach { (layer, id) ->
                                                InputChip(selected = true, onClick = { draft = draft.remove(layer) },
                                                    label = { Text("Quitar ${scene.byId[id]?.name.orEmpty()}") })
                                            }
                                        }
                                        OutlinedTextField(value = query, onValueChange = { query = it.take(64) },
                                            label = { Text("Buscar prendas, estilos y accesorios") }, singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("atelier_search"))
                                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            FilterChip(ownedOnly, { ownedOnly = !ownedOnly }, label = { Text("Adquiridos") })
                                            FilterChip(sort == AtelierSort.NAME, {
                                                sort = if (sort == AtelierSort.NAME) AtelierSort.RELEVANCE else AtelierSort.NAME
                                            }, label = { Text("Nombre A–Z") })
                                        }
                                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            FilterChip(slot == null, { slot = null }, label = { Text("Todas las capas") })
                                            AtelierSlot.entries.forEach { layer ->
                                                FilterChip(slot == layer, { slot = layer }, label = { Text(layer.label) })
                                            }
                                        }
                                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            FilterChip(collectionId == null, { collectionId = null }, label = { Text("Todas las colecciones") })
                                            scene.collections.forEach { collection ->
                                                FilterChip(collectionId == collection.id, { collectionId = collection.id },
                                                    label = { Text(collection.name) })
                                            }
                                        }
                                        Text("${filtered.size} diseños", color = palette.primary, fontWeight = FontWeight.SemiBold)
                                        feedback?.let { Text(it, color = palette.primary) }
                                        if (filtered.isEmpty()) Text("No hay resultados con estos filtros.")
                                    }
                                }
                                items(filtered, key = { it.id }) { item ->
                                    val itemLook = remember(item) { AtelierLook().tryOn(item) }
                                    Surface(shape = RoundedCornerShape(15.dp),
                                        color = if (draft.layers[item.slot] == item.id) Color(0xFF35554F) else palette.surface) {
                                        Column(Modifier.padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(Modifier.fillMaxWidth().height(95.dp)
                                                .clickable(role = Role.Button, onClickLabel = "Probar ${item.name}") { tryOn(item) },
                                                contentAlignment = Alignment.Center) {
                                                if (item.slot == AtelierSlot.ROOM) AtelierFurniture(item.id, Modifier.size(94.dp))
                                                else PetAvatarView(
                                                    pet = itemLook.preview(pet), size = 90.dp, animateFloat = false,
                                                    previewHairId = itemLook.layers[AtelierSlot.HAIR].orEmpty(),
                                                    previewAccessories = itemLook.accessories(),
                                                    previewEmoteId = itemLook.layers[AtelierSlot.EMOTE],
                                                    previewScrub = .38f.takeIf { item.slot == AtelierSlot.EMOTE },
                                                )
                                            }
                                            Text(item.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                            Text(atelierLabel(item, owned, officialById), style = MaterialTheme.typography.labelSmall,
                                                color = palette.onSurfaceVariant)
                                            TextButton(onClick = { detailId = item.id }, modifier = Modifier.testTag("atelier_item_${item.id}")) { Text("Detalles") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                val detail = scene?.byId?.get(detailId)
                if (detail != null) {
                    val sale = officialById[detail.id]
                    val available = sale?.takeIf { it.price > 0 && it.catalogId !in owned }
                    AlertDialog(onDismissRequest = { detailId = null }, title = { Text(detail.name) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AtelierStage(pet, draft.tryOn(detail), replay, animate = false, large = false)
                                Text(atelierLabel(detail, owned, officialById), color = palette.primary)
                                Text(sale?.description ?: "Diseño local de ${detail.slot.label.lowercase()} para probar y combinar.")
                                owned[detail.id]?.let { item ->
                                    OutlinedButton(onClick = { onEquip(item); feedback = "${detail.name}: equipamiento solicitado."; detailId = null }) {
                                        Text("Equipar en Kiani")
                                    }
                                }
                                if (available != null) OutlinedButton(onClick = { confirmingId = available.catalogId; detailId = null }) {
                                    Text("Comprar · ${available.price} Koins")
                                }
                            }
                        },
                        dismissButton = { TextButton(onClick = { detailId = null }) { Text("Cerrar") } },
                        confirmButton = { Button(onClick = { tryOn(detail); detailId = null }) { Text("Probar diseño") } })
                }
                val pending = officialById[confirmingId]?.takeIf { it.price > 0 && it.catalogId !in owned }
                if (pending != null) AlertDialog(onDismissRequest = { confirmingId = null },
                    title = { Text("Confirmar compra") },
                    text = { Text("${pending.name} cuesta ${pending.price} Koins. Saldo disponible: $balance Koins.") },
                    dismissButton = { TextButton(onClick = { confirmingId = null }) { Text("Cancelar") } },
                    confirmButton = {
                        Button(enabled = balance >= pending.price, onClick = {
                            onBuy(pending)
                            confirmingId = null
                        }) { Text("Confirmar") }
                    })
                if (saveDialog && scene != null) AlertDialog(onDismissRequest = { saveDialog = false },
                    title = { Text("Guardar conjunto") },
                    text = { Text(if (looks.size >= AtelierLooksStore.LIMIT) "El vestidor tiene 8 conjuntos. Retira uno para guardar este." else "Guarda esta combinación local. Puedes recuperarla desde Conjuntos.") },
                    dismissButton = { TextButton(onClick = { saveDialog = false }) { Text("Cancelar") } },
                    confirmButton = { Button(enabled = looks.size < AtelierLooksStore.LIMIT && !working, onClick = {
                        if (draft !in looks) persist(looks + draft)
                        saveDialog = false
                    }) { Text("Guardar") } })
                if (lookPicker && scene != null) AlertDialog(
                    onDismissRequest = { lookPicker = false }, title = { Text("Conjuntos guardados") },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            if (looks.isEmpty()) Text("Todavía no tienes conjuntos.")
                            looks.forEachIndexed { index, look ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { draft = look; replay++; lookPicker = false }, modifier = Modifier.weight(1f)) {
                                        Text("Conjunto ${index + 1} · ${look.layers.size} capas")
                                    }
                                    TextButton(enabled = !working, onClick = { persist(looks.filterIndexed { i, _ -> i != index }) }) { Text("Retirar") }
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { lookPicker = false }) { Text("Volver") } })
            }
        }
    }
}

private fun atelierLabel(item: AtelierItem, owned: Map<String, InventoryItem>, official: Map<String, ShopItem>) = when {
    item.id in owned -> "Adquirido"
    item.id in official && official.getValue(item.id).price > 0 -> "${official.getValue(item.id).price} Koins"
    item.id in official -> official.getValue(item.id).effectSummary
    else -> "Solo en el taller"
}

@Composable
internal fun AtelierStage(pet: VirtualPet, look: AtelierLook, replay: Int, animate: Boolean, large: Boolean = true) {
    val brush = remember { Brush.verticalGradient(0f to Color(0xFF414874), .72f to Color(0xFF373451), .73f to Color(0xFF292739), 1f to Color(0xFF211F32)) }
    Box(Modifier.fillMaxWidth().height(if (large) 212.dp else 160.dp).clip(RoundedCornerShape(18.dp)).background(brush),
        contentAlignment = Alignment.Center) {
        look.layers[AtelierSlot.ROOM]?.let { AtelierFurniture(it, Modifier.align(Alignment.BottomEnd).padding(12.dp).size(118.dp)) }
        PetAvatarView(pet = look.preview(pet), size = if (large) 166.dp else 132.dp,
            animateFloat = animate, previewHairId = look.layers[AtelierSlot.HAIR].orEmpty(),
            previewAccessories = look.accessories(), previewReplay = replay,
            previewEmoteId = look.layers[AtelierSlot.EMOTE],
            previewScrub = .38f.takeIf { !animate && AtelierSlot.EMOTE in look.layers })
        Text("Estudio de prueba", Modifier.align(Alignment.TopStart).padding(12.dp),
            color = palette.primary, style = MaterialTheme.typography.labelMedium)
    }
}

private fun AtelierLook.accessories() = AtelierLook.accessorySlots.mapNotNull(layers::get)
private fun AtelierLook.preview(pet: VirtualPet) = pet.copy(
    stage = if (pet.petStage == PetStage.HUEVO) PetStage.BEBE.key else pet.stage,
    equippedSkin = layers[AtelierSlot.BODY] ?: "skin_default", equippedOutfit = layers[AtelierSlot.GARMENT].orEmpty(),
    equippedAccessory = "",
)

private inline fun <T> atelierAttempt(block: () -> T): Result<T> =
    try { Result.success(block()) } catch (cancel: CancellationException) { throw cancel } catch (error: Exception) { Result.failure(error) }
