package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.ui.components.PetAvatarView
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.triggerOptionalHaptic

@Composable
fun OnboardingScreen(
    hapticsEnabled: Boolean,
    onComplete: (nickname: String, age: Int, gender: String, grade: String) -> Unit,
    submitting: Boolean = false,
    saveError: String? = null
) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableIntStateOf(0) } // 0=Intro, 1=Nickname, 2=Age, 3=Gender, 4=Grade
    var nickname by rememberSaveable { mutableStateOf("") }
    var age by rememberSaveable { mutableIntStateOf(16) }
    var gender by rememberSaveable { mutableStateOf("prefiero_no_responder") }
    var grade by rememberSaveable { mutableStateOf("decimo") }

    val totalSteps = 5
    val progress by animateFloatAsState((step + 1).toFloat() / totalSteps.toFloat(), tween(280), label = "registration progress")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            // Top bar + smooth progress indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { step -= 1 },
                        enabled = !submitting,
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.a11y_back)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Text(
                    text = "${step + 1}/$totalSteps",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { it / 2 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 2 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 2 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it / 2 } + fadeOut())
                    }
                },
                modifier = Modifier.weight(1f),
                label = "onboardingStep"
            ) { currentStep ->
                when (currentStep) {
                    0 -> OnboardingIntroStep()
                    1 -> NicknameStep(
                        nickname = nickname,
                        onNicknameChange = { nickname = it.take(36) }
                    )
                    2 -> AgeStep(
                        selectedAge = age,
                        onSelectAge = {
                            age = it
                            triggerOptionalHaptic(context, hapticsEnabled, 18L)
                        }
                    )
                    3 -> GenderStep(
                        selectedGender = gender,
                        onSelectGender = {
                            gender = it
                            triggerOptionalHaptic(context, hapticsEnabled, 18L)
                        }
                    )
                    else -> GradeStep(
                        selectedGrade = grade,
                        onSelectGrade = {
                            grade = it
                            triggerOptionalHaptic(context, hapticsEnabled, 18L)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val canProceed = when (step) {
                1 -> nickname.trim().length >= 2
                else -> true
            }

            if (saveError != null) {
                Text(saveError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp).testTag("onboarding_save_error"))
            }
            Button(
                onClick = {
                    triggerOptionalHaptic(context, hapticsEnabled, 25L)
                    if (step < totalSteps - 1) {
                        step += 1
                    } else if (!submitting) {
                        onComplete(nickname.trim(), age, gender, grade)
                    }
                },
                enabled = canProceed && !submitting,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("onboarding_next_button")
            ) {
                Text(
                    text = when {
                        submitting -> "Guardando tu perfil…"
                        step == 0 -> "¡Empezar!"
                        step == totalSteps - 1 -> "Ir a mi test de aprendizaje"
                        else -> "Continuar"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.size(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null
                )
            }
        }
    }
}

@Composable
private fun OnboardingIntroStep() {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PetAvatarView(pet = null, size = 170.dp)
        Spacer(modifier = Modifier.height(24.dp))
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Aprende a tu manera",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Construyamos tu ruta de aprendizaje",
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Completa tu perfil y prueba algunos retos. Tus respuestas nos ayudarán a elegir estrategias de estudio que iremos ajustando con la práctica.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NicknameStep(
    nickname: String,
    onNicknameChange: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "¿Cómo te gustaría que te llamemos?",
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Usa un apodo. Evita escribir tu nombre completo, correo o número de documento.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedTextField(
            value = nickname,
            onValueChange = onNicknameChange,
            label = { Text("Tu nombre o apodo") },
            placeholder = { Text("Ej: Vale, Sebas, Pipe, Sofi...") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_nickname_input")
        )
    }
}

@Composable
private fun AgeStep(
    selectedAge: Int,
    onSelectAge: (Int) -> Unit
) {
    val ages = (10..25).toList()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "¿Cuántos años tienes?",
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Usaremos tu edad para ajustar los ejemplos y el nivel de los retos.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ages.chunked(3).forEach { rowAges ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowAges.forEach { ageOption ->
                        val selected = selectedAge == ageOption
                        SelectableBigCard(
                            title = "$ageOption años",
                            subtitle = null,
                            selected = selected,
                            onClick = { onSelectAge(ageOption) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("age_option_$ageOption")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenderStep(
    selectedGender: String,
    onSelectGender: (String) -> Unit
) {
    val options = listOf(
        "femenino" to "Femenino",
        "masculino" to "Masculino",
        "no_binario" to "No binario",
        "prefiero_no_responder" to "Prefiero no responder"
    )
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "¿Con qué género te identificas?",
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Totalmente opcional: lo usamos solo para que los mensajes suenen naturales para ti.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            options.forEach { (key, label) ->
                SelectableBigCard(
                    title = label,
                    subtitle = null,
                    selected = selectedGender == key,
                    onClick = { onSelectGender(key) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gender_option_$key")
                )
            }
        }
    }
}

@Composable
private fun GradeStep(
    selectedGrade: String,
    onSelectGrade: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.School,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "¿En qué grado estás?",
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Adaptaremos las explicaciones y casos prácticos al contexto de la educación media en Colombia.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SelectableBigCard(
                title = "Décimo (10.°)",
                subtitle = "Fundamentos de educación media, ciudadanía, trigonometría y ciencias.",
                selected = selectedGrade == "decimo",
                onClick = { onSelectGrade("decimo") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grade_decimo")
            )
            SelectableBigCard(
                title = "Undécimo (11.°)",
                subtitle = "Profundización académica, lectura crítica y preparación rumbo a pruebas Saber 11.",
                selected = selectedGrade == "undecimo",
                onClick = { onSelectGrade("undecimo") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grade_undecimo")
            )
        }
    }
}

@Composable
private fun SelectableBigCard(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Seleccionado",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
