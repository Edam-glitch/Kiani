package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.VirtualPet
import com.example.data.preferences.LocalArcadeAchievements
import com.example.data.preferences.LocalProfileScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Real earned emote, distinct from debug-only animation previews. */
@Composable
internal fun MochiGoalEmote(pet: VirtualPet, profileId: String, guest: Boolean, starDanceUnlocked: Boolean = false) {
    val context = LocalContext.current.applicationContext
    val identity = remember(profileId,guest) {
        if (guest) LocalProfileScope.Guest
        else profileId.takeIf { it.isNotBlank() }?.let { LocalProfileScope.Google(it) }
    } ?: return
    val store = remember(context,identity) { LocalArcadeAchievements(context,identity) }
    var earned by remember(store) { mutableStateOf<Set<String>?>(null) }
    var failed by remember(store) { mutableStateOf(false) }
    var reload by remember(store) { mutableIntStateOf(0) }
    var replay by remember(store) { mutableIntStateOf(0) }
    var starReplay by remember(store) { mutableIntStateOf(0) }
    LaunchedEffect(store,reload) {
        val result = withContext(Dispatchers.IO) { store.load() }
        earned = result.getOrNull()
        failed = result.isFailure
    }
    val goals = earned
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp),verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Emotes de tus metas",style = MaterialTheme.typography.titleLarge)
            if (failed) {
                Text("No pudimos consultar tus logros. Se conserva tu progreso.")
                TextButton(onClick = { reload++ }) { Text("Reintentar") }
            } else if (goals == null) {
                Text("Consultando tus logros…")
            } else if (MochiArcade.championUnlocked(goals)) {
                Text("Salto de campeón · desbloqueado")
                PetAvatarView(pet = pet,size = 112.dp,animateFloat = false,
                    previewEmoteId = if (replay > 0) "v2_emote_17" else null,previewReplay = replay)
                Button(onClick = { replay++; MochiAudio.play(context, "reward") },modifier = Modifier.testTag("goal_emote_play")) {
                    Text("Reproducir emote")
                }
            } else {
                Text("Salto de campeón · supera los cinco juegos del arcade.")
                LinearProgressIndicator(progress = { goals.size / LocalArcadeAchievements.GOALS.size.toFloat() },
                    modifier = Modifier.fillMaxWidth())
                Text("${goals.size} de ${LocalArcadeAchievements.GOALS.size} juegos superados")
            }
            HorizontalDivider()
            if (starDanceUnlocked) {
                Text("Baile Estelar · adquirido")
                PetAvatarView(pet = pet,size = 112.dp,animateFloat = false,
                    previewEmoteId = if (starReplay > 0) "v2_emote_30" else null,previewReplay = starReplay)
                Button(onClick = { starReplay++; MochiAudio.play(context, "gift") },modifier = Modifier.testTag("star_emote_play")) {
                    Text("Reproducir Baile Estelar")
                }
            } else {
                Text("Baile Estelar · disponible en la tienda con Koins",style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
