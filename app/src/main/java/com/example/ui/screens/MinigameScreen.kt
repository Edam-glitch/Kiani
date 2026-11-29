package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.VirtualPet
import com.example.ui.components.ColombianGradeBadge
import com.example.ui.components.MentiCard
import com.example.ui.components.PetAvatarView
import com.example.ui.components.triggerOptionalHaptic
import com.example.ui.viewmodel.MinigameUiState

@Composable
fun MinigameScreen(
    state: MinigameUiState,
    pet: VirtualPet?,
    passingGrade: Double,
    hapticsEnabled: Boolean,
    onAdvanceRound: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("minigame_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar minijuego")
                }
                val total = state.game?.rounds?.size?.coerceAtLeast(1) ?: 1
                val progress = if (state.outcome != null) 1f else (state.currentRoundIndex + 1).toFloat() / total.toFloat()
                LinearWavyProgressIndicator(
                    progress = { progress.coerceIn(0.1f, 1f) },
                    modifier = Modifier
                        .weight(1f),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            when {
                state.loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PetAvatarView(pet = pet, size = 100.dp)
                        Spacer(modifier = Modifier.height(18.dp))
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (state.game == null) "Creando minijuego adaptado a tu estilo..." else "Guardando tu resultado...",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                state.error != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (state.game == null) "No pudimos iniciar el minijuego" else "No pudimos confirmar el resultado", style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(state.error, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = onClose) { Text("Volver") }
                    }
                }

                state.outcome != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        PetAvatarView(pet = pet, size = 130.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "¡Misión completada con ${pet?.name ?: "tu mascota"}!",
                            style = MaterialTheme.typography.displaySmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ColombianGradeBadge(grade = state.outcome.grade, passingGrade = passingGrade)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "+${state.outcome.xpEarned} XP · +${state.outcome.coinsEarned} EduCoins",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = onClose,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("minigame_finish_button")
                        ) {
                            Text("Volver", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                state.game != null -> {
                    val game = state.game
                    val round = game.rounds.getOrNull(state.currentRoundIndex) ?: return
                    var chosen by remember(game, state.currentRoundIndex) { mutableStateOf<String?>(null) }
                    var submitted by remember(game, state.currentRoundIndex) { mutableStateOf(false) }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(game.gameModeLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }

                        Text(game.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)

                        if (state.currentRoundIndex == 0) {
                            Text(
                                text = game.storyIntro,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PetAvatarView(pet = pet, size = 72.dp)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = round.petActionCue,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        MentiCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = round.prompt,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(18.dp)
                            )
                        }

                        round.options.forEachIndexed { idx, opt ->
                            val isSelected = chosen == opt
                            val isRight = opt == round.correctOption
                            val bg = when {
                                chosen != null && isRight -> Color(0xFFD1FAE5)
                                chosen != null && isSelected && !isRight -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            Surface(
                                onClick = {
                                    if (chosen == null) {
                                        chosen = opt
                                        triggerOptionalHaptic(context, hapticsEnabled, if (isRight) 35L else 18L)
                                        com.example.ui.components.KianiUiAudio.play(context, if (isRight) "confirm" else "tap")
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = bg,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("minigame_option_$idx")
                            ) {
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }

                        if (chosen != null) {
                            val won = chosen == round.correctOption
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (won) Color(0xFFD1FAE5) else MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (won) round.feedbackWin else round.feedbackTryAgain,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                            Button(
                                enabled = !submitted,
                                onClick = {
                                    if (!submitted) {
                                        submitted = true
                                        onAdvanceRound(won)
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("minigame_next_button")
                            ) {
                                Text(
                                    text = if (state.currentRoundIndex + 1 < game.rounds.size) "Siguiente ronda" else "Finalizar aventura",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
