package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyMissionsCatalog
import com.example.data.model.EduCoinRewards
import com.example.data.preferences.LocalDailyKoins

@Composable
internal fun LocalDailyMissionsCard(daily: LocalDailyKoins, protectors: Int = 0) {
    val today = LocalDailyKoins.today()
    val missions = listOf(LocalDailyKoins.LESSON, LocalDailyKoins.CARE, LocalDailyKoins.REVIEW)
    val completed = missions.count { daily.completed(it,today) }
    val activeStreak = if (daily.lastStudyDay in (today - 1)..today) daily.streak else 0
    ElevatedCard(Modifier.fillMaxWidth().testTag("local_daily_missions")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Misiones diarias · $completed/3", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            LinearProgressIndicator(progress = { completed / 3f },modifier = Modifier.fillMaxWidth())
            DailyMissionsCatalog.missions.zip(missions).forEach { (mission,event) ->
                val done = daily.completed(event,today)
                val title = when(event) {
                    LocalDailyKoins.LESSON -> "Supera una clase nueva sin ayuda"
                    LocalDailyKoins.REVIEW -> "Supera un repaso sin ayuda"
                    else -> mission.title
                }
                Text(if (done) "✓ $title · +${mission.rewardCoins} cobrados" else "$title · +${mission.rewardCoins} Koins")
            }
            Text("Racha actual: $activeStreak días · récord: ${daily.longest}")
            Text("Protectores disponibles: $protectors · cubren un día de descanso.", style = MaterialTheme.typography.bodySmall)
            Text("Primer estudio del día: +${EduCoinRewards.DAILY_STREAK_MAINTAINED} Koins.")
            Text("Metas de racha: 7, 30 y 100 días. Puedes descansar; tus Koins y tu mascota no se pierden.", style = MaterialTheme.typography.bodySmall)
            Text("Total ganado en misiones y rachas: ${daily.total} Koins", style = MaterialTheme.typography.labelLarge)
            if (today < daily.day) Text("La fecha del dispositivo retrocedió. No se repiten recompensas de fechas anteriores.",color = MaterialTheme.colorScheme.error)
        }
    }
}
