package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.preferences.GuestFarm
import com.example.data.preferences.GuestProgress
import com.example.data.model.VirtualPet

/** Offline fallback for phones that cannot run 3D. No separate wallet or game file. */
@Composable
internal fun GuestFarmSection(progress: GuestProgress, pet: VirtualPet, onChange: ((GuestProgress) -> GuestProgress) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var crop by rememberSaveable { mutableIntStateOf(0) }
    var confirmation by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    var replay by remember { mutableIntStateOf(0) }
    val farm = progress.farm
    ElevatedCard(onClick = { open = true }, modifier = Modifier.fillMaxWidth().testTag("guest_farm_open")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Granja Mochi", style = MaterialTheme.typography.titleLarge)
            Text("Versión ligera · siembra, riega y cosecha sin internet")
            Text("Misión: ${farm.harvested.coerceAtMost(5)}/5 cosechas · ${farm.kinds.size.coerceAtMost(3)}/3 variedades")
        }
    }
    if (open) Dialog(onDismissRequest = { open = false; confirmation = null }) {
        Surface(shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Granja Mochi", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = { open = false }) { Text("Salir") }
                }
                Text("Día ${farm.day} · Agua ${farm.water}/24")
                Text("${farm.credits} créditos agrícolas · ${progress.koins} Koins")
                Text("Cosecha sostenible: 5 cosechas, 3 variedades y recuperar suelo con fríjol.")
                Text("${farm.harvested.coerceAtMost(5)}/5 · ${farm.kinds.size.coerceAtMost(3)}/3 · Suelo: ${if (farm.restoredSoil) "recuperado" else "pendiente"}")
                for (row in 0..1) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (column in 0..2) {
                        val index = row * 3 + column
                        val plot = farm.plots[index]
                        val planted = GuestFarm.CROPS.getOrNull(plot.crop)
                        FilterChip(selected = selected == index, onClick = { selected = index },
                            label = { Column { Text(planted?.title ?: "Tierra"); Text(if (planted == null) "Suelo ${plot.soil}" else "${plot.growth}/${planted.days} ${if (plot.wet) "💧" else ""}", style = MaterialTheme.typography.labelSmall) } },
                            modifier = Modifier.weight(1f).testTag("guest_farm_plot_$index"))
                    }
                }
                val plot = farm.plots[selected]
                val seed = GuestFarm.CROPS[crop]
                val planted = GuestFarm.CROPS.getOrNull(plot.crop)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${seed.title} · ${seed.seed} créditos", modifier = Modifier.weight(1f))
                    TextButton(onClick = { crop = (crop + 1) % GuestFarm.CROPS.size }) { Text("Cambiar") }
                }
                Button(onClick = { onChange { it.copy(farm = it.farm.plant(selected, crop)) } },
                    enabled = planted == null && farm.credits >= seed.seed && plot.soil >= seed.nutrients, modifier = Modifier.fillMaxWidth()) { Text("Sembrar") }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onChange { it.copy(farm = it.farm.irrigate(selected)) } }, enabled = planted != null && !plot.wet && plot.growth < planted.days && farm.water >= planted.water, modifier = Modifier.weight(1f)) { Text("Regar") }
                    Button(onClick = { onChange { it.copy(farm = it.farm.harvest(selected)) } }, enabled = planted != null && plot.growth >= planted.days, modifier = Modifier.weight(1f)) { Text("Cosechar") }
                }
                Button(onClick = { onChange { it.copy(farm = it.farm.nextDay()) } }, enabled = farm.day < 999, modifier = Modifier.fillMaxWidth()) { Text("Avanzar un día gratis") }
                OutlinedButton(onClick = { confirmation = Triple("growth", farm.revision, selected) },
                    enabled = farm.canGrow(selected) && progress.koins >= GuestFarm.GROWTH_PRICE, modifier = Modifier.fillMaxWidth().testTag("guest_farm_growth")) { Text("Crecimiento +1 · 15 Koins") }
                OutlinedButton(onClick = { confirmation = Triple("water", farm.revision, selected) },
                    enabled = farm.water < 24 && progress.koins >= GuestFarm.WATER_PRICE, modifier = Modifier.fillMaxWidth().testTag("guest_farm_water")) { Text("Agua +8 · 10 Koins") }
                Text("Los aceleradores son opcionales. No afectan notas ni dinero real.", style = MaterialTheme.typography.bodySmall)
                if (farm.missionComplete) {
                    PetAvatarView(pet = pet, size = 100.dp, animateFloat = true,
                        previewEmoteId = if (replay > 0) "farm_harvest_dance_v1" else null, previewReplay = replay,
                        modifier = Modifier.align(Alignment.CenterHorizontally))
                    Button(onClick = { replay++ }, modifier = Modifier.fillMaxWidth()) { Text("Reproducir baile de la cosecha") }
                } else Text("Premio: baile de la cosecha de Mochi · bloqueado")
            }
        }
    }
    confirmation?.let { (kind, revision, target) ->
        AlertDialog(onDismissRequest = { confirmation = null },
            title = { Text(if (kind == "growth") "¿Acelerar el cultivo?" else "¿Recargar agua?") },
            text = { Text(if (kind == "growth") "15 Koins locales por una etapa de crecimiento en la parcela regada." else "10 Koins locales por hasta 8 unidades de agua.") },
            confirmButton = { TextButton(onClick = {
                confirmation = null
                onChange { if (kind == "growth") it.buyFarmGrowth(target, revision) else it.buyFarmWater(revision) }
            }) { Text("Confirmar") } },
            dismissButton = { TextButton(onClick = { confirmation = null }) { Text("Cancelar") } })
    }
}
