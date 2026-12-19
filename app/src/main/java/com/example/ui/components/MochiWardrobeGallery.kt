package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.VirtualPet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class WardrobeDraft(val id: String, val category: String, val name: String)

/** Preview only: no price, purchase, inventory, or equip operations. */
@Composable
internal fun MochiWardrobeGallery(pet: VirtualPet) {
    var expanded by rememberSaveable(pet.userId) { mutableStateOf(false) }
    var category by rememberSaveable(pet.userId) { mutableStateOf("skin") }
    var page by rememberSaveable(pet.userId) { mutableStateOf(0) }
    var selectedId by rememberSaveable(pet.userId) { mutableStateOf<String?>(null) }
    var items by remember { mutableStateOf<List<WardrobeDraft>>(emptyList()) }
    var failed by remember { mutableStateOf(false) }
    val context = LocalContext.current.applicationContext
    val pageSize = KianiPerformancePolicy.wardrobePageSize(rememberLightweightGraphics())
    LaunchedEffect(expanded, context) {
        if (expanded && items.isEmpty()) {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open("mochi/wardrobe_preview.tsv").bufferedReader().useLines { lines ->
                        lines.mapNotNull { line ->
                            val fields = line.split('\t')
                            if (fields.size == 3) WardrobeDraft(fields[0], fields[1], fields[2]) else null
                        }.toList()
                    }
                }
            }
            items = result.getOrDefault(emptyList())
            failed = result.isFailure
        }
    }
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Estudio de estilo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Prueba los diseños en preparación. No se cobran Koins ni se modifica tu inventario.",
                style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Cerrar galería" else "Explorar diseños")
            }
            if (expanded) {
                if (items.isEmpty()) {
                    Text(if (failed) "No pudimos abrir la galería." else "Preparando diseños…")
                } else {
                    val selected = items.firstOrNull { it.id == selectedId && it.category == category }
                    val preview = applyDraft(pet, selected)
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            PetAvatarView(pet = preview, size = 176.dp,
                                animateFloat = false, previewHairId = selected?.takeIf { it.category == "cabello" }?.id)
                            Text(selected?.name ?: "Tu Mochi actual", fontWeight = FontWeight.Bold)
                            Text("Vista previa · no adquirido", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    val categories = listOf("skin" to "Skins", "color" to "Colores", "ropa" to "Ropa",
                        "cabello" to "Cabello", "accesorio" to "Accesorios")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { (key, label) ->
                            FilterChip(selected = category == key,
                                onClick = { category = key; page = 0; selectedId = null },
                                label = { Text(label) })
                        }
                    }
                    val filtered = remember(items, category) { items.filter { it.category == category } }
                    val maxPage = ((filtered.size - 1).coerceAtLeast(0)) / pageSize
                    val visiblePage = page.coerceIn(0,maxPage)
                    for (row in filtered.drop(visiblePage*pageSize).take(pageSize).chunked(3)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (item in row) {
                                Surface(
                                    onClick = { selectedId = item.id },
                                    modifier = Modifier.weight(1f).testTag("draft_${item.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (item.id == selectedId) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(Modifier.padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        PetAvatarView(pet = applyDraft(pet, item), size = 64.dp, animateFloat = false,
                                            previewHairId = item.takeIf { it.category == "cabello" }?.id)
                                        Text(item.name, style = MaterialTheme.typography.labelSmall,
                                            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.height(36.dp))
                                    }
                                }
                            }
                            repeat(3-row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(enabled = visiblePage > 0, onClick = { page = visiblePage-1 }) { Text("Anterior") }
                        Text("${visiblePage+1} / ${maxPage+1}", style = MaterialTheme.typography.labelMedium)
                        TextButton(enabled = visiblePage < maxPage, onClick = { page = visiblePage+1 }) { Text("Siguiente") }
                    }
                    Text("Diseños originales vectoriales en revisión; no disponibles para compra todavía.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private fun applyDraft(pet: VirtualPet, draft: WardrobeDraft?): VirtualPet = when(draft?.category) {
    "color", "skin" -> pet.copy(equippedSkin = draft.id)
    "ropa" -> pet.copy(equippedOutfit = draft.id)
    "accesorio" -> pet.copy(equippedAccessory = draft.id)
    else -> pet
}
