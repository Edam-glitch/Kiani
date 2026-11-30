package com.example.ui.components.manga

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.manga.PanelRect
import com.example.domain.manga.StudioEffect
import com.example.domain.manga.StudioGeometry
import com.example.domain.manga.StudioMode
import com.example.domain.manga.StudioPanel
import kotlin.math.abs

private val cinematicEasing = CubicBezierEasing(.33f, 0f, .15f, 1f)
private data class Artwork(val page: Int, val bitmap: ImageBitmap, val detected: List<PanelRect>)

@Composable
internal fun StudioArtwork(
    art: StudioArt, chapter: String, panel: StudioPanel, mode: StudioMode, modifier: Modifier,
    paper: Boolean, economy: Boolean, reduced: Boolean, rtl: Boolean,
    onPrevious: (() -> Unit)? = null, onNext: (() -> Unit)? = null, detectedIndex: Int = 0,
) {
    val detect = panel.rect == null
    val current by produceState<Result<Artwork>?>(null, art, chapter, panel.page, economy, detect) {
        val image = art.page(chapter, panel.page, economy)
        value = if (image != null) Result.success(Artwork(panel.page, image.asImageBitmap(), if (detect)
            art.panels(chapter, panel.page, image) else emptyList()))
        else Result.failure(IllegalStateException("Ilustración no disponible"))
    }
    val image = current?.getOrNull()?.takeIf { it.page == panel.page }
    if (image == null) {
        BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
            Text(if (current?.isFailure == true) "Ilustración no disponible" else "Cargando ilustración…")
        }
        return
    }
    val region = panel.rect ?: image.detected.getOrNull(detectedIndex) ?: PanelRect.Full
    val focus = when (mode) {
        StudioMode.GUIDED -> panel.focus ?: region
        StudioMode.VERTICAL -> region
        StudioMode.PAGE -> PanelRect.Full
    }

    BoxWithConstraints(modifier.clipToBounds().semantics { contentDescription = panel.description }) {
        val density = LocalDensity.current
        val vw = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val vh = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val width = image.bitmap.width.toFloat()
        val height = image.bitmap.height.toFloat()
        val pose = StudioGeometry.pose(width, height, vw, vh, focus, if (mode == StudioMode.GUIDED) .045f else 0f)
        val animate = if (mode == StudioMode.GUIDED && !reduced) tween<Float>(850, easing = cinematicEasing) else snap()
        val zoom by animateFloatAsState(pose.scale, animate, label = "Escala de cámara")
        val x by animateFloatAsState(pose.x, animate, label = "Cámara horizontal")
        val y by animateFloatAsState(pose.y, animate, label = "Cámara vertical")
        val left by animateFloatAsState(region.x * width, animate, label = "Máscara izquierda")
        val top by animateFloatAsState(region.y * height, animate, label = "Máscara superior")
        val right by animateFloatAsState((region.x + region.width) * width, animate, label = "Máscara derecha")
        val bottom by animateFloatAsState((region.y + region.height) * height, animate, label = "Máscara inferior")
        val atmosphere = if (mode == StudioMode.GUIDED && !reduced && !economy &&
            panel.effect in setOf(StudioEffect.RAIN, StudioEffect.GLOW)) {
            val transition = rememberInfiniteTransition(label = "Atmósfera")
            transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1700, easing = LinearEasing),
                repeatMode = if (panel.effect == StudioEffect.GLOW) RepeatMode.Reverse else RepeatMode.Restart),
                label = "Ciclo de atmósfera")
        } else null
        var manualZoom by remember(chapter, panel.id, mode) { mutableFloatStateOf(1f) }
        var displacement by remember(chapter, panel.id, mode) { mutableStateOf(Offset.Zero) }
        val previous by rememberUpdatedState(onPrevious)
        val next by rememberUpdatedState(onNext)
        val gestures = if (mode == StudioMode.VERTICAL) Modifier else Modifier.pointerInput(panel.id, rtl) {
            val swipeThreshold = 55.dp.toPx()
            awaitEachGesture {
                val first = awaitFirstDown(requireUnconsumed = false)
                var drag = Offset.Zero
                var handledZoom = false
                do {
                    val event = awaitPointerEvent()
                    val fingers = event.changes.count { it.pressed && it.previousPressed }
                    if (fingers > 1) {
                        handledZoom = true
                        manualZoom = (manualZoom * event.calculateZoom()).coerceIn(1f, 3f)
                        displacement = if (manualZoom <= 1.01f) Offset.Zero else displacement + event.calculatePan()
                        event.changes.forEach { it.consume() }
                    } else {
                        val change = event.changes.first()
                        drag += change.positionChange()
                        if (manualZoom > 1.01f && change.pressed) {
                            displacement += change.positionChange()
                            change.consume()
                            handledZoom = true
                        }
                    }
                    displacement = Offset(displacement.x.coerceIn(-size.width * (manualZoom - 1f), size.width * (manualZoom - 1f)),
                        displacement.y.coerceIn(-size.height * (manualZoom - 1f), size.height * (manualZoom - 1f)))
                } while (event.changes.any { it.pressed })
                if (!handledZoom) {
                    val direction = when {
                        abs(drag.x) > swipeThreshold && abs(drag.x) > abs(drag.y) * 1.5f -> if (drag.x < 0) 1 else -1
                        drag.getDistance() < viewConfiguration.touchSlop -> when {
                            first.position.x < size.width * .28f -> -1
                            first.position.x > size.width * .72f -> 1
                            else -> 0
                        }
                        else -> 0
                    } * if (rtl) -1 else 1
                    if (direction > 0) next?.invoke()
                    if (direction < 0) previous?.invoke()
                }
            }
        }
        Canvas(Modifier.fillMaxSize().then(gestures)) {
            drawRect(if (paper) Color(0xFFEDE3D0) else Color(0xFF100D15))
            val moveX = center.x + (x - center.x) * manualZoom + displacement.x
            val moveY = center.y + (y - center.y) * manualZoom + displacement.y
            withTransform({
                translate(moveX, moveY)
                scale(zoom * manualZoom, zoom * manualZoom, Offset.Zero)
            }) {
                drawImage(image.bitmap)
                if (mode == StudioMode.GUIDED && manualZoom <= 1.01f) {
                    clipRect(left, top, right, bottom, ClipOp.Difference) {
                        drawRect(Color.Black.copy(alpha = .70f), size = Size(width, height))
                    }
                }
            }
            if (mode == StudioMode.GUIDED) {
                when (panel.effect) {
                    StudioEffect.RAIN -> {
                        drawRect(Brush.verticalGradient(listOf(Color(0x172274A8), Color.Transparent)))
                        atmosphere?.value?.let { phase ->
                            repeat(15) { i ->
                                val rainX = size.width * ((i * .618f + phase * .13f) % 1f)
                                val rainY = size.height * ((i * .273f + phase) % 1f)
                                drawLine(Color(0x32D1EFFF), Offset(rainX, rainY), Offset(rainX - 8f, rainY + 19f), 1.3f)
                            }
                        }
                    }
                    StudioEffect.GLOW -> drawRect(Brush.radialGradient(listOf(
                        Color(0xFFFFC476).copy(alpha = .10f + (atmosphere?.value ?: 0f) * .065f), Color.Transparent),
                        center = Offset(size.width * .72f, size.height * .30f), radius = size.minDimension * .60f))
                    StudioEffect.DRIFT, StudioEffect.STILL -> Unit
                }
            }
        }
    }
}
