package com.example.ui.screens

import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.window.Dialog
import com.example.ui.components.NarrationControl
import com.example.ui.components.OfflineLessonReader
import com.example.ui.components.optionalReview
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.example.domain.pedagogy.narration
import com.example.domain.pedagogy.ChoicePracticeExercise
import com.example.domain.pedagogy.PracticeCourse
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
internal fun TopicMockExam(course: PracticeCourse, close: () -> Unit) {
    val exam = remember(course) { PracticeMockExam(course) }
    var progress by rememberSaveable(course, stateSaver = listSaver<MockProgress, String>(
        save = { it.save(exam) }, restore = { MockProgress.restore(exam, it) }
    )) { mutableStateOf(MockProgress()) }
    val (results, initial, answer) = progress
    val speed = rememberSaveable(course) { mutableStateOf(.95f) }
    val index = exam.nextIndex(results)
    val item = exam.exercises.getOrNull(index)
    var invalid by remember(course, index) { mutableStateOf(false) }
    val review = remember(course) { course.optionalReview() }
    val lessonState = rememberSaveableStateHolder()
    var reading by rememberSaveable(course) { mutableStateOf(false) }
    if (reading && item == null && review != null) {
        Dialog(onDismissRequest = { reading = false }) {
            Surface(shape = MaterialTheme.shapes.large) {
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
            }
        }
        return
    }
    Dialog(onDismissRequest = close) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Simulacro · ${course.title}", style = MaterialTheme.typography.titleLarge)
                Text("Sin nota oficial ni Koins. Al salir se borra el simulacro.")
                key(index) {
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (item == null) {
                            val score = "Aciertos iniciales: ${initial.ifEmpty { results }.count { it == '1' }} de ${exam.exercises.size}"
                            val summarySuffix = if (initial.isEmpty()) "" else
                                " · Resueltas tras repasar: ${results.count { it == '1' }} de ${exam.exercises.size}"
                            Text(score + summarySuffix, modifier = Modifier.testTag("mock_result"))
                            if ('0' in results) {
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
                                append(score + summarySuffix)
                                exam.exercises.indices.forEach { i ->
                                    append(". Pregunta ${i + 1}. ")
                                    append(requireNotNull(exam.feedback(results, i)).text)
                                }
                            }
                            NarrationControl(summary, Modifier.testTag("mock_feedback_audio"),
                                "Escuchar resultado y explicaciones", speed)
                            exam.exercises.forEachIndexed { i, exercise ->
                                val status = if (results[i] == '1') "Correcta" else "Para repasar"
                                Text("${i + 1}. $status · ${exercise.prompt}", style = MaterialTheme.typography.titleSmall)
                                Text(exercise.explanation)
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
                                    isError = invalid, modifier = Modifier.testTag("mock_answer"))
                                if (invalid) Text("Escribe un número sin unidades, con hasta dos decimales.")
                            }
                            Button(enabled = answer.isNotBlank(), onClick = {
                                if (progress.results == results) {
                                    val next = exam.submit(results, answer)
                                    invalid = next == results
                                    if (!invalid) progress = MockProgress(next, initial)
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
    }
}
