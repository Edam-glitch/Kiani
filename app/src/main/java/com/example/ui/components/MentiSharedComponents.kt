package com.example.ui.components

import android.content.Context
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Animatable
import kotlin.random.Random
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LearningApproach
import com.example.data.model.MasteryStatus
import com.example.data.model.PetStage
import com.example.data.model.StudentProfile
import com.example.data.model.VirtualPet
import com.example.ui.theme.MentiAmber
import com.example.ui.theme.MentiCoral
import com.example.ui.theme.MentiEmerald
import com.example.ui.theme.MentiIndigo
import com.example.ui.theme.MentiMint
import java.util.Locale

fun triggerOptionalHaptic(context: Context, enabled: Boolean, durationMs: Long = 28L) {
    if (!enabled) return
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator?.vibrate(
                VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        }
    } catch (_: Exception) {
        // Silently ignore devices without vibrator hardware
    }
}

fun shareLearningProfileCard(context: Context, profile: StudentProfile) {
    // Privacy-safe card: NEVER exposes real name, email, age, or personal identifiers!
    val primary = LearningApproach.fromKey(profile.primaryApproach)
    val complementary = profile.secondaryApproaches
        .map { LearningApproach.fromKey(it).shortTitle }
        .joinToString(", ")
        .ifBlank { "En desarrollo" }
    val strengths = profile.strengths.take(3).joinToString("\n• ", prefix = "• ")
    val shareText = buildString {
        appendLine("✨ ¡Descubrí mi perfil de aprendizaje en Kiani!")
        appendLine("🧠 Enfoque predominante actual: ${primary.title}")
        appendLine("🌟 Enfoques complementarios: $complementary")
        if (profile.strengths.isNotEmpty()) {
            appendLine("💪 Fortalezas:")
            appendLine(strengths)
        }
        appendLine("📈 Confianza de evaluación: ${profile.confidencePercent}%")
        appendLine("Mi forma de aprender evoluciona conmigo todos los días.")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Mi perfil de aprendizaje Kiani")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir tarjeta de aprendizaje"))
}

@Composable
fun StatPill(
    icon: ImageVector,
    value: String,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            modifier = modifier
        ) { content() }
    } else {
        Surface(
            shape = CircleShape,
            color = containerColor,
            modifier = modifier
        ) { content() }
    }
}

// The base navigation stays mounted behind lessons; decorative motion need not run there.
internal val LocalKianiMotionVisible = compositionLocalOf { true }

/** Stop ambient animation work when an overlay hides the screen or the app is backgrounded. */
@Composable
internal fun kianiAmbientMotionVisible(): Boolean {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    return LocalKianiMotionVisible.current && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
}

internal val LocalEquippedMochiHair = compositionLocalOf<Pair<String, String>?> { null }

@Composable
fun PetAvatarView(
    pet: VirtualPet?,
    size: Dp = 112.dp,
    animateFloat: Boolean = true,
    modifier: Modifier = Modifier,
    previewHairId: String? = null,
    previewEmoteId: String? = null,
    previewReplay: Int = 0,
    previewScrub: Float? = null,
    previewSpeed: Float = 1f,
    previewRigGuides: Boolean = false,
    sceneAction: String? = null,
    previewAccessories: List<String>? = null,
    onSceneTap: (() -> Unit)? = null
) {
    val audioContext = LocalContext.current
    val stage = pet?.petStage ?: PetStage.HUEVO
    val sleepy = (pet?.energy ?: 100L) < 35L
    val hungry = (pet?.food ?: 100L) < 35L
    val happy = (pet?.happiness ?: 80L) >= 65L
    val body = MochiPalette.body(pet?.equippedSkin)
    val equippedHair = LocalEquippedMochiHair.current?.takeIf { it.first == pet?.userId }?.second
    val visibleHair = previewHairId ?: equippedHair
    val accessoryLayers = previewAccessories ?: listOfNotNull(pet?.equippedAccessory)
    val studioPreview = previewEmoteId != null
    val lightweight = rememberLightweightGraphics()
    val motionVisible = kianiAmbientMotionVisible()
    val ambientMotion = animateFloat && !lightweight && motionVisible
    val sceneControlled = sceneAction != null
    val sceneTime = remember { Animatable(0f) }
    LaunchedEffect(sceneAction, animateFloat) {
        sceneTime.snapTo(0f)
        val duration = MochiCareMotion.duration(sceneAction)
        if (animateFloat && duration > 0) {
            sceneTime.animateTo(1f, tween(duration, easing = androidx.compose.animation.core.LinearEasing))
        }
    }
    // Emote frames must be repeatable: no breathing offset while scrubbing or replaying.
    val phaseState = if (ambientMotion && !studioPreview) {
        val transition = rememberInfiniteTransition(label = "mochi")
        transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(if (sleepy) 2400 else 1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "breathing"
        )
    } else null
    var delighted by remember { mutableStateOf(false) }
    var reaction by remember { mutableStateOf(0) }
    LaunchedEffect(reaction) {
        if (reaction > 0 && animateFloat && previewEmoteId == null) {
            delighted = true
            MochiAudio.play(audioContext, "pet")
            delay(1100)
            delighted = false
        }
    }
    val emoteTime = remember { Animatable(0f) }
    var emotePlaying by remember { mutableStateOf(false) }
    LaunchedEffect(previewEmoteId, previewReplay, animateFloat, previewScrub != null, previewSpeed) {
        emoteTime.snapTo(0f)
        val duration = MochiEmoteMotion.duration(previewEmoteId)
        if (animateFloat && previewScrub == null && duration > 0) {
            emotePlaying = true
            try {
                emoteTime.animateTo(1f, tween((duration / previewSpeed.coerceIn(.25f, 2f)).toInt().coerceAtLeast(1), easing = androidx.compose.animation.core.LinearEasing))
            } finally { emotePlaying = false }
        }
    }
    val blink = remember { Animatable(0f) }
    val glance = remember { Animatable(0f) }
    val wiggle = remember { Animatable(0f) }
    val pout = remember { Animatable(0f) }
    val wave = remember { Animatable(0f) }
    val hop = remember { Animatable(0f) }
    val compression = remember { Animatable(0f) }
    val careExpression = remember { Animatable(0f) }
    val idleExpression = remember { Animatable(0f) }
    var careActivity by remember { mutableStateOf("idle") }
    var idleActivity by remember { mutableStateOf("idle") }
    val previewActive = emotePlaying || (previewEmoteId != null && previewScrub != null)
    val activity = if (studioPreview || sceneControlled) "idle" else if (careActivity != "idle") careActivity else if (previewActive) "idle" else idleActivity
    val expression = if (studioPreview) idleExpression else if (careActivity != "idle") careExpression else idleExpression
    var previousPet by remember { mutableStateOf(pet) }
    LaunchedEffect(pet?.food, pet?.giftCount, pet?.energy, pet?.happiness, animateFloat, previewEmoteId, sceneControlled) {
        val old = previousPet
        previousPet = pet
        if (old != null && pet != null && animateFloat && previewEmoteId == null && !sceneControlled) {
            val next = when {
                pet.giftCount > old.giftCount -> "gift"
                pet.food > old.food -> "eat"
                pet.energy > old.energy -> "sleep"
                pet.happiness > old.happiness -> "play"
                else -> "idle"
            }
            if (next != "idle") {
                careActivity = next
                MochiAudio.play(audioContext, next)
                try {
                    careExpression.snapTo(0f)
                    careExpression.animateTo(1f, tween(300))
                    delay(1400)
                    careExpression.animateTo(0f, tween(400))
                } finally { careActivity = "idle" }
            }
        }
    }
    LaunchedEffect(ambientMotion, sleepy, delighted, previewEmoteId, sceneAction) {
        blink.snapTo(0f)
        // Playback and scrubbing must use only keyed expression tracks, not random blinks.
        if (!ambientMotion || sleepy || delighted || previewEmoteId != null || !sceneAction.isNullOrEmpty()) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(2400, 5200))
            blink.animateTo(1f, tween(100))
            blink.animateTo(0f, tween(150))
            if (Random.nextInt(5) == 0) {
                delay(180)
                blink.animateTo(1f, tween(85))
                blink.animateTo(0f, tween(145))
            }
        }
    }
    LaunchedEffect(ambientMotion, sleepy, delighted, careActivity != "idle", previewActive, previewEmoteId, sceneAction) {
        glance.snapTo(0f)
        wiggle.snapTo(0f)
        pout.snapTo(0f)
        wave.snapTo(0f)
        hop.snapTo(0f)
        compression.snapTo(0f)
        idleActivity = "idle"
        idleExpression.snapTo(0f)
        if (!ambientMotion || sleepy || delighted || careActivity != "idle" || previewEmoteId != null || previewActive || !sceneAction.isNullOrEmpty()) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(3500, 8000))
            when (Random.nextInt(10)) {
                0 -> {
                    glance.animateTo(if (Random.nextBoolean()) 1f else -1f, tween(350))
                    delay(700)
                    glance.animateTo(0f, tween(450))
                }
                1 -> {
                    wiggle.animateTo(1f, tween(250))
                    wiggle.animateTo(-1f, tween(400))
                    wiggle.animateTo(0f, tween(300))
                }
                2 -> {
                    pout.animateTo(1f, tween(400))
                    delay(900)
                    pout.animateTo(0f, tween(500))
                }
                3 -> {
                    repeat(2) {
                        wave.animateTo(1f, tween(240))
                        wave.animateTo(0f, tween(240))
                    }
                }
                9 -> {
                    compression.animateTo(1f, tween(180))
                    compression.animateTo(0f, tween(90))
                    hop.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
                    hop.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
                    compression.animateTo(.65f, tween(90))
                    compression.animateTo(0f, tween(230))
                }
                else -> {
                    if (idleActivity == "idle") {
                        idleActivity = listOf("surprise", "grumpy", "drawing", "car", "coloring").random()
                        idleExpression.animateTo(1f, tween(450))
                        delay(1800)
                        idleExpression.animateTo(0f, tween(450))
                        idleActivity = "idle"
                    }
                }
            }
        }
    }
    val affection by animateFloatAsState(
        targetValue = if (delighted) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "affection"
    )
    val sleepBlend by animateFloatAsState(if (sleepy && !studioPreview) 1f else 0f, tween(650), label = "sleepBlend")
    val mouthOpen by animateFloatAsState(
        targetValue = when {
            studioPreview || !sceneAction.isNullOrEmpty() -> 0f
            activity == "eat" -> .8f
            activity == "surprise" || activity == "gift" -> 1f
            activity == "sleep" -> .25f
            hungry && !delighted -> .5f
            else -> 0f
        }, animationSpec = tween(280, easing = FastOutSlowInEasing), label = "mouthOpen"
    )
    val joyBlend by animateFloatAsState(if (happy && !studioPreview) 1f else 0f, tween(450), label = "joyBlend")
    val description = "${pet?.name ?: "Mochi"}, " + when {
        stage == PetStage.HUEVO -> "en su huevo"
        sleepy -> "con sueño"
        hungry -> "con hambre"
        happy -> "feliz"
        else -> "tranquilo"
    }
    val tapModifier = when {
        sceneControlled && onSceneTap != null -> Modifier.clickable(onClickLabel = "Acariciar mochi") { onSceneTap.invoke() }
        !sceneControlled && animateFloat && previewEmoteId == null -> Modifier.clickable(onClickLabel = "Acariciar mochi") { reaction++ }
        else -> Modifier
    }
    Canvas(modifier = modifier.size(size).then(tapModifier).semantics { contentDescription = description }) {
        // Read the breathing frame only in draw, not during composition.
        val phase = phaseState?.value ?: 0f
        val u = this.size.minDimension / 100f
        fun pt(x: Float, y: Float) = Offset(x*u, y*u)
        fun oval(color: Color, x: Float, y: Float, w: Float, h: Float) =
            drawOval(color, topLeft = pt(x,y), size = Size(w*u,h*u))
        val ink = Color(0xFF47374D)
        val emote = if (sceneControlled && !studioPreview) MochiCareMotion.pose(sceneAction, sceneTime.value) else MochiEmoteMotion.pose(previewEmoteId, previewScrub ?: emoteTime.value)
        // Contact shadow shrinks in opacity and diffuses as the feet leave the ground.
        val shadowLift = (emote.lift + hop.value*10f).coerceIn(0f,18f)
        val shadowOpacity = (1f - shadowLift/30f).coerceIn(.32f,1f)
        val shadowWidth = 74f + shadowLift*.8f
        val shadowLeft = (100f-shadowWidth)/2f + emote.shift*.28f
        drawOval(
            Brush.radialGradient(
                listOf(Color(0x5547374D).copy(alpha=.32f*shadowOpacity), Color.Transparent),
                center=pt(50f+emote.shift*.28f,89f),
                radius=(34f+shadowLift*.65f)*u
            ),
            topLeft=pt(shadowLeft,84f),
            size=Size(shadowWidth*u,11f*u)
        )
        val lift = emote.lift + hop.value * 10f + (if (sleepy && !studioPreview) phase else phase * 4f) + affection.coerceIn(0f,1f) * (5f + phase * 3f) + wave.value * 2f + (if(activity == "gift" || activity == "play") expression.value * phase * 9f else 0f)
        if (stage == PetStage.HUEVO) {
            oval(Color(0xFFD9C8FF), 23f, 12f-lift, 54f, 72f)
            oval(Color(0xFFFFF4E8), 27f, 14f-lift, 46f, 65f)
            drawCircle(Color(0xFFB8A7FF), 4*u, pt(42f,45f-lift))
            drawCircle(Color(0xFFB8A7FF), 3*u, pt(59f,61f-lift))
        } else {
            withTransform({ translate(left = emote.shift*u); rotate(emote.lean + wiggle.value * 8f + (if(activity == "play" || activity == "car") (phase-0.5f)*14f*expression.value else 0f), pivot = pt(50f,85f)); rotate(emote.spin, pivot = pt(50f,55f-lift)); scale(1f - emote.stretch*.08f + (compression.value+emote.squash)*.09f - affection * 0.06f + (phase-.5f)*.025f, 1f + emote.stretch*.10f - (compression.value+emote.squash)*.10f + affection * 0.09f - (phase-.5f)*.025f, pivot = pt(50f,85f)) }) {
            val top = 25f-lift
            val face = expression.value.coerceIn(0f,1f)
            val excitement = if (activity == "gift" || activity == "play") face else 0f
            val focus = if (activity == "coloring" || activity == "car") face else 0f
            val shade = lerp(body, Color(0xFF9A729D), .28f)
            val light = lerp(body, Color.White, .65f)
            fun plush(x: Float, y: Float, w: Float, h: Float) {
                drawOval(Brush.linearGradient(listOf(light, body, shade), start = pt(x,y), end = pt(x+w,y+h)), topLeft = pt(x,y), size = Size(w*u,h*u))
            }
            accessoryLayers.forEach { drawCatalogAccessory(it,u,lift,phase-.5f,true) }
            // Separate feet and arms: no longer teleport the hand upward as a rectangle.
            withTransform({ rotate(-emote.lean*.13f, pivot=pt(28f,75f)) }) {
                plush(12f, 74f-lift-emote.leftStep, 24f, 13f)
            }
            withTransform({ rotate(emote.lean*.13f, pivot=pt(72f,75f)) }) {
                plush(64f, 74f-lift-emote.rightStep, 24f, 13f)
            }
            fun dumbbell(x: Float, y: Float) {
                drawLine(Color(0xFF55536D), pt(x-9f,y),pt(x+9f,y), 3f*u, StrokeCap.Round)
                for (dx in listOf(-9f,9f)) {
                    oval(Color(0xFF55536D), x+dx-3f,y-5f,6f,10f)
                    oval(Color(0xFF9384CE), x+dx-2f,y-3f,4f,6f)
                }
            }
            val leftArmRaise = emote.leftArm.coerceIn(0f,1f)
            val rightArmRaise = maxOf(wave.value,emote.arm).coerceIn(0f,1f)
            withTransform({ rotate(leftArmRaise*56f, pivot=pt(24f,56f-lift)) }) {
                plush(7f, 55f-lift, 20f, 24f)
                oval(Color.White.copy(alpha=.16f),10f,58f-lift,7f,12f)
                if (sceneAction == "train_gym") dumbbell(12f, 70f-lift)
            }
            withTransform({ rotate(-rightArmRaise*56f, pivot=pt(76f,56f-lift)) }) {
                plush(73f, 55f-lift, 20f, 24f)
                oval(Color.White.copy(alpha=.16f),77f,58f-lift,7f,12f)
                if (sceneAction == "train_gym") dumbbell(88f, 70f-lift)
            }
            // Match cloth sleeves to the independently rotating arm pivots.
            drawMochiSleeves(pet?.equippedOutfit, u, lift, leftArmRaise, rightArmRaise)
            val silhouette = Path().apply {
                moveTo(12f*u, (65f-lift)*u)
                cubicTo(7f*u, (top+13f)*u, 25f*u, top*u, 50f*u, top*u)
                cubicTo(77f*u, top*u, 92f*u, (top+17f)*u, 88f*u, (65f-lift)*u)
                cubicTo(86f*u, (82f-lift)*u, 69f*u, (86f-lift)*u, 50f*u, (86f-lift)*u)
                cubicTo(28f*u, (86f-lift)*u, 15f*u, (81f-lift)*u, 12f*u, (65f-lift)*u)
                close()
            }
            drawPath(silhouette, Brush.radialGradient(listOf(light, body, shade), center = pt(34f,top+12f), radius = 72f*u))
            drawMochiSkin(pet?.equippedSkin, silhouette, u, top, phase)
            drawPath(silhouette, lerp(shade, ink, .22f), style = Stroke(width = .65f*u))
            oval(Color.White.copy(alpha=.23f), 25f, top+6f, 22f, 7f)
            for (x in listOf(28f,72f)) {
                drawOval(Brush.radialGradient(listOf(Color(0xDDF49BAF), Color.Transparent), center = pt(x,61f-lift), radius = 9f*u), topLeft = pt(x-9f,55f-lift), size = Size(18f*u,12f*u))
            }
            if (emote.blush > 0.01f) {
                for (x in listOf(28f, 72f)) {
                    drawCircle(Color(0xFFFF8BA9).copy(alpha=.18f*emote.blush),
                        radius=(8f+emote.blush*2f)*u,
                        center=pt(x,61f-lift))
                }
            }
            for (x in listOf(36f,64f)) {
                val openness = (1f-sleepBlend*.88f) * (if (activity == "sleep") (1f-face*0.92f).coerceIn(0.08f,1f) else (1f - affection * 0.87f - blink.value * 0.95f - emote.blink*.90f - (if (x < 50f) emote.wink*.92f else 0f) - focus*0.45f - excitement*phase*0.5f).coerceIn(0.08f,1f))
                val eyeWidth = 9f + emote.eyeWide*3f + (if (activity == "surprise" || activity == "gift") face*3f else 0f)
                val eyeCenter = x + glance.value*2.4f
                val eyeY = 50.5f-lift
                drawOval(Brush.verticalGradient(listOf(Color(0xFF33253F),Color(0xFF71508C),Color(0xFFB28ACD)), startY=(eyeY-6.5f*openness)*u,endY=(eyeY+6.5f*openness)*u),topLeft=pt(eyeCenter-eyeWidth/2f,eyeY-6.5f*openness),size=Size(eyeWidth*u,13f*openness*u))
                drawCircle(Color.White,1.8f*u*openness,pt(eyeCenter-1.6f,eyeY-3.5f*openness))
                drawCircle(Color.White.copy(alpha=.7f),.85f*u*openness,pt(eyeCenter+2f,eyeY+3f*openness))
                val eye = Path().apply {
                    moveTo((x-5f)*u,(53f-lift)*u)
                    quadraticBezierTo(x*u,(53f-10f*affection-lift)*u,(x+5f)*u,(53f-lift)*u)
                }
                drawPath(eye,ink.copy(alpha=maxOf(affection, sleepBlend, blink.value, emote.blink, if (x < 50f) emote.wink else 0f).coerceIn(0f,1f)),style=Stroke(width=2.5f*u,cap=StrokeCap.Round))
            }
            if (activity == "surprise" || activity == "gift" || activity == "play") {
                for (x in listOf(36f,64f)) {
                    val brow = Path().apply {
                        moveTo((x-5f)*u,(40f-lift-face*4f)*u)
                        quadraticBezierTo(x*u,(34f-lift-face*4f)*u,(x+5f)*u,(40f-lift-face*4f)*u)
                    }
                    drawPath(brow,ink.copy(alpha=face),style=Stroke(width=1.8f*u,cap=StrokeCap.Round))
                }
            }
            if (activity == "grumpy") {
                drawLine(ink,pt(29f,43f-lift),pt(42f,47f-lift),2f*u,StrokeCap.Round)
                drawLine(ink,pt(58f,47f-lift),pt(71f,43f-lift),2f*u,StrokeCap.Round)
            }
            val curve = 62f+8f*joyBlend+affection*5f+emote.smile*6f-pout.value*13f+
                (if(activity == "play") 8f*face else if(activity == "grumpy") -15f*face else 0f)
            val opening = maxOf(mouthOpen,emote.mouth) * (if(activity == "eat") .45f+.55f*phase else 1f)
            val mouth = Path().apply {
                moveTo((44f+opening*1.5f)*u,(59f-lift)*u)
                quadraticBezierTo(50f*u,(curve-lift)*u,(56f-opening*1.5f)*u,(59f-lift)*u)
            }
            drawPath(mouth,ink.copy(alpha=(1f-opening).coerceIn(0f,1f)),style=Stroke(width=2f*u,cap=StrokeCap.Round))
            if (opening > .01f) {
                oval(ink.copy(alpha=opening),45f,58f-lift,10f,12f*opening)
                oval(Color(0xFFF18BA8).copy(alpha=opening),47f,58f-lift+7f*opening,6f,4f*opening)
            }
            if (emote.tongue > 0.01f) {
                // A separate soft tongue silhouette, not merely a wider mouth.
                oval(Color(0xFFF6A4BA).copy(alpha=emote.tongue),
                    46.5f,62f-lift,7f,10f*emote.tongue)
                drawLine(Color(0xFFB76C8B).copy(alpha=emote.tongue*.75f),
                    pt(50f,65f-lift),pt(50f,68f+3f*emote.tongue-lift),
                    .7f*u,StrokeCap.Round)
            }
            if (pout.value > 0.01f) {
                oval(Color(0xFFF5A8B7).copy(alpha=pout.value), 45f, 60f-lift, 10f, 5f)
            }
            if (affection > 0.01f || emote.heart > 0.01f) {
                val heart = Path().apply {
                    moveTo(50f*u,19f*u)
                    cubicTo(30f*u,6f*u,45f*u,0f,50f*u,8f*u)
                    cubicTo(55f*u,0f,70f*u,6f*u,50f*u,19f*u)
                    close()
                }
                withTransform({ translate(0f,-maxOf(affection,emote.heart)*5f*u); scale(maxOf(affection,emote.heart).coerceIn(0f,1.2f), maxOf(affection,emote.heart).coerceIn(0f,1.2f), pivot=pt(50f,10f)) }) {
                    drawPath(heart, Color(0xFFF18BA8).copy(alpha=maxOf(affection,emote.heart).coerceIn(0f,1f)))
                }
            }
            if (activity == "drawing" || activity == "coloring") {
                drawRect(Color.White, topLeft=pt(29f,68f), size=Size(42f*u,22f*u))
                drawCircle(Color(0xFFFFD59E),4f*u,pt(58f,74f))
                drawLine(Color(0xFF72C9A0),pt(34f,85f),pt(46f,74f),3f*u,StrokeCap.Round)
                drawLine(Color(0xFF72C9A0),pt(46f,74f),pt(57f,85f),3f*u,StrokeCap.Round)
                if (activity == "coloring") drawLine(Color(0xFF6750C9),pt(42f+phase*15f,82f),pt(53f+phase*15f,65f),3f*u,StrokeCap.Round)
            }
            if (activity == "car") {
                oval(Color(0xFF6750C9),30f+phase*8f,74f,34f,13f)
                oval(Color(0xFFBCEED9),38f+phase*8f,68f,18f,12f)
                drawCircle(ink,4f*u,pt(38f+phase*8f,87f))
                drawCircle(ink,4f*u,pt(57f+phase*8f,87f))
            }
            drawMochiHair(visibleHair, u, top, (phase-.5f)*.5f + wiggle.value*.6f + hop.value*.4f)
            drawCatalogGarment(pet?.equippedOutfit, u, lift, phase)
            drawMochiWearables(u, lift, pet?.equippedOutfit, null, phase)
            accessoryLayers.forEach { id ->
                drawMochiWearables(u, lift, null, id, phase)
                drawCatalogAccessory(id,u,lift,phase-.5f,false)
            }
            if (previewRigGuides && previewEmoteId != null) {
                // QA-only shoulder axes and foot contact guides, subject to the same
                // torso shift, lean, spin and squash transforms as the character.
                val guide = Color(0xFF19B6C9)
                val feet = Color(0xFFFFB84D)
                for (left in listOf(true, false)) {
                    val shoulderX = if (left) 24f else 76f
                    val shoulderY = 56f - lift
                    val raise = if (left) leftArmRaise else rightArmRaise
                    val armRotation = Math.toRadians(
                        (if (left) 1f else -1f).toDouble() * raise * 56.0
                    )
                    val handDx = if (left) -7f else 7f
                    val handDy = 14f
                    val handX = shoulderX +
                        (handDx*kotlin.math.cos(armRotation) - handDy*kotlin.math.sin(armRotation)).toFloat()
                    val handY = shoulderY +
                        (handDx*kotlin.math.sin(armRotation) + handDy*kotlin.math.cos(armRotation)).toFloat()
                    drawLine(guide.copy(alpha=.8f), pt(shoulderX,shoulderY),pt(handX,handY),
                        1.1f*u,StrokeCap.Round)
                    drawCircle(guide,2.1f*u,pt(shoulderX,shoulderY))
                    drawCircle(guide.copy(alpha=.85f),1.5f*u,pt(handX,handY))
                    val footX = if(left) 24f else 76f
                    val footY = 82f-lift-(if(left) emote.leftStep else emote.rightStep)
                    drawCircle(feet,2.1f*u,pt(footX,footY))
                }
            }
            }
            // In world-space: sparks and confetti do not spin with the character's body.
            drawMochiEmoteParticles(previewEmoteId, previewScrub ?: emoteTime.value, u)
            if (sceneControlled && !studioPreview) {
                val effect = when(sceneAction) {
                    "touch", "hug" -> "v2_emote_04"
                    "feed_free", "bathe" -> "v2_emote_23"
                    "preview_play" -> "v2_emote_22"
                    else -> null
                }
                drawMochiEmoteParticles(effect, sceneTime.value, u)
            }
        }
    }
}

@Composable
fun MasteryBadge(status: MasteryStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        MasteryStatus.NO_ESTUDIADO -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        MasteryStatus.EN_APRENDIZAJE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        MasteryStatus.COMPRENDIDO -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        MasteryStatus.DOMINADO -> Color(0xFFD1FAE5) to Color(0xFF065F46)
        MasteryStatus.NECESITA_REPASO -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(
        shape = CircleShape,
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (status == MasteryStatus.DOMINADO) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ColombianGradeBadge(
    grade: Double,
    passingGrade: Double = 3.0,
    modifier: Modifier = Modifier
) {
    val passed = grade >= passingGrade
    val outstanding = grade >= 4.5
    val bg = when {
        outstanding -> Color(0xFFFEF3C7)
        passed -> Color(0xFFD1FAE5)
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val fg = when {
        outstanding -> Color(0xFF92400E)
        passed -> Color(0xFF065F46)
        else -> MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (outstanding) Icons.Rounded.Star else Icons.Rounded.School,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "${String.format(Locale.US, "%.1f", grade)} / 5.0",
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun NeedMeterRow(
    label: String,
    value: Long,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val fraction = (value.toFloat() / 100f).coerceIn(0f, 1f)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$value%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = accentColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
fun MentiCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        content()
    }
}

@Composable
fun TopGamificationStrip(
    profile: StudentProfile,
    onStreakClick: () -> Unit,
    onCoinsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatPill(
            icon = Icons.Rounded.LocalFireDepartment,
            value = "${profile.streakDays}d",
            tint = MentiCoral,
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
            onClick = onStreakClick
        )
        StatPill(
            icon = Icons.Rounded.Bolt,
            value = "Nv.${profile.level} · ${profile.xp} XP",
            tint = MaterialTheme.colorScheme.primary,
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.weight(1f))
        StatPill(
            icon = Icons.Rounded.MonetizationOn,
            value = "${profile.eduCoins}",
            tint = MentiAmber,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f),
            onClick = onCoinsClick
        )
    }
}
