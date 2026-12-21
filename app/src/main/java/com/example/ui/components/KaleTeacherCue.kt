package com.example.ui.components

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.data.model.VirtualPet
import com.example.domain.pedagogy.MathAnswer
import com.example.ui.pedagogy.profile.Guide
import com.example.ui.pedagogy.profile.canAnimate

/** Local teacher cues, never a pet inventory, economy or student diagnosis. */
internal enum class KaleTeacherCue(val guide: Guide, val message: String) {
    WELCOME(Guide.WELCOME, "Elige cómo quieres empezar. Puedes cambiar de método."),
    THINK(Guide.THINKING, "Tómate tu tiempo. Comprueba cuando estés listo."),
    CORRECT(Guide.CELEBRATE, "Bien hecho. Revisa la explicación para consolidar la idea."),
    SUPPORT(Guide.SUPPORT, "Equivocarse es parte de aprender. Revisa el ejemplo."),
    PAUSED(Guide.REST, "Descansa lo que necesites; puedes retomar esta práctica."),
    FINISHED(Guide.REST, "Puedes volver a practicar o descansar. Buen trabajo.")
}

internal fun kaleTeacherCue(stage: Int, maxStage: Int, result: MathAnswer?, paused: Boolean): KaleTeacherCue = when {
    stage > maxStage -> KaleTeacherCue.FINISHED
    paused -> KaleTeacherCue.PAUSED
    stage == 0 -> KaleTeacherCue.WELCOME
    result == MathAnswer.CORRECT -> KaleTeacherCue.CORRECT
    result == MathAnswer.INCORRECT -> KaleTeacherCue.SUPPORT
    else -> KaleTeacherCue.THINK
}

/** Reuse the diagnostic guide's original keyed clips with the real companion.
 * A question stays still; celebration is non-compulsive and respects device motion. */
@Composable
internal fun KaleTeacherAvatar(pet: VirtualPet?, cue: KaleTeacherCue, revision: Int) {
    val systemMotion = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()
    val lightweight = rememberLightweightGraphics()
    val animate = cue != KaleTeacherCue.PAUSED && cue.guide.canAnimate(
        reduced = !systemMotion, lightweight = lightweight, systemMotion = systemMotion
    )
    PetAvatarView(
        pet = pet, size = 56.dp, animateFloat = animate,
        modifier = Modifier.clearAndSetSemantics { },
        previewEmoteId = cue.guide.clip, previewReplay = revision,
        previewScrub = if (animate) null else cue.guide.still
    )
}
