package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.MochiGameCatalog

@Composable
internal fun MochiGameGoals(balance: Long) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Biblioteca de juegos", style = MaterialTheme.typography.titleLarge)
        Text("Tres juegos de acceso gratuito previstos. Los demás se podrán desbloquear con Koins cuando estén listos.", style = MaterialTheme.typography.bodyMedium)
        MochiGameCatalog.games.forEach { game ->
            if (game.id == "drawing") return@forEach // Its actual entry is the art studio.
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(game.title, style = MaterialTheme.typography.titleMedium)
                    Text(game.description, style = MaterialTheme.typography.bodySmall)
                    Text(if (game.price == 0L) "Gratis al publicarse" else "Precio previsto: ${game.price} Koins", style = MaterialTheme.typography.labelMedium)
                    if (game.price > 0 && MochiGameCompatibility.message(MochiGameCompatibility.status(context, game.id)) == null) {
                        LinearProgressIndicator(progress = { (balance.toDouble() / game.price).coerceIn(0.0, 1.0).toFloat() }, modifier = Modifier.fillMaxWidth())
                        val missing = MochiGameCatalog.missingCoins(game, balance)
                        Text(if (missing == 0L) "Ya tienes saldo suficiente" else "Meta de ahorro: $missing Koins más", style = MaterialTheme.typography.bodySmall)
                    }
                    val reason = MochiGameCompatibility.message(MochiGameCompatibility.status(context, game.id))
                    if (reason != null) Text(reason, style = MaterialTheme.typography.bodySmall)
                    Text(if (game.id == "mochi-heist") "Versión experimental separada; sin cobro" else "Pendiente de publicación", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Text("Juega y descansa a tu ritmo. No necesitas estudiar para recuperar el acceso a un juego que ya adquiriste.", style = MaterialTheme.typography.bodySmall)
    }
}
