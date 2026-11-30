package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.VirtualPet

/** Uses the student's actual companion and the device narration, not a second mascot. */
@Composable
internal fun MochiTeacherScene(
    pet: VirtualPet?,
    message: String,
    heading: String = "Mochi te acompaña",
    modifier: Modifier = Modifier,
    positive: Boolean? = null,
    narrate: Boolean = false
) {
    Row(modifier.fillMaxWidth().testTag("mochi_teacher_scene"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
            PetAvatarView(pet = pet, size = 92.dp, animateFloat = false,
                previewEmoteId = when (positive) {
                    true -> "v2_emote_22"
                    false -> "v2_emote_01"
                    null -> null
                })
            if (positive == true) KianiCelebration(1, Modifier.matchParentSize())
        }
        Surface(shape = MaterialTheme.shapes.large,
            color = when (positive) {
                true -> MaterialTheme.colorScheme.tertiaryContainer
                false -> MaterialTheme.colorScheme.errorContainer
                null -> MaterialTheme.colorScheme.secondaryContainer
            }, modifier = Modifier.weight(1f)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(pet?.name?.takeIf { it.isNotBlank() } ?: "Mochi",
                    style = MaterialTheme.typography.labelLarge)
                Text(heading, style = MaterialTheme.typography.titleMedium)
                Text(message, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    if (narrate) NarrationControl(text = message, label = "Escuchar a Mochi")
}
