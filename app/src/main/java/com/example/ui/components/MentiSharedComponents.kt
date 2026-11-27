package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
        appendLine("✨ ¡Descubrí mi perfil de aprendizaje en Menti!")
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
        putExtra(Intent.EXTRA_SUBJECT, "Mi perfil de aprendizaje Menti")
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

@Composable
fun PetAvatarView(
    pet: VirtualPet?,
    size: Dp = 112.dp,
    animateFloat: Boolean = true,
    modifier: Modifier = Modifier
) {
    val stage = pet?.petStage ?: PetStage.HUEVO
    val drawableRes = when (stage) {
        PetStage.HUEVO -> R.drawable.img_pet_egg
        PetStage.BEBE, PetStage.INFANCIA -> R.drawable.img_pet_baby
        PetStage.ADOLESCENCIA, PetStage.ADULTEZ -> R.drawable.img_pet_evolved
    }

    val auraColors = when (pet?.equippedSkin) {
        "skin_especial" -> listOf(MentiMint, MentiEmerald)
        "skin_epica" -> listOf(MentiAmber, Color(0xFFF97316))
        "skin_legendaria" -> listOf(MentiIndigo, MentiCoral, MentiAmber)
        else -> listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "petFloat")
    val offsetY by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "petOffsetY"
    )

    Box(
        modifier = modifier
            .size(size)
            .offset(y = if (animateFloat) offsetY.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(
                    width = 3.5.dp,
                    brush = Brush.linearGradient(auraColors),
                    shape = CircleShape
                )
                .padding(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = stringResource(R.string.a11y_pet_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
            )
        }

        if (!pet?.equippedOutfit.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Prenda equipada",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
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
