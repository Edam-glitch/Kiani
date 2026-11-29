package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LearningApproach
import com.example.data.model.StudentProfile
import com.example.data.model.VirtualPet
import com.example.data.model.PetStage
import com.example.ui.components.PetAvatarView
import com.example.ui.components.KianiCelebration
import com.example.ui.components.MochiAudio
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.LinearWavyProgressIndicator
import com.example.ui.components.MentiCard
import com.example.ui.components.shareLearningProfileCard
import com.example.ui.components.triggerOptionalHaptic

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileRevealAndHatchScreen(
    profile: StudentProfile,
    hapticsEnabled: Boolean,
    onHatchComplete: (petName: String) -> Unit
) {
    val context = LocalContext.current
    var showHatchCeremony by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    )
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = showHatchCeremony,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
            label = "revealOrHatch"
        ) { hatching ->
            if (!hatching) {
                ProfileRevealContent(
                    profile = profile,
                    onShare = { shareLearningProfileCard(context, profile) },
                    onContinueToEgg = {
                        triggerOptionalHaptic(context, hapticsEnabled, 35L)
                        showHatchCeremony = true
                    }
                )
            } else {
                EggHatchingContent(
                    studentNickname = profile.nickname,
                    hapticsEnabled = hapticsEnabled,
                    onFinishHatch = onHatchComplete
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileRevealContent(
    profile: StudentProfile,
    onShare: () -> Unit,
    onContinueToEgg: () -> Unit
) {
    val primary = LearningApproach.fromKey(profile.primaryApproach)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
        // Hero Reveal Card
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Tu punto de partida",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = primary.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Estrategia inicial recomendada · Se ajustará con la práctica",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
            }
        }

        }
        item {
        // Explanation Card
        MentiCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "¿Por dónde empezamos?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = profile.profileExplanation.ifBlank { "Probaremos distintas actividades y ajustaremos la enseñanza según tu comprensión y progreso." },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        }
        item {
        // Complementary Approaches + Scores
        if (profile.secondaryApproaches.isNotEmpty() || profile.approachScores.isNotEmpty()) {
            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Otras estrategias por explorar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        profile.secondaryApproaches.forEach { key ->
                            val ap = LearningApproach.fromKey(key)
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = ap.shortTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Text(
                        "Estas son opciones para probar, no calificaciones de tu capacidad.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        }
        item {
        // Strengths & Strategies
        MentiCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Primeras observaciones",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                profile.strengths.forEach { s ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(text = s, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Estrategias recomendadas para ti",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                profile.strategies.forEach { st ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TipsAndUpdates,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(text = st, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        }
        item {
        // Non-limiting evolution disclaimer
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Estas recomendaciones son provisionales, no un diagnóstico psicológico ni una medida validada de tu capacidad. Las puntuaciones son orientativas; la comprensión y la retención se comprobarán con actividades posteriores.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        }
        item {
        // Share + Receive Mystery Egg buttons
        OutlinedButton(
            onClick = onShare,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("share_profile_card_button")
        ) {
            Icon(imageVector = Icons.Rounded.Share, contentDescription = null)
            Spacer(modifier = Modifier.size(8.dp))
            Text("Compartir tarjeta (sin datos personales)")
        }

        Button(
            onClick = onContinueToEgg,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .testTag("receive_mystery_egg_button")
        ) {
            Icon(imageVector = Icons.Rounded.Egg, contentDescription = null)
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = "¡Recibir mi huevo misterioso!",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        }
    }
}

@Composable
internal fun EggHatchingContent(
    studentNickname: String,
    hapticsEnabled: Boolean,
    onFinishHatch: (String) -> Unit
) {
    val context = LocalContext.current
    var taps by rememberSaveable { mutableIntStateOf(0) }
    val defaultPetName = rememberSaveable { com.example.domain.pet.MochiPetEngine.pickInitialPetName() }
    var petName by rememberSaveable { mutableStateOf(defaultPetName) }
    val hatched = taps >= 3

    val tiltAngle by animateFloatAsState(
        targetValue = when (taps) {
            1 -> -10f
            2 -> 12f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.35f),
        label = "eggTilt"
    )
    val scale by animateFloatAsState(
        targetValue = if (hatched) 1.06f else 1f + (taps * 0.04f),
        animationSpec = spring(dampingRatio = 0.45f),
        label = "eggScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (hatched) "¡Tu compañero llegó!" else "Una nueva amistad",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        if (!hatched) {
            Text("$taps de 3 toques", style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 8.dp))
            LinearWavyProgressIndicator(progress = { taps / 3f },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 8.dp))
        }

        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier.size(244.dp)
                .clickable(enabled = !hatched, role = Role.Button, onClickLabel = "Dar calor al huevo") {
                    taps += 1
                    triggerOptionalHaptic(context, hapticsEnabled, if (taps >= 3) 65L else 28L)
                    com.example.ui.components.KianiUiAudio.play(context, if (taps >= 3) "celebrate" else "select")
                }
                .testTag("mystery_egg_tap_target"),
            contentAlignment = Alignment.Center
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = .55f),
                modifier = Modifier.size(212.dp)) {}
            AnimatedContent(targetState = hatched, label = "Mochi birth") { born ->
                PetAvatarView(
                    pet = if (born) VirtualPet(name = defaultPetName, hatched = true, stage = PetStage.BEBE.key, petXp = 1L) else null,
                    size = 218.dp,
                    animateFloat = false,
                    modifier = Modifier.scale(scale).rotate(tiltAngle)
                )
            }
            KianiCelebration(taps, Modifier.matchParentSize(), large = hatched)
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (!hatched) {
            Text(
                text = "¡Hola, $studentNickname! Algo está por despertar.",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Toca el huevo para darle calor.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                text = "¡Hola, $studentNickname! ¿Cómo me vas a llamar?",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Estaré contigo mientras aprendes, juegas y descansas. ¡Vamos a conocernos!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedTextField(
                value = petName,
                onValueChange = { petName = it.take(26) },
                label = { Text("Nombre de tu mascota") },
                placeholder = { Text("Puedes elegir Yuls, Kiani u otro nombre") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pet_name_input")
            )
            Spacer(modifier = Modifier.height(20.dp))
            com.example.ui.components.KianiActionButton(
                onClick = {
                    triggerOptionalHaptic(context, hapticsEnabled, 45L)
                    onFinishHatch(com.example.domain.pet.MochiPetEngine.normalizePetName(petName.trim().ifBlank { defaultPetName }))
                },
                
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .testTag("confirm_pet_hatch_button")
            ) {
                Text(
                    text = "¡Comenzar nuestra aventura!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
