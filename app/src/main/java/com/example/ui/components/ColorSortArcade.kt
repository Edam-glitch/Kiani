package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun rememberColorRun() = rememberSaveable(
    stateSaver = Saver<ColorRun, String>(save = { it.save() }, restore = { ColorRun.restore(it) })
) { mutableStateOf(ColorRun()) }

@Composable
internal fun ColorSortArcade(session: MutableState<ColorRun>, speed: MutableState<Float>) {
    val (level, moves, board, history) = session.value
    var selected by remember(level) { mutableIntStateOf(-1) }
    var notice by remember(level) { mutableStateOf("") }
    val colors = listOf(Color(0xFFB8A4FF), Color(0xFFFFB260), Color(0xFF73DFCD), Color(0xFFF88FB3))
    val symbols = listOf("★", "●", "◆", "♥")
    val solved = ColorSortRules.solved(board)
    Text("Nivel ${level + 1} de 3 · $moves movimientos", style = MaterialTheme.typography.titleMedium)
    LinearProgressIndicator(progress = { (level + if (solved) 1f else 0f)/3f }, modifier = Modifier.fillMaxWidth())
    Text("Toca un tubo y luego otro para trasladar pigmentos del mismo color. Completa cada tubo con un único color.")
    for (row in board.indices.chunked(3)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { index ->
                val tube = board[index]
                Surface(
                    onClick = {
                        notice = ""
                        when {
                            selected == index -> selected = -1
                            selected < 0 -> if(tube.isNotEmpty()) selected = index
                            else -> {
                                val next = session.value.pour(selected, index)
                                if (next != null) {
                                    session.value = next
                                    notice = ""
                                } else notice = "Ese pigmento necesita espacio y un color compatible."
                                selected = -1
                            }
                        }
                    },
                    enabled = !solved,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(if (selected == index) 3.dp else 1.dp,
                        if (selected == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).height(140.dp).testTag("sort_tube_$index")
                        .semantics { contentDescription = tubeDescription(index, tube) }
                ) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally) {
                        repeat(ColorSortRules.CAPACITY - tube.size) { Spacer(Modifier.height(24.dp)) }
                        tube.asReversed().forEach { pigment ->
                            Box(Modifier.fillMaxWidth().height(24.dp).background(colors[pigment], RoundedCornerShape(5.dp)),
                                contentAlignment = Alignment.Center) { Text(symbols[pigment], color = Color(0xFF30273B)) }
                        }
                    }
                }
            }
            repeat(3-row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    NarrationControl(text = session.value.boardSpeech(selected, notice), label = "Escuchar tubos", speedState = speed)
    if(notice.isNotEmpty()) Text(notice, style = MaterialTheme.typography.bodySmall)
    if(solved) {
        Text(if(level == 2) "¡Taller completado!" else "¡Pigmentos organizados!", style = MaterialTheme.typography.titleLarge)
        if(level < 2) Button(onClick = { session.value = ColorRun(level + 1) }, modifier = Modifier.fillMaxWidth()) { Text("Siguiente nivel") }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(enabled = history.isNotEmpty() && !solved, onClick = {
            session.value = session.value.undo(); selected = -1; notice = ""
        }, modifier = Modifier.weight(1f)) { Text("Deshacer") }
        OutlinedButton(onClick = { session.value = ColorRun(level); selected = -1; notice = "" },
            modifier = Modifier.weight(1f)) { Text("Reiniciar") }
    }
}
