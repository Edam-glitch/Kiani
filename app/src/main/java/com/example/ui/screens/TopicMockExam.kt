package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.domain.pedagogy.LinearEquationExercise
import com.example.ui.components.EquationSignButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import com.example.domain.pedagogy.MockProgress
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalFocusManager
import com.example.ui.components.NumericFormatHint
import com.example.ui.components.NarrationControl
import com.example.ui.components.OfflineLessonReader
import com.example.ui.components.optionalReview
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.example.domain.pedagogy.narration
import com.example.domain.pedagogy.ChoicePracticeExercise
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.KaleMethod
import android.content.SharedPreferences
import com.example.domain.pedagogy.PracticeMockExam

internal fun mockCourseSaver(owner: String, grade: String) =
    listSaver<MutableState<PracticeCourse?>, String>(
        save = { state -> state.value?.let { listOf(owner, grade, it.id) }.orEmpty() },
        restore = { data ->
            if (data.size != 3 || data[0] != owner || data[1] != grade) null
            else mutableStateOf<PracticeCourse?>(PracticeCourse.entries.find { it.id == data[2] })
        }
    )

@Composable
internal fun TopicMockExam(
    course: PracticeCourse,
    speed: MutableState<Float>,
    practice: @Composable (KaleMethod, () -> Unit) -> Unit,
    savedReview: MockReview?,
    pinReview: (MockReview) -> Unit,
    close: () -> Unit
) {
    val exam = remember(course) { PracticeMockExam(course) }
    var progress by rememberSaveable(course, stateSaver = listSaver<MockProgress, String>(
        save = { it.save(exam) }, restore = { MockProgress.restore(exam, it) }
    )) { mutableStateOf(MockProgress()) }
    val (results, initial, answer) = progress
    val index = exam.nextIndex(results)
    val item = exam.exercises.getOrNull(index)
    var invalid by remember(course, index) { mutableStateOf(false) }
    val review = remember(course) { course.optionalReview() }
    val lessonState = rememberSaveableStateHolder()
    // Keep the results view mounted logically while the reader replaces its UI.
    var onlyMissed by rememberSaveable(course, results) { mutableStateOf(false) }
    val pageScroll = key(course, index) { rememberScrollState() }
    var reading by rememberSaveable(course) { mutableStateOf(false) }
    var practicing by rememberSaveable(course, results) { mutableStateOf(false) }
    val recommended = exam.recommendedMethod(results)
    if (practicing && recommended != null) {
        practice(recommended) { practicing = false }
        return
    }
    if (reading && item == null && review != null) {
        lessonState.SaveableStateProvider(review.lessonId) {
            OfflineLessonReader(
                id = review.lessonId,
                modifier = Modifier.fillMaxSize(),
                narrationSpeed = speed,
                returnLabel = "Volver al resultado",
                onExit = { reading = false },
                onCompletedExit = {
                    lessonState.removeState(review.lessonId)
                    reading = false
                }
            )
        }
        return
    }
    val focus = LocalFocusManager.current
    BackHandler(onBack = close)
    Column(Modifier.fillMaxSize().imePadding().padding(16.dp)) {
        Text("Simulacro · ${course.title}", style = MaterialTheme.typography.titleLarge)
        Text("Sin nota oficial ni Koins. Al salir se borra el simulacro.")
        key(index) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(pageScroll),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item == null) {
                    val visible = exam.reviewIndices(results, onlyMissed)
                    val score = "Aciertos iniciales: ${initial.ifEmpty { results }.count { it == '1' }} de ${exam.exercises.size}"
                    val summarySuffix = if (initial.isEmpty()) "" else
                        " · Resueltas tras repasar: ${results.count { it == '1' }} de ${exam.exercises.size}"
                    Text(score + summarySuffix, modifier = Modifier.testTag("mock_result"))
                    val guidance = requireNotNull(exam.guidance(results))
                    Text(guidance, modifier = Modifier.testTag("mock_guidance"))
                    OutlinedButton(onClick = { practicing = true },
                        modifier = Modifier.testTag("mock_practice")) {
                        Text("Practicar con la metodología recomendada")
                    }
                    if ('0' in results) {
                        val suggestion = MockReview(course, requireNotNull(recommended))
                        val label = when {
                            savedReview == suggestion -> "Repaso guardado en Inicio"
                            savedReview == null -> "Guardar tema y método en Inicio"
                            savedReview.course == course -> "Actualizar el método de ${course.title} en Inicio"
                            else -> "Sustituir ${savedReview.course.title} por ${course.title} en Inicio"
                        }
                        TextButton(enabled = savedReview != suggestion, onClick = { pinReview(suggestion) },
                            modifier = Modifier.testTag("mock_pin")) {
                            Text(label)
                        }
                        TextButton(onClick = { onlyMissed = !onlyMissed },
                            modifier = Modifier.testTag("mock_filter_errors")) {
                            Text(if (onlyMissed) "Mostrar todas las preguntas" else "Ver solo los errores")
                        }
                        Button(onClick = {
                            progress = MockProgress(exam.retry(results), initial.ifEmpty { results })
                        }, modifier = Modifier.testTag("mock_retry")) { Text("Repetir solo los errores") }
                    }
                    if (review != null) {
                        OutlinedButton(onClick = { reading = true },
                            modifier = Modifier.fillMaxWidth().testTag("mock_review")) {
                            Text(review.button)
                        }
                    }
                    val summary = buildString {
                        append(score + summarySuffix).append(". ").append(guidance.trimEnd('.'))
                        visible.forEach { i ->
                            append(". Pregunta ${i + 1}. ")
                            append(requireNotNull(exam.feedback(results, i)).text)
                        }
                    }
                    NarrationControl(summary, Modifier.testTag("mock_feedback_audio"),
                        if (onlyMissed) "Escuchar resultado y errores" else "Escuchar resultado y explicaciones", speed)
                    visible.forEach { i ->
                        val exercise = exam.exercises[i]
                        val status = if (results[i] == '1') "Correcta" else "Para repasar"
                        Text("${i + 1}. $status · ${exercise.prompt}", style = MaterialTheme.typography.titleSmall)
                        Text(exercise.explanation, modifier = Modifier.testTag("mock_explanation_$i"))
                    }
                } else {
                    val pending = results.count { it == '?' }
                    Text(if (initial.isEmpty()) "Pregunta ${index + 1} de ${exam.exercises.size}"
                        else "Repaso · Pregunta original ${index + 1} · Pendientes: $pending")
                    val audio = item.narration(null)
                    NarrationControl(audio.text, Modifier.testTag("mock_question_audio"), audio.label, speed)
                    Text(item.prompt, style = MaterialTheme.typography.titleMedium)
                    if (item is ChoicePracticeExercise) {
                        item.options.forEach { option ->
                            OutlinedButton(onClick = { progress = progress.copy(answer = option.id) },
                                modifier = Modifier.fillMaxWidth().testTag("mock_option_${option.id}")) {
                                RadioButton(selected = answer == option.id, onClick = null)
                                Text(option.text, modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    } else {
                        OutlinedTextField(value = answer, onValueChange = {
                            progress = progress.copy(answer = it.take(16))
                            invalid = false
                        }, label = { Text("Respuesta numérica") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = invalid, modifier = Modifier.testTag("mock_answer"))
                        if (item is LinearEquationExercise) {
                            EquationSignButton(answer, maxLength = 16) {
                                progress = progress.copy(answer = it)
                                invalid = false
                            }
                        }
                        if (invalid) NumericFormatHint(answer)
                    }
                    Button(enabled = answer.isNotBlank(), onClick = {
                        if (progress.results == results) {
                            val next = exam.submit(results, answer)
                            invalid = next == results
                            if (!invalid) {
                                focus.clearFocus()
                                progress = MockProgress(next, initial)
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth().testTag("mock_next")) {
                        Text(if (pending == 1 || index == exam.exercises.lastIndex) "Ver resultado" else "Siguiente")
                    }
                }
            }
        }
        TextButton(onClick = close, modifier = Modifier.testTag("mock_close")) { Text("Salir del simulacro") }
    }
}

internal data class MockReview(val course: PracticeCourse, val method: KaleMethod) {
    val encoded get() = "${course.id}:${method.key}"
}

@Composable
internal fun rememberMockReview(prefs: SharedPreferences, key: String): MockReview? {
    var raw by remember(prefs, key) { mutableStateOf(prefs.all[key] as? String) }
    DisposableEffect(prefs, key) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { source, changed ->
            if (changed == null || changed == key) raw = source.all[key] as? String
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        raw = prefs.all[key] as? String
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val value = raw ?: return null
    val course = PracticeCourse.entries.find { it.id == value.substringBefore(':') } ?: return null
    val method = KaleMethod.entries.find { it.key == value.substringAfter(':', "") } ?: return null
    return MockReview(course, method)
}
