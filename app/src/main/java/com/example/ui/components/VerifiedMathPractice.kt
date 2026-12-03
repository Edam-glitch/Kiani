package com.example.ui.components

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.VirtualPet
import com.example.domain.pedagogy.MathAnswer
import com.example.domain.pedagogy.MathReview
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.VerifiedMathTutor
import java.text.DateFormat
import java.util.Date
import java.util.TimeZone

private const val DAY_MS = 86_400_000L

@Composable
internal fun VerifiedMathPractice(
    profileId: String,
    recommendedStrategy: PedagogicalStrategy,
    pet: VirtualPet?,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val preferences = remember(context) { context.getSharedPreferences("kiani_math_review", Context.MODE_PRIVATE) }
    val today = System.currentTimeMillis() / DAY_MS
    val dueKey = "$profileId:due"
    val levelKey = "$profileId:level"
    var dueDay by rememberSaveable(profileId) { mutableStateOf(preferences.getLong(dueKey, 0L)) }
    var reviewLevel by rememberSaveable(profileId) { mutableIntStateOf(preferences.getInt(levelKey, 0)) }
    var sessionReviewLevel by rememberSaveable(profileId) { mutableStateOf<Int?>(null) }
    var strategyKey by rememberSaveable(profileId) { mutableStateOf(recommendedStrategy.key) }
    var stage by rememberSaveable(profileId) { mutableIntStateOf(0) }
    var firstCorrect by rememberSaveable(profileId) { mutableStateOf(false) }
    var secondCorrect by rememberSaveable(profileId) { mutableStateOf(false) }
    var answer by rememberSaveable(profileId) { mutableStateOf("") }
    var resultName by rememberSaveable(profileId) { mutableStateOf<String?>(null) }
    var showExample by rememberSaveable(profileId) { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val strategy = PedagogicalStrategy.fromKey(strategyKey)
    val opening = VerifiedMathTutor.opening(strategy)
    val result = resultName?.let(MathAnswer::valueOf)
    val exercise = if (stage == 1) VerifiedMathTutor.firstExercise(sessionReviewLevel) else VerifiedMathTutor.nextExercise(firstCorrect)
    val practice = stage in 1..2
    val canCheck = practice && result != MathAnswer.CORRECT && result != MathAnswer.INCORRECT && answer.isNotBlank()
    val scroll = rememberScrollState()
    LaunchedEffect(stage) { scroll.scrollTo(0) }

    fun checkAnswer() {
        if (!canCheck) return
        val checked = exercise.evaluate(answer)
        resultName = checked.name
        if (checked == MathAnswer.INVALID) return
        focus.clearFocus()
        if (stage == 1) firstCorrect = checked == MathAnswer.CORRECT
        else secondCorrect = checked == MathAnswer.CORRECT
    }

    fun advancePractice() {
        if (stage == 2) {
            val previous = dueDay.takeIf { it > 0L }?.let { MathReview(it, reviewLevel) }
            val review = VerifiedMathTutor.nextReview(previous, today, firstCorrect && secondCorrect)
            if (review != null) {
                dueDay = review.dueDay
                reviewLevel = review.level
                preferences.edit().putLong(dueKey, dueDay).putInt(levelKey, reviewLevel).apply()
            }
        }
        answer = ""
        resultName = null
        stage++
    }

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(scroll).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onExit, modifier = Modifier.testTag("verified_math_exit")) { Text("Volver") }
            PetAvatarView(pet = pet, size = 48.dp)
        }
        Text("Porcentajes con Mochi", style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() })
        when {
            stage == 0 -> {
                Text("Práctica local de matemáticas")
                Box {
                    TextButton(onClick = { menuOpen = true }) { Text(strategy.displayName) }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        PedagogicalStrategy.entries.forEach { choice ->
                            DropdownMenuItem(text = { Text(choice.displayName) }, onClick = {
                                strategyKey = choice.key
                                showExample = false
                                menuOpen = false
                            })
                        }
                    }
                }
                Text(VerifiedMathTutor.OBJECTIVE, style = MaterialTheme.typography.titleMedium)
                Text(opening.instruction)
                if (dueDay != 0L && dueDay <= today) Text("Tu repaso está disponible.")
                if (!opening.recallFirst || showExample) {
                    Text(VerifiedMathTutor.RULE)
                    Text(VerifiedMathTutor.example.explanation)
                    NarrationControl(
                        text = "${VerifiedMathTutor.RULE} ${VerifiedMathTutor.example.explanation}",
                        label = "Escuchar explicación"
                    )
                } else {
                    TextButton(onClick = { showExample = true }) { Text("Ver regla y ejemplo") }
                }
                Button(onClick = {
                    sessionReviewLevel = reviewLevel.takeIf { dueDay in 1L..today }
                    stage = 1
                }, modifier = Modifier.fillMaxWidth().testTag("verified_math_start")) {
                    Text("Empezar práctica")
                }
            }
            practice -> {
                Text("Reto $stage de 2", style = MaterialTheme.typography.labelLarge)
                if (stage == 2 && !firstCorrect) Text("Refuerza el cálculo del porcentaje antes de pasar a un descuento.")
                Text(exercise.prompt, style = MaterialTheme.typography.titleMedium)
                NarrationControl(text = exercise.prompt, label = "Escuchar reto")
                OutlinedTextField(value = answer, onValueChange = {
                    answer = it.take(12)
                    if (result == MathAnswer.INVALID) resultName = null
                }, label = { Text("Respuesta numérica") }, singleLine = true,
                    readOnly = result == MathAnswer.CORRECT || result == MathAnswer.INCORRECT,
                    isError = result == MathAnswer.INVALID,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { checkAnswer() }),
                    modifier = Modifier.fillMaxWidth().testTag("verified_math_answer")
                )
                if (result == MathAnswer.INVALID) {
                    Text("Escribe solo el número, con hasta dos decimales y sin separadores de miles.",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                if (result == MathAnswer.INCORRECT || result == MathAnswer.CORRECT) {
                    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                        Text(if (result == MathAnswer.CORRECT) "Respuesta correcta" else "Respuesta incorrecta",
                            style = MaterialTheme.typography.titleMedium)
                        Text(exercise.explanation)
                    }
                    Button(onClick = ::advancePractice, modifier = Modifier.fillMaxWidth().testTag("verified_math_next")) {
                        Text("Continuar")
                    }
                } else {
                    Button(onClick = ::checkAnswer, enabled = canCheck,
                        modifier = Modifier.fillMaxWidth().testTag("verified_math_check")) {
                        Text("Comprobar")
                    }
                }
            }
            else -> {
                val score = (if (firstCorrect) 1 else 0) + (if (secondCorrect) 1 else 0)
                Text("$score de 2 respuestas correctas", style = MaterialTheme.typography.titleLarge)
                Text("Repaso", style = MaterialTheme.typography.titleMedium)
                Text(VerifiedMathTutor.RULE)
                if (dueDay > today) {
                    val date = DateFormat.getDateInstance().apply { timeZone = TimeZone.getTimeZone("UTC") }
                    Text("Próximo repaso sugerido: ${date.format(Date(dueDay * DAY_MS))}")
                }
                Button(onClick = onExit, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Terminar") }
            }
        }
    }
}
