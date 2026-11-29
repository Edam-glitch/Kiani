package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.KianiUiAudio
import com.example.ui.components.AnimatedKoinsCoin
import androidx.compose.ui.unit.dp
import com.example.data.model.ShopCategory
import com.example.data.model.VirtualPet
import com.example.data.preferences.GuestCosmetics
import com.example.data.preferences.GuestProgress
import com.example.ui.components.PetAvatarView

@Composable
internal fun GuestSharedShopPanel(progress: GuestProgress, pet: VirtualPet,
                                  onChange: ((GuestProgress) -> GuestProgress) -> Unit) {
    val audioContext = LocalContext.current
    var confirm by remember { mutableStateOf<String?>(null) }
    Text("Tienda de Kiani", style = MaterialTheme.typography.headlineSmall)
    Text("Ropa, skins, accesorios y paletas de interfaz del catálogo de Google, con los mismos precios. Tus compras anteriores siguen siendo tuyas.")
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.tertiaryContainer) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AnimatedKoinsCoin(Modifier.size(48.dp))
            Text("${progress.koins} Koins disponibles", style = MaterialTheme.typography.titleLarge)
        }
    }
    OutlinedButton(onClick = { onChange { it.copy(equippedOutfit = "") } },
        enabled = progress.equippedOutfit.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Quitar ropa") }
    GuestCosmetics.items.forEach { item ->
        val owned = GuestCosmetics.owns(progress, item.catalogId)
        val palette = item.catalogId == GuestCosmetics.PALETTE_ID
        val equipped = when (item.category) {
            ShopCategory.SKIN -> progress.equippedColor == item.catalogId
            ShopCategory.ROPA -> progress.equippedOutfit == item.catalogId
            ShopCategory.ACCESORIO -> progress.equippedAccessory == item.catalogId
            else -> false
        }
        val preview = when (item.category) {
            ShopCategory.SKIN -> pet.copy(equippedSkin = item.catalogId)
            ShopCategory.ROPA -> pet.copy(equippedOutfit = item.catalogId)
            ShopCategory.ACCESORIO -> pet.copy(equippedAccessory = item.catalogId)
            else -> pet
        }
        Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!palette) PetAvatarView(pet = preview, size = 88.dp, animateFloat = false)
                    Column(Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleMedium)
                        Text(item.description, style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedButton(onClick = {
                    KianiUiAudio.play(audioContext, "select")
                    if (owned) onChange { it.equipSharedCosmetic(item.catalogId) }
                    else confirm = item.catalogId
                }, enabled = !equipped && !(palette && owned) && (owned || progress.koins.toLong() >= item.price),
                    modifier = Modifier.fillMaxWidth().testTag("guest_shared_shop_${item.catalogId}")) {
                    Text(if (palette && owned) "Disponible en Perfil" else if (equipped) "Equipado" else if (owned) "Equipar" else "${item.price} Koins")
                }
            }
        }
    }
    confirm?.let { id ->
        val item = GuestCosmetics.byId(id)
        if (item != null) AlertDialog(onDismissRequest = { confirm = null },
            title = { Text("¿Desbloquear ${item.name}?") },
            text = { Text("Usarás ${item.price} Koins locales. No es dinero real.") },
            confirmButton = { TextButton(onClick = {
                confirm = null
                KianiUiAudio.play(audioContext, "confirm")
                onChange { it.purchaseSharedCosmetic(id) }
            }, enabled = !GuestCosmetics.owns(progress, id) && progress.koins.toLong() >= item.price) { Text("Comprar") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancelar") } })
    }
}
