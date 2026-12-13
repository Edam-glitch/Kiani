package com.example.ui.pedagogy.profile

import android.animation.ValueAnimator
import android.os.Build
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

// Play the existing clip once at a transition. Keep every assessment prompt still.
internal fun Guide.canAnimate(reduced: Boolean, lightweight: Boolean, systemMotion: Boolean): Boolean =
    !reduced && !lightweight && systemMotion && (this == Guide.WELCOME || this == Guide.REST || this == Guide.CELEBRATE)
@Composable
internal fun Companion(guide: Guide, reduced: Boolean, hero: Boolean = false) {
    val sample = remember { VirtualPet(name = "Mochi", stage = PetStage.BEBE.key) }
    val enabled = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()
    val still = !guide.canAnimate(reduced, rememberLightweightGraphics(), enabled)
    val size = if (hero) 148.dp else 64.dp
    Box(Modifier.size(size).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        if (hero) {
            Box(Modifier.fillMaxSize(.9f).background(MaterialTheme.colorScheme.surface, CircleShape))
            Icon(Icons.Rounded.AutoAwesome, null, Modifier.align(Alignment.TopEnd).size(30.dp),
                tint = MaterialTheme.colorScheme.primary)
        }
        PetAvatarView(pet = sample, size = size, animateFloat = !still,
            previewEmoteId = guide.clip, previewSpeed = if (guide == Guide.REST) .8f else 1f,
            previewScrub = if (still) guide.still else null)
    }
}

@Composable
internal fun Speech(guide: Guide, message: String, reduced: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // Leave room for the message when type is large on a narrow device.
        val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
        if (scale < 1.5f) Companion(guide, reduced)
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
