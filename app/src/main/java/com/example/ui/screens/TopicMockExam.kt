package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.pedagogy.ChoicePracticeExercise
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.PracticeMockExam

@Composable
internal fun TopicMockExam(course: PracticeCourse, close: () -> Unit) {
    val exam = remember(course) { PracticeMockExam(course) }
    var results by rememberSaveable(course) { mutableStateOf("") }
    val index = results.length
    val item = exam.exercises.getOrNull(index)
    var answer by remember(course, index) { mutableStateOf("") }
    var invalid by remember(course, index) { mutableStateOf(false) }
    Dialog(onDismissRequest = close) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Simulacro · ${course.title}", style = MaterialTheme.typography.titleLarge)
                Text("Sin nota oficial ni Koins. Al salir se borra el simulacro.")
                key(index) {
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (item == null) {
                            Text("Aciertos: ${results.count { it == '1' }} de ${exam.exercises.size}",
                                modifier = Modifier.testTag("mock_result"))
                            exam.exercises.forEachIndexed { i, exercise ->
                                val status = if (results[i] == '1') "Correcta" else "Para repasar"
                                Text("${i + 1}. $status · ${exercise.prompt}", style = MaterialTheme.typography.titleSmall)
                                Text(exercise.explanation)
                            }
                        } else {
                            Text("Pregunta ${index + 1} de ${exam.exercises.size}")
                            Text(item.prompt, style = MaterialTheme.typography.titleMedium)
                            if (item is ChoicePracticeExercise) {
                                item.options.forEach { option ->
                                    OutlinedButton(onClick = { answer = option.id },
                                        modifier = Modifier.fillMaxWidth().testTag("mock_option_${option.id}")) {
                                        RadioButton(selected = answer == option.id, onClick = null)
                                        Text(option.text, modifier = Modifier.padding(start = 8.dp))
                                    }
                                }
                            } else {
                                OutlinedTextField(value = answer, onValueChange = {
                                    answer = it.take(16)
                                    invalid = false
                                }, label = { Text("Respuesta numérica") }, singleLine = true,
                                    isError = invalid, modifier = Modifier.testTag("mock_answer"))
                                if (invalid) Text("Escribe un número sin unidades, con hasta dos decimales.")
                            }
                            Button(enabled = answer.isNotBlank(), onClick = {
                                if (results.length == index) {
                                    val next = exam.submit(results, answer)
                                    invalid = next == results
                                    results = next
                                }
                            }, modifier = Modifier.fillMaxWidth().testTag("mock_next")) {
                                Text(if (index == exam.exercises.lastIndex) "Ver resultado" else "Siguiente")
                            }
                        }
                    }
                }
                TextButton(onClick = close, modifier = Modifier.testTag("mock_close")) { Text("Salir del simulacro") }
            }
        }
    }
}
