package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import org.json.JSONObject
import org.json.JSONArray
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
internal fun ColorSortArcade(onVictory: () -> Unit = {}, initial: JSONObject? = null, save: ((JSONObject) -> Unit)? = null) {
    val restoredLevel = initial?.optInt("level",0)?.takeIf { it in 0..2 } ?: 0
    val restoredBoard = remember(initial) { initial?.optString("board")?.let { ColorSortRules.decode(restoredLevel,it) } }
    var level by rememberSaveable { mutableIntStateOf(restoredLevel) }
    var useSaved by rememberSaveable { mutableStateOf(true) }
    val boardSaver = remember(level) {
        Saver<List<List<Int>>, String>(
            save = { ColorSortRules.encode(it) },
            restore = { ColorSortRules.decode(level, it) }
        )
    }
    var board by rememberSaveable(level, stateSaver = boardSaver) { mutableStateOf(if (useSaved && level == restoredLevel) restoredBoard ?: ColorSortRules.board(level) else ColorSortRules.board(level)) }
    var selected by rememberSaveable(level) { mutableIntStateOf(-1) }
    var moves by rememberSaveable(level) { mutableIntStateOf(if (useSaved && level == restoredLevel && restoredBoard != null) initial?.optInt("moves",0)?.coerceIn(0,100000) ?: 0 else 0) }
    val historySaver = remember(level) {
        Saver<List<List<List<Int>>>, String>(
            save = { boards -> boards.joinToString("!") { ColorSortRules.encode(it) } },
            restore = { encoded ->
                if (encoded.isEmpty()) emptyList()
                else encoded.split("!").takeLast(30).mapNotNull { ColorSortRules.decode(level,it) }
            }
        )
    }
    var history by rememberSaveable(level, stateSaver = historySaver) { mutableStateOf(emptyList<List<List<Int>>>()) }
    var notice by rememberSaveable(level) { mutableStateOf("") }
    val colors = listOf(Color(0xFFB8A4FF), Color(0xFFFFB260), Color(0xFF73DFCD), Color(0xFFF88FB3))
    val symbols = listOf("★", "●", "◆", "♥")
    val names = listOf("Violeta", "Naranja", "Turquesa", "Rosa")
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
                        when {
                            selected == index -> selected = -1
                            selected < 0 -> if(tube.isNotEmpty()) selected = index
                            else -> {
                                val next = ColorSortRules.move(board, selected, index)
                                if (next != null) {
                                    history = (history + listOf(board)).takeLast(30)
                                    board = next
                                    moves++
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
                        .semantics { contentDescription = "Tubo ${index+1}, " + if(tube.isEmpty()) "vacío" else tube.joinToString(", ") { names[it] } }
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
    if(notice.isNotEmpty()) Text(notice, style = MaterialTheme.typography.bodySmall)
    if(solved) {
        if (level == 2) LaunchedEffect(level) { onVictory() }
        Text(if(level == 2) "¡Taller completado!" else "¡Pigmentos organizados!", style = MaterialTheme.typography.titleLarge)
        if(level < 2) Button(onClick = { useSaved = false; level++ }, modifier = Modifier.fillMaxWidth()) { Text("Siguiente nivel") }
    }
    if (save != null) TextButton(onClick = { save(JSONObject().put("level",level).put("board",ColorSortRules.encode(board)).put("moves",moves)) }, modifier = Modifier.fillMaxWidth()) { Text("Guardar partida") }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(enabled = history.isNotEmpty() && !solved, onClick = {
            board = history.last(); history = history.dropLast(1); selected = -1; moves = (moves-1).coerceAtLeast(0); notice = ""
        }, modifier = Modifier.weight(1f)) { Text("Deshacer") }
        OutlinedButton(onClick = { useSaved = false; board = ColorSortRules.board(level); history = emptyList(); selected = -1; moves = 0; notice = "" },
            modifier = Modifier.weight(1f)) { Text("Reiniciar") }
    }
}
