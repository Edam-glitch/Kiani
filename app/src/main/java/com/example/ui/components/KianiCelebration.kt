package com.example.ui.components

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import nl.dionsegijn.konfetti.core.models.Size
import java.util.concurrent.TimeUnit

/** Finite feedback for a meaningful milestone, never a random reward or a flashing loop. */
@Composable
internal fun KianiCelebration(event: Int, modifier: Modifier = Modifier, large: Boolean = false) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    if (event <= 0 || !lifecycleState.isAtLeast(Lifecycle.State.RESUMED)) return
    if (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) return
    val scheme = MaterialTheme.colorScheme
    val colors = listOf(scheme.primary.toArgb(), scheme.tertiary.toArgb(), scheme.secondary.toArgb())
    val parties = remember(event, colors, large) {
        listOf(Party(
            speed = 5f, maxSpeed = if (large) 18f else 9f,
            spread = 360, damping = .92f,
            size = listOf(Size.SMALL),
            colors = colors,
            position = Position.Relative(.5, .48),
            timeToLive = if (large) 900L else 450L,
            emitter = Emitter(180, TimeUnit.MILLISECONDS).max(if (large) 24 else 8)
        ))
    }
    key(event) { KonfettiView(modifier = modifier, parties = parties) }
}
