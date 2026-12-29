package com.example.ui.screens

import com.example.domain.pedagogy.kaleSnapshot
import com.example.domain.pedagogy.latestVerifiedId
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AssistChip
import com.example.ui.components.KianiPrimaryButton as Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DailyMissionsCatalog
import com.example.data.model.EvaluationType
import com.example.data.model.LearningApproach
import com.example.data.model.LearningTopic
import com.example.ui.components.MentiCard
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.OfflineLessonReader
import com.example.ui.components.optionalReview
import com.example.ui.components.reminderLabel
import com.example.ui.components.WATER_CYCLE_REMINDER_LABEL
import com.example.ui.components.OpenMaicVerifiedWaterCycle
import com.example.ui.components.rememberLessonMedia
import com.example.domain.pedagogy.LocalLearningRecommendation
import com.example.domain.pedagogy.KaleProfileAdvice
import com.example.ui.components.OfflineLearningLibrary
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import com.example.domain.pedagogy.PracticeSchedule
import com.example.ui.components.currentReviewDay
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.KaleMethod
import com.example.ui.components.VerifiedMathPractice
import com.example.domain.pedagogy.KaleVerifiedEvidenceSnapshot
import java.text.Normalizer
import com.example.ui.components.TopicDiscoveryCard
import com.example.ui.components.PetAvatarView
import com.example.ui.components.TopGamificationStrip
import com.example.ui.viewmodel.DashboardData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomeScreen(
    data: DashboardData,
    generatingTopics: Boolean,
    surpriseDismissed: Boolean,
    onGenerateTopics: (String) -> Unit,
    onOpenPetWorld: () -> Unit,
    onOpenProgress: () -> Unit,
    onStartLesson: (LearningTopic, Int, EvaluationType) -> Unit,
    onStartMinigame: (LearningTopic) -> Unit,
    onDismissEvolution: () -> Unit,
    onPostponeSurprise: () -> Unit,
    onRetrySync: () -> Unit = {},
    lessonAdvice: (suspend (String) -> KaleProfileAdvice?)? = null,
    sharedSpeed: androidx.compose.runtime.MutableState<Float>? = null,
    onRecordVerifiedPractice: (suspend (PracticeCourse, KaleMethod, Int, Int, String) -> Result<Unit>)? = null,
    onOpenScheduledReview: ((String) -> Unit)? = null,
    onRestoreTopic: ((String, String) -> Unit)? = null,
    onOpenPractice: ((String) -> Unit)? = null
) {
    val profile = data.profile ?: return
    val reviewPrefs = androidx.compose.ui.platform.LocalContext.current
        .getSharedPreferences(PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
    val reviewOwner = remember(reviewPrefs, profile.userId, profile.grade) {
        PracticeSchedule.owner(reviewPrefs, profile.userId, profile.grade)
    }
    val coursesById = remember { PracticeCourse.entries.associateBy { it.id } }
    val practice = remember(profile.userId, data.evaluations, onOpenPractice != null) {
        if (onOpenPractice == null) null else KaleVerifiedEvidenceSnapshot.homePractice(
            profile.userId, data.evaluations.asSequence().map { it.kaleSnapshot() }
        )
    }
    val recent = practice?.recent
    val review = practice?.additionalReview
    val schedule = if (onOpenPractice == null) emptyMap<String, Any>() else
        rememberReviewDates(reviewPrefs, reviewOwner)
    val pinKey = "$reviewOwner:mock_review"
    val savedReview = if (onOpenPractice != null) rememberMockReview(reviewPrefs, pinKey) else null
    val pinnedCourse = savedReview?.course
    val pinnedMethod = savedReview?.method
    val pin = savedReview?.encoded
    var activePin by rememberSaveable(pinKey, pin) { mutableStateOf<String?>(null) }
    val pinIdentity = "$pinKey:$pin"
    if (pinnedCourse != null && pinnedMethod != null && activePin == pinIdentity) {
        androidx.compose.runtime.key(pinIdentity) {
            VerifiedMathPractice(
                reviewOwner, pinnedMethod.strategy, pet = data.pet, course = pinnedCourse,
                onExit = { activePin = null }, sharedSpeed = sharedSpeed,
                recommendationNotice = "Guardaste este repaso tras el simulacro. La práctica se evalúa por separado.",
                latestVerifiedId = data.evaluations.latestVerifiedId(profile.userId, pinnedCourse),
                pinnedReview = true,
                onRecordEvidence = onRecordVerifiedPractice
            )
        }
        return
    }
    val reviewDay = currentReviewDay()
    val reminders = PracticeSchedule.homeReviews(reviewOwner, schedule, reviewDay,
        setOfNotNull(recent?.topicId?.removePrefix("verified_"), review?.course?.id))
    val dueCourses = reminders.pending
    val openReminder = onOpenScheduledReview ?: onOpenPractice
    val focusManager = LocalFocusManager.current
    val pet = data.pet
    var topicsInput by rememberSaveable { mutableStateOf("") }
    var queuedTopics by rememberSaveable { mutableStateOf(arrayListOf<String>()) }

    var showAllSubjects by rememberSaveable { mutableStateOf(false) }
    val quickSuggestions = listOf(
        "Derecho constitucional", "Literatura", "Lengua castellana",
        "Matemáticas", "Álgebra", "Español", "Inglés", "Japonés",
        "Ciencias naturales", "Ciencias sociales", "Filosofía", "Saber 11"
    )

    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val completedMissionsToday = if (profile.completedMissionsDate == today) {
        profile.completedMissionIds
    } else emptyList()
    val dailyDone = if (profile.lastActiveDate == today) profile.dailyLessonsCompleted else 0L
    val dailyProgress = (dailyDone.toFloat() / profile.dailyGoalLessons.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val dueReviewTopics = remember(data.topics, today) {
        data.topics.filter { it.dueForReview() }
    }
    val specialMission = false
    val surpriseCandidate = remember(data.topics, surpriseDismissed, specialMission) {
        if (surpriseDismissed) null else data.topics.firstOrNull { it.completedLessons > 0L }
            ?: data.topics.firstOrNull().takeIf { specialMission }
    }

    var reviewCourseId by rememberSaveable(profile.userId, profile.grade,
        saver = practiceCourseIdSaver(profile.userId, profile.grade)
    ) { mutableStateOf<String?>(null) }
    val lessonStates = androidx.compose.runtime.key(profile.userId, profile.grade) {
        rememberSaveableStateHolder()
    }
    var pausedLessons by androidx.compose.runtime.key(profile.userId, profile.grade) {
        rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    }
    val waterDate = PracticeSchedule.day(schedule[PracticeSchedule.dueKey(PracticeCourse.WATER, reviewOwner)])
    val cycleStates = androidx.compose.runtime.key(reviewOwner, waterDate) { rememberSaveableStateHolder() }
    var readingCycle by rememberSaveable(profile.userId, profile.grade) { mutableStateOf(false) }
    val openCycle = {
        readingCycle = true
        reviewCourseId = PracticeCourse.WATER.id
    }
    fun closeReview() {
        readingCycle = false
        reviewCourseId = null
    }
    val activeCourse = reviewCourseId?.let { coursesById[it] }
    val cycle = activeCourse == PracticeCourse.WATER && readingCycle
    val cycleDue = PracticeSchedule.isDue(waterDate, reviewDay)
    if (cycle && !cycleDue) androidx.compose.runtime.LaunchedEffect(waterDate) { closeReview() }
    val lessonId = if (cycle) OpenMaicVerifiedWaterCycle.card.id else activeCourse?.optionalReview()?.lessonId
    if (onOpenPractice != null && activeCourse != null && lessonId != null && (!cycle || cycleDue)) {
        val readerStates = if (cycle) cycleStates else lessonStates
        val lessonKey = activeCourse.progressScope(profile.userId) + ":" + profile.grade + ":" + lessonId +
            if (cycle) ":scheduled:${schedule[PracticeSchedule.dueKey(activeCourse, reviewOwner)]}" else ""
        Dialog(
            onDismissRequest = { closeReview() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(Modifier.fillMaxSize()) {
                readerStates.SaveableStateProvider(lessonKey) {
                    OfflineLessonReader(
                        id = lessonId,
                        recallFirst = cycle,
                        narrationSpeed = sharedSpeed,
                        preferredMedia = rememberLessonMedia(activeCourse.id, lessonAdvice),
                        onExit = { closeReview() },
                        onPausePractice = { label ->
                            // The scheduled water cycle has its own date-specific reader.
                            if (!cycle) pausedLessons = pausedLessons + (activeCourse.id to label)
                        },
                        returnLabel = "Volver a Inicio",
                        onPracticeWithMochi = { onOpenPractice(activeCourse.id) },
                        onCompletedExit = {
                            if (!cycle) pausedLessons = pausedLessons - activeCourse.id
                            readerStates.removeState(lessonKey)
                            closeReview()
                        }
                    )
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding().testTag("home_scroll"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Gamification Bar (Streak, XP/Level, EduCoins)
        item {
            TopGamificationStrip(
                profile = profile,
                onStreakClick = onOpenProgress,
                onCoinsClick = onOpenPetWorld
            )
        }

        if (onOpenPractice != null && lessonAdvice != null && data.hasEducationalProfile &&
            recent == null && review == null && savedReview == null && dueCourses.isEmpty() &&
            PracticeCourse.entries.none { PracticeSchedule.dueKey(it, reviewOwner) in schedule }
        ) {
            item(key = "first-practice-$reviewOwner") {
                FirstPracticeSuggestion(lessonAdvice, onOpenPractice)
            }
        }

        if (data.partialSyncWarnings.isNotEmpty()) {
            item {
                MentiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sincronización pendiente", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Algunos datos todavía no se han actualizado. Puedes seguir consultando la información disponible.", style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = onRetrySync, modifier = Modifier.testTag("home_retry_sync")) { Text("Reintentar") }
                    }
                }
            }
        }

        if (onRestoreTopic != null && data.hiddenTopics.isNotEmpty()) {
            item(key = "hidden_topics") {
                MentiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Temas ocultos", style = MaterialTheme.typography.titleMedium)
                        Text("Recupera un tema con tus avances y ábrelo en Aprender.")
                        data.hiddenTopics.entries.sortedBy { it.value }.forEach { (id, title) ->
                            TextButton(
                                onClick = { onRestoreTopic(profile.userId, id) },
                                enabled = !generatingTopics,
                                modifier = Modifier.testTag("home_restore_$id")
                            ) { Text("Recuperar $title") }
                        }
                    }
                }
            }
        }

        val supportTopic = data.topics.firstOrNull { it.id == data.stagnationTopicId }
        if (supportTopic != null) {
            item {
                MentiCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Probemos otra forma de aprender", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val pending = remember(supportTopic.id, supportTopic.localReviewIndices) {
                            supportTopic.pendingReviewCount()
                        }
                        val guidance = when (pending) {
                            0 -> "Refuerza ${supportTopic.title} con una actividad adaptada."
                            1 -> "${supportTopic.title} · 1 reto pendiente. Empezarás por él."
                            else -> "${supportTopic.title} · $pending retos pendientes. Empezarás por ellos."
                        }
                        Text(guidance, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.testTag("home_review_guidance"))
                        val following = remember(data.topics, supportTopic.id) {
                            LocalLearningRecommendation.reviewTopic(data.topics.filterNot { it.id == supportTopic.id })
                        }
                        if (following != null) {
                            Text("Después puedes repasar ${following.title}.",
                                modifier = Modifier.testTag("home_next_review"),
                                style = MaterialTheme.typography.bodyMedium)
                        }
                        Button(onClick = { onStartLesson(supportTopic, 0, EvaluationType.MINITEST_ADAPTATIVO) }, modifier = Modifier.testTag("home_adaptive_support")) {
                            Text("Reforzar este tema")
                        }
                    }
                }
            }
        }

        // 2. Greeting + Daily Progress Card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("¡Hola, ${profile.nickname}!", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
                        Text("¿Qué descubrimos hoy?", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (pet != null) PetAvatarView(pet = pet, size = 76.dp)
                }
                Spacer(modifier = Modifier.height(4.dp))
                MentiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Progreso diario",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$dailyDone / ${profile.dailyGoalLessons} lecciones",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { dailyProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }

        if (pinnedCourse != null && pinnedMethod != null) {
            item {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("Repaso del simulacro · ${pinnedCourse.title}", style = MaterialTheme.typography.titleMedium)
                    Text("KALE recomienda ${pinnedMethod.label}.")
                    Button(onClick = { activePin = pinIdentity }, modifier = Modifier.testTag("home_mock_review")) {
                        Text("Practicar con Mochi")
                    }
                    TextButton(onClick = {
                        reviewPrefs.edit().remove(pinKey).apply()
                    }, modifier = Modifier.testTag("home_mock_remove")) { Text("Quitar de Inicio") }
                }
            }
        }

        if (onOpenPractice != null) {
            pausedLessons.forEach { (id, label) ->
                val paused = coursesById[id] ?: return@forEach
                item(key = "paused_lesson_$id") {
                    OutlinedButton(
                        onClick = {
                            readingCycle = false
                            reviewCourseId = id
                        },
                        modifier = Modifier.fillMaxWidth().testTag("home_resume_lesson_$id")
                    ) { Text("${paused.title} · $label") }
                }
            }
        }

        if (recent != null && onOpenPractice != null) {
            val course = coursesById.getValue(recent.topicId.removePrefix("verified_"))
            item {
                MentiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tu última práctica", style = MaterialTheme.typography.labelLarge)
                        Text(course.title, style = MaterialTheme.typography.titleLarge)
                        Text("Aciertos: ${recent.correct} de ${recent.total}",
                            modifier = Modifier.testTag("home_recent_score"))
                        practice?.previous?.let { previous ->
                            Text("Intento anterior en este tema: ${previous.correct} de ${previous.total}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.testTag("home_previous_score"))
                        }
                        val due = PracticeSchedule.day(schedule[PracticeSchedule.dueKey(course, reviewOwner)])
                        PracticeSchedule.notice(due, reviewDay)?.let { notice ->
                            Text(notice, modifier = Modifier.testTag("home_review_date"))
                            if (recent.correct < recent.total && due > reviewDay) {
                                Text("Puedes reforzar este tema ahora sin esperar al próximo repaso.",
                                    modifier = Modifier.testTag("home_review_now"))
                            }
                        }
                        recent.guidanceFor(profile.userId, course)?.let { guidance ->
                            Text(guidance.removePrefix("${course.title} · "),
                                modifier = Modifier.testTag("home_recent_guidance"))
                        }
                        Button(onClick = { onOpenPractice(course.id) },
                            modifier = Modifier.testTag("home_repeat_${course.id}")) {
                            Text(if (recent.correct < recent.total && practice?.additionalReview == null)
                                "Repasar ${course.title} con Mochi" else "Volver a practicar con Mochi")
                        }
                        if (course in reminders.onCards && openReminder != null) {
                            ScheduledReviewButton(course, openReminder, openCycle)
                        }
                        if (recent.correct < recent.total) {
                            HomeReviewLesson(course) { reviewCourseId = course.id }
                        }
                    }
                }
            }
        }

        if (review != null && onOpenPractice != null) {
            item {
                MentiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Mochi te recomienda repasar", style = MaterialTheme.typography.labelLarge)
                        Text(review.course.title, style = MaterialTheme.typography.titleLarge)
                        Text("En tu último intento acertaste ${review.correct} de ${review.total}.",
                            modifier = Modifier.testTag("home_review_score"))
                        Button(onClick = { onOpenPractice(review.course.id) },
                            modifier = Modifier.testTag("home_review_${review.course.id}")) {
                            Text("Empezar repaso")
                        }
                        if (review.course in reminders.onCards && openReminder != null) {
                            ScheduledReviewButton(review.course, openReminder, openCycle)
                        }
                        HomeReviewLesson(review.course) { reviewCourseId = review.course.id }
                    }
                }
            }
        }

        if (openReminder != null && dueCourses.isNotEmpty()) {
            item {
                val level = com.example.data.model.EducationLevels.labels[profile.grade] ?: profile.grade
                val heading = if (dueCourses.size == 1) "1 repaso pendiente" else "${dueCourses.size} repasos pendientes"
                Text(listOf(heading, level).filter { it.isNotBlank() }.joinToString(" · "),
                    modifier = Modifier.testTag("home_due_heading"), style = MaterialTheme.typography.titleMedium)
            }
            dueCourses.forEach { course ->
                item(key = "home_due_${course.id}") {
                    ScheduledReviewButton(course, openReminder, openCycle)
                }
            }
        }

        // 8. Continue Next Topic Quick Card
        val nextTopic = data.topics.firstOrNull { it.completedLessons < it.totalLessons }
        if (nextTopic != null) {
            item {
                val nextLessonIdx = nextTopic.completedLessons.toInt().coerceAtMost((nextTopic.totalLessons - 1L).coerceAtLeast(0L).toInt())
                MentiCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "TU PRÓXIMA LECCIÓN",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = nextTopic.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${nextTopic.subject} · ${nextTopic.completedLessons}/${nextTopic.totalLessons} lecciones",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onStartLesson(nextTopic, nextLessonIdx, EvaluationType.QUIZ_LECCION) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_continue_lesson_button")
                            ) {
                                Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Estudiar")
                            }
                            OutlinedButton(
                                onClick = { onStartMinigame(nextTopic) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("home_play_minigame_button")
                            ) {
                                Icon(imageVector = Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Minijuego")
                            }
                        }
                    }
                }
            }
        }

        // 3. Adaptive Profile Evolution Banner
        if (profile.evolutionNotice.isNotBlank()) {
            item {
                AnimatedVisibility(visible = true) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = profile.evolutionNotice,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissEvolution) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cerrar aviso"
                                )
                            }
                        }
                    }
                }
            }
        }

        if (onOpenPractice != null) {
            item { PrivateTopicPicker(profile.userId, onOpenPractice, onGenerateTopics) }
        } else {
            item {
                TopicDiscoveryCard(userId = profile.userId, age = profile.age,
                    existingTitles = data.topics.map { it.title }, generating = generatingTopics,
                    onChoose = onGenerateTopics)
            }

            // 4. MAIN HERO BOX: "¿Qué quieres aprender hoy?" (Multi-topic AI organizer)
            item {
                MentiCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surface,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.home_what_to_learn),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Elige una materia o cuéntanos qué no entendiste en clase.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = topicsInput,
                                onValueChange = { topicsInput = it },
                                enabled = !generatingTopics,
                                placeholder = { Text(stringResource(R.string.home_topics_placeholder)) },
                                shape = RoundedCornerShape(16.dp),
                                maxLines = 3,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_topics_input")
                            )
                            Surface(
                                onClick = {
                                    val cleaned = topicsInput.trim()
                                    if (!generatingTopics && cleaned.isNotBlank() && cleaned !in queuedTopics) {
                                        queuedTopics = ArrayList(queuedTopics + cleaned)
                                        topicsInput = ""
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .size(54.dp)
                                    .testTag("home_add_topic_chip_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Añadir tema a la lista",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        if (queuedTopics.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                queuedTopics.forEach { item ->
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = item,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            IconButton(
                                                onClick = { queuedTopics = ArrayList(queuedTopics - item) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Quitar $item",
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Colombian 10th/11th grade quick suggestion chips
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            (if (showAllSubjects) quickSuggestions else quickSuggestions.take(4)).forEach { suggestion ->
                                AssistChip(
                                    onClick = {
                                        if (!generatingTopics && suggestion !in queuedTopics) {
                                            queuedTopics = ArrayList(queuedTopics + suggestion)
                                        }
                                    },
                                    label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        TextButton(onClick = { showAllSubjects = !showAllSubjects }) {
                            Text(if (showAllSubjects) "Ver menos materias" else "Explorar más materias")
                        }

                        val combinedInput = buildList {
                            addAll(queuedTopics)
                            if (topicsInput.isNotBlank()) add(topicsInput.trim())
                        }.joinToString("\n")

                        Button(
                            onClick = {
                                if (combinedInput.isNotBlank()) {
                                    focusManager.clearFocus()
                                    onGenerateTopics(combinedInput)
                                    queuedTopics = arrayListOf()
                                    topicsInput = ""
                                }
                            },
                            enabled = combinedInput.isNotBlank() && !generatingTopics,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("home_generate_path_button")
                        ) {
                            if (generatingTopics) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Organizando tu ruta con IA...")
                            } else {
                                Icon(imageVector = Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.home_generate_path),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Virtual Pet Companion Card (with live AI dialogue & 1-tap World entry)
        if (pet != null) {
            item {
                MentiCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            PetAvatarView(pet = pet, size = 78.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = pet.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Text(
                                            text = pet.petStage.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = "“${pet.lastDialogue}”",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenPetWorld,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_pet_world_button")
                            ) {
                                Icon(imageVector = Icons.Rounded.Pets, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mi mochi")
                            }
                        }
                    }
                }
            }
        }

        // 6. Surprise Challenge Card announced by Pet (brief, postponable, no penalty!)
        if (surpriseCandidate != null) {
            item {
                MentiCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "¡Misión sorpresa de ${pet?.name ?: "tu mascota"}!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = "«¿Recuerdas lo que aprendimos en “${surpriseCandidate.title}”? Hagamos un reto rápido de 4 preguntas. Si prefieres, puedes aplazarlo sin problema.»",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    onStartLesson(surpriseCandidate, 0, EvaluationType.EXAMEN_SORPRESA)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("accept_surprise_exam_button")
                            ) {
                                Text("¡Aceptar (+35 EduCoins)!")
                            }
                            TextButton(
                                onClick = onPostponeSurprise,
                                modifier = Modifier.testTag("postpone_surprise_exam_button")
                            ) {
                                Icon(imageVector = Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Aplazar")
                            }
                        }
                    }
                }
            }
        }

        // 7. Spaced Repetition Active Recall Banner
        if (dueReviewTopics.isNotEmpty()) {
            item {
                val firstDue = dueReviewTopics.first()
                MentiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Repaso espaciado listo (+30 EduCoins)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Refuerza “${firstDue.title}” con ejemplos nuevos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onStartLesson(firstDue, 0, EvaluationType.REPASO_ESPACIADO) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("start_spaced_review_button")
                        ) {
                            Text("Repasar")
                        }
                    }
                }
            }
        }

        // 9. Daily Missions Card
        item {
            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Misiones diarias",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    DailyMissionsCatalog.missions.forEach { mission ->
                        val done = mission.id in completedMissionsToday
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (done) "Completada" else "Pendiente",
                                tint = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mission.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = mission.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "+${mission.rewardCoins}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

private fun topicSearchKey(value: String) = Normalizer.normalize(value.trim().lowercase(), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrivateTopicPicker(owner: String, openPractice: (String) -> Unit, addLesson: (String) -> Unit) {
    var query by rememberSaveable(owner) { mutableStateOf("") }
    val key = topicSearchKey(query)
    val courses = PracticeCourse.entries.filter { key in topicSearchKey(it.title + " " + it.subject) }
    val lessons = OfflineLearningLibrary.cards.filter { key in topicSearchKey(it.title + " " + it.area) }
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("¿Qué quieres aprender hoy?", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(query, { query = it.take(80) }, singleLine = true,
                label = { Text("Buscar tema o materia") },
                modifier = Modifier.fillMaxWidth().testTag("home_topic_search"))
            if (courses.isNotEmpty()) {
                Text("Practicar con Mochi", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    courses.forEach { course ->
                        AssistChip(onClick = { openPractice(course.id) }, label = { Text(course.title) },
                            modifier = Modifier.testTag("home_practice_${course.id}"))
                    }
                }
            }
            if (lessons.isNotEmpty()) {
                Text("Añadir a Aprender", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    lessons.forEach { card ->
                        AssistChip(onClick = { addLesson(card.title) }, label = { Text(card.title) },
                            modifier = Modifier.testTag("home_lesson_${card.id}"))
                    }
                }
            }
            if (courses.isEmpty() && lessons.isEmpty()) {
                Text("No encontramos ese tema. Prueba con otra palabra.")
            }
            if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Ver todos los temas") }
        }
    }
}

@Composable
private fun HomeReviewLesson(course: PracticeCourse, open: () -> Unit) {
    val lesson = course.optionalReview() ?: return
    TextButton(onClick = open, modifier = Modifier.testTag("home_reinforce_${course.id}")) {
        Text(lesson.button)
    }
}

@Composable
private fun ScheduledReviewButton(course: PracticeCourse, open: (String) -> Unit, openCycle: () -> Unit) {
    TextButton(onClick = { open(course.id) },
        modifier = Modifier.fillMaxWidth().testTag("home_due_${course.id}")) {
        Text(course.reminderLabel)
    }
    if (course == PracticeCourse.WATER) {
        TextButton(onClick = openCycle, modifier = Modifier.fillMaxWidth().testTag("home_due_water_cycle")) {
            Text(WATER_CYCLE_REMINDER_LABEL)
        }
    }
}


@Composable
private fun FirstPracticeSuggestion(
    advice: suspend (String) -> KaleProfileAdvice?,
    open: (String) -> Unit
) {
    val course = PracticeCourse.PROBLEM_SOLVING
    var method by remember { mutableStateOf<KaleMethod?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        method = try {
            advice(course.id)?.strategy?.let { KaleMethod.fromStrategy(it, course, false) }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }
    val suggested = method ?: return
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tu primera práctica con Mochi", style = MaterialTheme.typography.titleMedium)
            Text("Según tu diagnóstico, puedes probar el método ${suggested.label} para comparar opciones y resolver una situación cotidiana.",
                modifier = Modifier.testTag("home_first_method"))
            Text("Puedes cambiar de método antes de empezar sin repetir el diagnóstico.",
                style = MaterialTheme.typography.bodySmall)
            Button(onClick = { open(course.id) }, modifier = Modifier.testTag("home_first_practice")) {
                Text(course.title)
            }
        }
    }
}

@Composable
internal fun rememberReviewDates(prefs: android.content.SharedPreferences, owner: String): Map<String, *> {
    val keys = remember(owner) { PracticeCourse.entries.map { PracticeSchedule.dueKey(it, owner) }.toSet() }
    fun read() = prefs.all.filterKeys { it in keys }
    var dates by remember(prefs, owner) { mutableStateOf(read()) }
    androidx.compose.runtime.DisposableEffect(prefs, owner) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
            if (changed == null || changed in keys) dates = read()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        dates = read()
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return dates
}
