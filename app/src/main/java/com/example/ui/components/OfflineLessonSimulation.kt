package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import kotlin.math.roundToInt

/** Demonstrations are not assessments. No score, reward or storage writes. */
internal object OfflineSimulationRules {
    val supported = setOf("fractions", "percent", "recipe")
    fun fractions(factor: Int): Pair<Int, Int> {
        require(factor in 1..6)
        return factor to factor * 2
    }
    fun discounted(price: Int, percent: Int): Int {
        require(price in 0..100000 && percent in 0..100)
        return price - price * percent / 100
    }
    fun recipe(portions: Int): Pair<Int, Int> {
        require(portions in 2..12)
        return portions * 50 to portions * 25
    }
}

@Composable
internal fun OfflineLessonSimulation(id: String) {
    if (id !in OfflineSimulationRules.supported) return
    var value by rememberSaveable(id) { mutableIntStateOf(if (id == "recipe") 4 else if (id == "percent") 25 else 2) }
    ElevatedCard(Modifier.fillMaxWidth().testTag("offline_simulation_$id"), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Experimenta", style = MaterialTheme.typography.titleLarge)
            when (id) {
                "fractions" -> {
                    val (top, bottom) = OfflineSimulationRules.fractions(value)
                    Text("Divide una unidad en partes iguales. Cambia el número de partes y observa la mitad.")
                    Text("$top/$bottom = 1/2", style = MaterialTheme.typography.headlineSmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(bottom) { index ->
                            Surface(Modifier.weight(1f).height(42.dp), shape = RoundedCornerShape(4.dp),
                                color = if (index < top) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant) {}
                        }
                    }
                    Text("Partes coloreadas: $top de $bottom")
                    Slider(value = value.toFloat(), onValueChange = { value = it.roundToInt().coerceIn(1, 6) },
                        valueRange = 1f..6f, steps = 4)
                }
                "percent" -> {
                    val price = 40000
                    val finalPrice = OfflineSimulationRules.discounted(price, value)
                    Text("Precio original: 40.000 pesos. Cambia el porcentaje de descuento.")
                    Text("Descuento: $value %")
                    Slider(value = value.toFloat(), onValueChange = { value = (it / 5f).roundToInt().coerceIn(0, 10) * 5 },
                        valueRange = 0f..50f, steps = 9)
                    Text("Ahorras ${price - finalPrice} pesos")
                    Text("Pagas $finalPrice pesos", style = MaterialTheme.typography.headlineSmall)
                }
                "recipe" -> {
                    val (flour, water) = OfflineSimulationRules.recipe(value)
                    Text("Ajusta las porciones conservando la proporción de la receta.")
                    Text("Porciones: $value", style = MaterialTheme.typography.titleMedium)
                    Slider(value = value.toFloat(), onValueChange = { value = it.roundToInt().coerceIn(2, 12) },
                        valueRange = 2f..12f, steps = 9)
                    Text("Harina: $flour g")
                    Text("Agua: $water ml")
                    Text("El tiempo de cocción no tiene por qué variar igual.")
                }
            }
            Text("Explora libremente. Esta demostración no modifica tus resultados ni Koins.", style = MaterialTheme.typography.bodySmall)
        }
    }
}
