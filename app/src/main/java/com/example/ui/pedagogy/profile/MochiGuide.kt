package com.example.ui.pedagogy.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.data.model.PetStage
import com.example.data.model.VirtualPet
import com.example.ui.components.PetAvatarView
import com.example.ui.components.rememberLightweightGraphics

internal enum class Guide(val clip: String, val still: Float) {
    WELCOME("v2_emote_01", .32f),
    CURIOUS("v2_emote_02", .41f),
    THINKING("v2_emote_19", .37f),
    ENCOURAGE("v2_emote_01", .58f),
    CELEBRATE("v2_emote_17", .49f),
    SUPPORT("v2_emote_04", .45f),
    REST("v2_emote_19", .64f)
}

// Static illustration of the guide, never the learner's pet or a change to hatch state.
@Composable
internal fun Companion(guide: Guide, reduced: Boolean, hero: Boolean = false) {
    val sample = remember { VirtualPet(name = "Mochi", stage = PetStage.BEBE.key) }
    val still = reduced || rememberLightweightGraphics() || !hero
    val size = if (hero) 148.dp else 64.dp
    Box(Modifier.size(size).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        if (hero) {
            Box(Modifier.fillMaxSize(.9f).background(MaterialTheme.colorScheme.surface, CircleShape))
            Icon(Icons.Rounded.AutoAwesome, null, Modifier.align(Alignment.TopEnd).size(30.dp),
                tint = MaterialTheme.colorScheme.primary)
        }
        PetAvatarView(pet = sample, size = size, animateFloat = !still,
            previewEmoteId = guide.clip, previewScrub = if (still) guide.still else null)
    }
}

@Composable
internal fun Speech(guide: Guide, message: String, reduced: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Companion(guide, reduced)
        Surface(Modifier.weight(1f), shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Mochi", style = MaterialTheme.typography.labelLarge)
                Text(message, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
