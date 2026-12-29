package com.example.ui.screens

import com.example.domain.pedagogy.kaleSnapshot
import com.example.domain.pedagogy.PracticeSchedule
import com.example.ui.components.currentReviewDay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BadgesCatalog
import com.example.data.model.EvaluationType
import com.example.domain.pedagogy.KaleVerifiedEvidenceSnapshot
import com.example.domain.pedagogy.PracticeCourse
import com.example.data.model.LearningApproach
import com.example.ui.components.ColombianGradeBadge
import com.example.ui.components.MentiCard
import com.example.ui.theme.MentiAmber
import com.example.ui.theme.MentiCoral
import com.example.ui.theme.MentiEmerald
import com.example.ui.viewmodel.DashboardData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(
    data: DashboardData,
    onOpenScheduledReview: ((String) -> Unit)? = null,
    onOpenPractice: ((String) -> Unit)? = null
) {
    val profile = data.profile ?: return
    val reviewPrefs = androidx.compose.ui.platform.LocalContext.current
        .getSharedPreferences(PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
    val reviewOwner = remember(reviewPrefs, profile.userId, profile.grade) {
        PracticeSchedule.owner(reviewPrefs, profile.userId, profile.grade)
    }
    val reviewDay = currentReviewDay()
    val schedule = if (onOpenScheduledReview != null) {
        reviewPrefs.all
    } else emptyMap<String, Any>()
    val catalog = remember { PracticeCourse.entries.associateBy { it.id } }
    val (academic, practice) = remember(profile.userId, data.evaluations) {
        val grades = data.evaluations.filter { it.kaleSnapshot().isAcademicFor(profile.userId) }
        grades to KaleVerifiedEvidenceSnapshot.progress(
            profile.userId, data.evaluations.asSequence().map { it.kaleSnapshot() }, catalog.keys
        )
    }
    val passedTopics = remember(academic) {
        academic.filter { it.passed }.mapTo(mutableSetOf()) { it.topicId }
    }
    val historyPage = rememberSaveable(profile.userId, profile.grade, academic.size) { mutableIntStateOf(0) }
    val averageGrade = remember(academic) { academic.takeIf { it.isNotEmpty() }?.map { it.grade }?.average() }
    val last14Days = remember {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayLabel = SimpleDateFormat("dd", Locale.US)
        (13 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            sdf.format(cal.time) to dayLabel.format(cal.time)
        }
    }

    val progressState = androidx.compose.runtime.key(profile.userId, profile.grade) {
        androidx.compose.foundation.lazy.rememberLazyListState()
    }
    LazyColumn(
        state = progressState,
        modifier = Modifier.fillMaxSize().testTag("progress_scroll"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Tu progreso académico",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Evolución real de tu perfil, calificaciones (0.0 – 5.0), racha e historial de EduCoins.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Streak Calendar & Protectors (Zero-guilt design)
        item {
            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = MentiCoral, modifier = Modifier.size(28.dp))
                            Column {
                                Text("${profile.streakDays} días de racha", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("Mejor racha: ${profile.longestStreak} días", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("${profile.streakProtectors} prot.", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Text("Actividad últimos 14 días", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        last14Days.forEach { (dateKey, dayNum) ->
                            val active = dateKey in profile.activeDates
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = dayNum,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Sin presión: si alguna vez descansas y se reinicia tu racha, conservas intactos tus EduCoins, logros, temas y evolución de tu mascota.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Adaptive Learning Profile Evolution Bars
        item {
            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (data.hasEducationalProfile) {
                        Text("Tu perfil educativo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Consulta tus resultados y recomendaciones en Perfil. Puedes repetir el recorrido cuando quieras.")
                        return@Column
                    }
                    val primary = LearningApproach.fromKey(profile.primaryApproach)
                    Text("Perfil adaptativo en evolución", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Enfoque predominante actual: ${primary.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    val sortedScores = profile.approachScores.entries.sortedByDescending { it.value }
                    sortedScores.forEach { (key, score) ->
                        val ap = LearningApproach.fromKey(key)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(ap.shortTitle, style = MaterialTheme.typography.labelMedium)
                                Text("$score%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (score / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // A portable calendar can arrive before any local attempt.
        if (onOpenScheduledReview != null) {
            PracticeSchedule.calendar(reviewOwner, schedule, practice.keys).forEach { (course, due) ->
                item(key = "calendar_${course.id}") {
                    MentiCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp)) {
                            Text(course.title, fontWeight = FontWeight.Bold)
                            ReviewDate(course, due, reviewDay, onOpenScheduledReview)
                        }
                    }
                }
            }
        }

        if (practice.isNotEmpty()) {
            item {
                MentiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Prácticas con Mochi", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Estos intentos ayudan a elegir tu próxima práctica. No cambian tu promedio ni otorgan EduCoins.",
                            style = MaterialTheme.typography.bodyMedium)
                        if (onOpenPractice != null) {
                            val review = remember(profile.userId, practice) {
                                KaleVerifiedEvidenceSnapshot.nextReview(profile.userId, practice.values.map { it.latest })
                            }
                            if (review == null) {
                                Text(
                                    "Acertaste todos los retos en el último intento de cada práctica registrada.",
                                    modifier = Modifier.testTag("progress_review_complete")
                                )
                                val dates = practice.keys.map { id ->
                                    val key = PracticeSchedule.dueKey(catalog.getValue(id), reviewOwner)
                                    PracticeSchedule.day(schedule[key])
                                }
                                val available = dates.count { PracticeSchedule.isDue(it, reviewDay) }
                                val scheduled = dates.count { it > reviewDay }
                                if (available > 0) {
                                    Text(
                                        if (available == 1) "Ya puedes hacer un repaso programado."
                                        else "Ya puedes hacer $available repasos programados.",
                                        modifier = Modifier.testTag("progress_available_reviews")
                                    )
                                }
                                if (scheduled > 0) {
                                    Text(
                                        if (scheduled == 1) "Tienes un repaso programado para más adelante."
                                        else "Tienes $scheduled repasos programados para más adelante.",
                                        modifier = Modifier.testTag("progress_future_reviews")
                                    )
                                }
                            } else {
                                val recent = practice.entries.first()
                                val previous = recent.value.previous
                                if (previous != null && previous.correct < previous.total &&
                                    recent.value.latest.correct == recent.value.latest.total) {
                                    Text("Acertaste todos los retos de ${catalog.getValue(recent.key).title}. Ahora puedes repasar ${review.course.title}.",
                                        modifier = Modifier.testTag("progress_review_transition"))
                                }
                                Text("En ${review.course.title} acertaste ${review.correct} de ${review.total} retos en tu último intento.",
                                    modifier = Modifier.testTag("progress_review_reason"))
                                val nextDay = PracticeSchedule.day(schedule[PracticeSchedule.dueKey(review.course, reviewOwner)])
                                if (nextDay == reviewDay + 1) {
                                    Text("Puedes practicar ahora. El próximo repaso de ${review.course.title} está programado para mañana.",
                                        modifier = Modifier.testTag("progress_review_tomorrow"))
                                }
                                review.guidance?.let { guidance ->
                                    Text(guidance, modifier = Modifier.testTag("progress_review_guidance"))
                                }
                                androidx.compose.material3.Button(
                                    onClick = { onOpenPractice(review.course.id) },
                                    modifier = Modifier.fillMaxWidth().testTag("progress_review_${review.course.id}")
                                ) { Text("Repasar ${review.course.title} con Mochi") }
                            }
                        }
                        practice.forEach { (id, result) ->
                            Column {
                                Text(catalog.getValue(id).title, fontWeight = FontWeight.Bold)
                                val attempts = if (result.attempts == 1) "1 intento" else "${result.attempts} intentos"
                                Text("Último resultado: ${result.latest.correct} de ${result.latest.total} aciertos · $attempts",
                                    modifier = Modifier.testTag("practice_progress_$id"))
                                result.latest.recordedMethod?.let { method ->
                                    Text("Último método · ${method.label}", modifier = Modifier.testTag("practice_method_$id"))
                                }
                                val course = catalog.getValue(id)
                                val due = PracticeSchedule.day(schedule[PracticeSchedule.dueKey(course, reviewOwner)])
                                if (onOpenScheduledReview != null) {
                                    ReviewDate(course, due, reviewDay, onOpenScheduledReview)
                                }
                                result.previous?.let { previous ->
                                    val method = previous.recordedMethod?.let { " · ${it.label}" }.orEmpty()
                                    Text("Intento anterior · ${previous.correct} de ${previous.total} aciertos$method",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.testTag("practice_previous_$id"))
                                    if (previous.correct < previous.total && result.latest.correct == result.latest.total) {
                                        val reminder = if (due == reviewDay + 1)
                                            " Mañana vuelve a intentarlo sin mirar los apuntes." else ""
                                        Text("En el nuevo intento acertaste todos los retos de ${course.title}.$reminder",
                                            modifier = Modifier.testTag("practice_recovered_$id"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Colombian Academic Evaluations Summary (0.0 – 5.0)
        item {
            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Rendimiento académico", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Mínimo actual de ${String.format(Locale.US, "%.1f", profile.passingGrade)} sobre 5. Cada intento conserva su resultado original.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (averageGrade != null) {
                            ColombianGradeBadge(grade = averageGrade, passingGrade = profile.passingGrade,
                                modifier = Modifier.testTag("academic_average"))
                        }
                    }

                    if (academic.isEmpty()) {
                        Text(
                            text = "Aún no tienes evaluaciones registradas. Completa tu primera lección o examen para ver tu historial.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val pageSize = 8
                        val lastPage = academic.lastIndex / pageSize
                        val page = historyPage.intValue.coerceIn(0, lastPage)
                        val start = page * pageSize
                        val end = minOf(start + pageSize, academic.size)
                        if (lastPage > 0) {
                            Text("Evaluaciones ${start + 1} a $end de ${academic.size}",
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton(onClick = { historyPage.intValue = page - 1 },
                                    enabled = page > 0, modifier = Modifier.testTag("history_previous")) {
                                    Text("Anterior")
                                }
                                TextButton(onClick = { historyPage.intValue = page + 1 },
                                    enabled = page < lastPage, modifier = Modifier.testTag("history_next")) {
                                    Text("Siguiente")
                                }
                            }
                        }
                        academic.subList(start, end).forEach { ev ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp).semantics(mergeDescendants = true) {},
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ev.topicTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${EvaluationType.fromKey(ev.evaluationType).label} · ${ev.correctCount}/${ev.totalCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(if (ev.passed) "Aprobado" else "Por reforzar",
                                            style = MaterialTheme.typography.labelMedium)
                                        val course = catalog[ev.topicId]
                                        if (onOpenPractice != null && course != null && ev.topicId !in passedTopics) {
                                            practice[course.id]?.latest?.let { latest ->
                                                Text("Última práctica con Mochi · ${latest.correct} de ${latest.total} aciertos. Tu nota se conserva.",
                                                    modifier = Modifier.testTag("history_feedback_${ev.id}"),
                                                    style = MaterialTheme.typography.bodySmall)
                                                if (latest.correct < latest.total) {
                                                    latest.guidanceFor(profile.userId, course)?.let { guidance ->
                                                        Text("Mochi Profesor · $guidance",
                                                            modifier = Modifier.testTag("history_guidance_${ev.id}"),
                                                            style = MaterialTheme.typography.bodyMedium)
                                                    }
                                                }
                                            }
                                            TextButton(
                                                onClick = { onOpenPractice(course.id) },
                                                modifier = Modifier.testTag("history_practice_${ev.id}")
                                            ) {
                                                Text("Practicar ${course.title}")
                                            }
                                        }
                                    }
                                    ColombianGradeBadge(grade = ev.grade, passingGrade = profile.passingGrade, passed = ev.passed)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Badges & Achievements
        item {
            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MentiAmber)
                        Text(
                            text = "Insignias (${profile.unlockedBadges.size}/${BadgesCatalog.all.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BadgesCatalog.all.forEach { badge ->
                            val unlocked = badge.id in profile.unlockedBadges
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (unlocked) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (unlocked) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MentiEmerald, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = badge.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. EduCoins Ledger (Transparent anti-duplication history)
        item {
            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Historial de EduCoins", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = MentiAmber, modifier = Modifier.size(18.dp))
                            Text("${profile.eduCoins}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (data.transactions.isEmpty()) {
                        Text(
                            text = "Aquí aparecen los movimientos confirmados de tu saldo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        data.transactions.take(10).forEach { tx ->
                            val isEarn = tx.txType == "earn"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tx.reason, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Text(
                                    text = "${if (isEarn) "+" else "-"}${tx.amount}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isEarn) MentiEmerald else Color(0xFFE11D48)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ReviewDate(course: PracticeCourse, due: Long, today: Long, open: (String) -> Unit) {
    val notice = PracticeSchedule.notice(due, today) ?: return
    Text(notice, modifier = Modifier.testTag("progress_schedule_${course.id}"))
    if (PracticeSchedule.isDue(due, today)) {
        androidx.compose.material3.TextButton(
            onClick = { open(course.id) },
            modifier = Modifier.testTag("progress_due_${course.id}")
        ) { Text("Abrir repaso programado de ${course.title}") }
    }
}
