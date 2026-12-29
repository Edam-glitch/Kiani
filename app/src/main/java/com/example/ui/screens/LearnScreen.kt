package com.example.ui.screens

import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import com.example.domain.pedagogy.PracticeSchedule
import com.example.domain.pedagogy.PracticeEntry
import com.example.ui.components.currentReviewDay

import com.example.domain.pedagogy.kaleSnapshot
import com.example.domain.pedagogy.latestVerifiedId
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.EvaluationType
import com.example.data.model.LearningTopic
import com.example.ui.components.ColombianGradeBadge
import com.example.ui.components.MasteryBadge
import com.example.ui.components.MentiCard
import com.example.ui.components.VerifiedMathPractice
import com.example.ui.components.optionalReview
import com.example.ui.components.reminderLabel
import com.example.ui.components.WATER_CYCLE_REMINDER_LABEL
import com.example.ui.components.MochiArcade
import com.example.domain.pedagogy.KaleVerifiedEvidenceSnapshot
import com.example.domain.pedagogy.KaleVerifiedPractice
import com.example.domain.pedagogy.KaleProfileAdvice
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.PedagogicalStrategy
import kotlinx.coroutines.CancellationException
import com.example.domain.pedagogy.PracticeCourse
import com.example.ui.viewmodel.DashboardData

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LearnScreen(
    data: DashboardData,
    onStartLesson: (LearningTopic, Int, EvaluationType) -> Unit,
    onStartMinigame: (LearningTopic) -> Unit,
    onDeleteTopic: (String) -> Unit,
    onOpenPetWorld: () -> Unit,
    onGoHomeToAddTopics: () -> Unit,
    sharedSpeed: MutableState<Float>? = null,
    restoredTopic: String? = null,
    onTopicShown: () -> Unit = {},
    requestedPractice: String? = null,
    requestedRecall: Boolean = false,
    onPracticeConsumed: () -> Unit = {},
    connectedRecommendation: (suspend (String) -> KaleProfileAdvice?)? = null,
    privateProfile: Boolean = false,
    onRecordVerifiedPractice: (suspend (PracticeCourse, KaleMethod, Int, Int, String) -> Result<Unit>)? = null
) {
    val profile = data.profile ?: return
    // Dispose the entire learning session together when the student or level changes.
    androidx.compose.runtime.key(profile.userId, profile.grade) {
        LearnSession(data, onStartLesson, onStartMinigame, onDeleteTopic, onOpenPetWorld,
            onGoHomeToAddTopics, sharedSpeed, restoredTopic, onTopicShown, requestedPractice, requestedRecall, onPracticeConsumed,
            connectedRecommendation, privateProfile, onRecordVerifiedPractice)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearnSession(
    data: DashboardData,
    onStartLesson: (LearningTopic, Int, EvaluationType) -> Unit,
    onStartMinigame: (LearningTopic) -> Unit,
    onDeleteTopic: (String) -> Unit,
    onOpenPetWorld: () -> Unit,
    onGoHomeToAddTopics: () -> Unit,
    sharedSpeed: MutableState<Float>?,
    restoredTopic: String?,
    onTopicShown: () -> Unit,
    requestedPractice: String?,
    requestedRecall: Boolean,
    onPracticeConsumed: () -> Unit,
    connectedRecommendation: (suspend (String) -> KaleProfileAdvice?)?,
    privateProfile: Boolean = false,
    onRecordVerifiedPractice: (suspend (PracticeCourse, KaleMethod, Int, Int, String) -> Result<Unit>)?
) {
    val profile = data.profile ?: return
    val reviewPrefs = androidx.compose.ui.platform.LocalContext.current
        .getSharedPreferences(PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
    val reviewOwner = remember(reviewPrefs, profile.userId, profile.grade) {
        PracticeSchedule.owner(reviewPrefs, profile.userId, profile.grade)
    }
    val narrationSpeed = sharedSpeed ?: rememberStudySpeed(profile.userId, profile.grade)
    val listState = rememberLazyListState()
    val practiceState = rememberSaveableStateHolder()
    val pendingLessons = rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    val resumeRequest = rememberSaveable { mutableStateOf<String?>(null) }
    var mockCourse by rememberSaveable(profile.userId, profile.grade,
        saver = mockCourseSaver(profile.userId, profile.grade)
    ) { mutableStateOf<PracticeCourse?>(null) }
    val librarySaver = Saver<Boolean, Any>(
        save = { listOf(profile.userId, profile.grade, it) },
        restore = { restoreLibraryOpen(it, profile.userId, profile.grade) }
    )
    var libraryOpen by rememberSaveable(profile.userId, profile.grade, stateSaver = librarySaver) { mutableStateOf(false) }
    var entry by rememberSaveable(profile.userId, profile.grade,
        stateSaver = Saver<PracticeEntry, Any>(
            save = { listOf(profile.userId, profile.grade, it.name) },
            restore = { saved ->
                val name = restoredLearnValue(saved, profile.userId, profile.grade)
                PracticeEntry.entries.find { it.name == name } ?: PracticeEntry.PRACTICE
            }
        )
    ) { mutableStateOf(PracticeEntry.PRACTICE) }
    var selectedCourse by rememberSaveable(profile.userId, profile.grade,
        saver = practiceCourseIdSaver(profile.userId, profile.grade)
    ) { mutableStateOf<String?>(null) }
    var mangaOpen by rememberSaveable(profile.userId, profile.grade, stateSaver = librarySaver) { mutableStateOf(false) }
    LaunchedEffect(restoredTopic) {
        if (restoredTopic != null) {
            mockCourse = null
            selectedCourse = null
            libraryOpen = false
            mangaOpen = false
            entry = PracticeEntry.PRACTICE
        }
    }
    LaunchedEffect(requestedPractice, requestedRecall) {
        val id = requestedPractice ?: return@LaunchedEffect
        if (PracticeCourse.entries.any { it.id == id }) {
            mockCourse = null
            libraryOpen = false
            mangaOpen = false
            entry = if (requestedRecall) PracticeEntry.REMINDER else PracticeEntry.PRACTICE
            selectedCourse = id
        }
        onPracticeConsumed()
    }
    val verifiedEvidence = remember(data.evaluations, profile.userId) {
        data.evaluations.map { it.kaleSnapshot() }
    }
    val review = remember(profile.userId, verifiedEvidence) {
        KaleVerifiedEvidenceSnapshot.nextReview(profile.userId, verifiedEvidence)
    }
    val today = currentReviewDay()
    val stored = rememberReviewDates(reviewPrefs, reviewOwner)
    val reviewGroups = PracticeSchedule.calendar(reviewOwner, stored)
        .takeWhile { it.date <= today }
        .groupBy({ it.date }, { it.course })
    if (mangaOpen || libraryOpen) {
        val library: @Composable () -> Unit = {
            DiagnosticBankLab(
                onClose = { mangaOpen = false; libraryOpen = false },
                profileId = profile.userId,
                educationGrade = profile.grade.takeIf { it.isNotBlank() },
                openWaterComic = mangaOpen,
                narrationSpeed = narrationSpeed,
                lessonAdvice = connectedRecommendation.takeIf { data.hasEducationalProfile },
                dueCourses = reviewGroups.values.flatten().toSet(),
                pendingLessons = pendingLessons,
                resumeRequest = resumeRequest,
                recommendedLessonId = review?.course?.optionalReview()?.lessonId,
                onMockExam = { target ->
                    libraryOpen = false
                    mangaOpen = false
                    selectedCourse = null
                    entry = PracticeEntry.PRACTICE
                    mockCourse = target
                },
                onPractice = { courseId ->
                    // The lesson is already complete. Practice checks the due date at start.
                    entry = PracticeEntry.PRACTICE
                    selectedCourse = courseId
                    libraryOpen = false
                    mangaOpen = false
                }
            )
        }
        if (mangaOpen) library() else {
            val owner = profile.userId
            practiceState.SaveableStateProvider("library:${owner.length}:$owner:${profile.grade}", library)
        }
        return
    }
    val course = PracticeCourse.entries.firstOrNull { it.id == selectedCourse }
    if (course != null) {
        // The P1 projection is read afresh, scoped by the current account and grade.
        // Only recommendations arrive here; raw evidence never enters the UI.
        // The private P1 can be complete without a legacy diagnostic.
        val needsCheck = data.hasEducationalProfile && connectedRecommendation != null
        val profileFallback = if (data.hasEducationalProfile) PedagogicalStrategy.CONSTRUCTIVISMO
            else KaleVerifiedPractice.recommendation(course, profile)
        // Saving an attempt updates evidence, but must not unmount the result screen.
        var advice by remember(profile.userId, profile.grade, course.id, needsCheck) {
            mutableStateOf<KaleProfileAdvice?>(null)
        }
        var checking by remember(profile.userId, profile.grade, course.id, needsCheck) { mutableStateOf(needsCheck) }
        var lookupFailed by remember(profile.userId, profile.grade, course.id, needsCheck) { mutableStateOf(false) }
        LaunchedEffect(profile.userId, profile.grade, course.id, needsCheck) {
            if (needsCheck) {
                try {
                    advice = connectedRecommendation?.invoke(course.id)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    lookupFailed = true
                } finally {
                    checking = false
                }
            }
        }
        if (checking) {
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Preparando tu práctica con Mochi…")
                LinearProgressIndicator(Modifier.fillMaxWidth())
                OutlinedButton(onClick = { entry = PracticeEntry.PRACTICE; selectedCourse = null }) { Text("Volver") }
            }
            return
        }
        val decision = if (needsCheck) {
            KaleVerifiedPractice.forConfirmedProfile(course, profile.userId, verifiedEvidence, advice)
        } else {
            KaleVerifiedPractice.recommendationFromVerifiedEvidence(course, profile.userId, verifiedEvidence, profileFallback)
        }
        val recommendationNotice = when {
            !decision.usedVerifiedEvidence && advice?.strategy != null ->
                "Mochi usó tu diagnóstico para sugerir este método. Puedes cambiarlo."
            !lookupFailed -> decision.notice
            decision.usedVerifiedEvidence -> "No se pudo consultar tu perfil. ${decision.notice}"
            else -> "No se pudo consultar tu perfil. Puedes elegir el método sin usar el diagnóstico."
        }
        val progress = remember(profile.userId, verifiedEvidence, course) {
            KaleVerifiedEvidenceSnapshot.progress(
                profile.userId, verifiedEvidence.asSequence(), setOf(course.id)
            )[course.id]
        }
        val stateKey = course.progressScope(profile.userId) + ":" + profile.grade
        practiceState.SaveableStateProvider(stateKey) {
            VerifiedMathPractice(
                reviewOwner,
                decision.strategy,
                pet = data.pet,
                onExit = {
                    practiceState.removeState(stateKey)
                    entry = PracticeEntry.PRACTICE
                    selectedCourse = null
                },
                course = course,
                onOpenManga = if (course == PracticeCourse.WATER) { { mangaOpen = true } } else null,
                preferredMedia = decision.preferredMedia,
                recommendationNotice = recommendationNotice,
                latestVerifiedId = data.evaluations.latestVerifiedId(profile.userId, course),
                recovered = progress != null && progress.latest.correct == progress.latest.total &&
                    progress.previous?.let { it.correct < it.total } == true,
                retryGuidance = progress?.latest?.takeIf { it.correct < it.total }?.guidanceFor(profile.userId, course),
                gameForResult = { missed -> MochiArcade.practiceGame(course,
                    data.topics.sumOf { it.completedLessons.coerceAtLeast(0L) }, profile.level, missed) },
                entry = entry,
                onRelatedPractice = { next ->
                    practiceState.removeState(stateKey)
                    entry = PracticeEntry.PRACTICE
                    selectedCourse = next.id
                },
                sharedSpeed = narrationSpeed,
                onRecordEvidence = onRecordVerifiedPractice
            )
        }
        return
    }

    mockCourse?.let { active ->
        androidx.compose.runtime.key(profile.userId, profile.grade, active.id) {
            val pinKey = "$reviewOwner:mock_review"
            TopicMockExam(active, speed = narrationSpeed, practice = { method, back ->
                VerifiedMathPractice(
                    reviewOwner, method.strategy, pet = data.pet,
                    recommendationNotice = "El simulacro no afecta tu nota. Esta práctica se evalúa por separado. Pulsa Volver para consultar el simulacro.",
                    sharedSpeed = narrationSpeed,
                    course = active, onExit = back, onRecordEvidence = onRecordVerifiedPractice
                )
            }, savedReview = rememberMockReview(reviewPrefs, pinKey), pinReview = { review ->
                reviewPrefs.edit().putString(pinKey, review.encoded).apply()
            }) { mockCourse = null }
        }
        return
    }
    val reviewDue = review != null && reviewGroups.values.any { review.course in it }
    val recommendation: @Composable () -> Unit = {
        if (review != null) {
            Text("En tu último intento acertaste ${review.correct} de ${review.total}. Mochi te propone practicar este tema.",
                style = MaterialTheme.typography.bodySmall)
            val lessonId = review.course.optionalReview()?.lessonId
            com.example.ui.components.OfflineLearningLibrary.cards.find { it.id == lessonId }?.let { card ->
                pendingLessons.value[card.id]?.let { progress ->
                    OutlinedButton(
                        onClick = {
                            resumeRequest.value = card.id
                            libraryOpen = true
                        },
                        modifier = Modifier.fillMaxWidth().testTag("learn_resume_recommended")
                    ) { Text("${card.title} · $progress") }
                    if (reviewDue) {
                        Text(
                            "Esta clase no da Koins ni cambia la fecha. Completa la evaluación de ${review.course.title} para actualizar tu agenda.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("learn_pending_review_notice")
                        )
                    }
                }
            }
            review.guidance?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
    val upcoming = PracticeSchedule.nextReview(reviewOwner, stored, today)
    LaunchedEffect(restoredTopic, data.topics) {
        val id = restoredTopic ?: return@LaunchedEffect
        val position = data.topics.indexOfFirst { it.id == id }
        if (position < 0) return@LaunchedEffect
        // Topic cards form the last group, followed only by the bottom spacer.
        androidx.compose.runtime.withFrameNanos { }
        val count = androidx.compose.runtime.snapshotFlow { listState.layoutInfo.totalItemsCount }
            .first { it > data.topics.size }
        listState.scrollToItem(count - 1 - data.topics.size + position)
        onTopicShown()
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().testTag("learn_scroll"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tu ruta de aprendizaje",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Elige un tema y practica a tu ritmo. Puedes cambiar el método.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    onClick = onOpenPetWorld,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.testTag("learn_open_pet_world_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = "Ir a Mundo Mascota",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = data.pet?.name ?: "Mascota",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { libraryOpen = true },
                modifier = Modifier.fillMaxWidth().testTag("learn_open_practice_library")
            ) { Text("Manga y biblioteca de práctica") }
        }

        if (reviewGroups.size > 1) {
            item(key = "review_summary") {
                val total = reviewGroups.values.sumOf { it.size }
                Text("Tienes $total repasos pendientes de ${reviewGroups.size} fechas. Empieza por el más antiguo.",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("learn_review_summary").semantics {
                        liveRegion = LiveRegionMode.Polite
                    })
            }
        }

        reviewGroups.forEach { (date, dueCourses) ->
            item(key = "review_day_$date") {
                val whenDue = when (val days = today - date) {
                    0L -> "Hoy"
                    1L -> "Ayer"
                    else -> "Hace $days días"
                }
                val count = if (dueCourses.size == 1) "1 repaso pendiente" else "${dueCourses.size} repasos pendientes"
                Text("$whenDue · $count", style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.semantics { heading() }.testTag("learn_review_day_$date"))
            }
            items(dueCourses, key = { "scheduled_${it.id}" }) { due ->
                if (due == review?.course) {
                    Column(Modifier.testTag("learn_scheduled_advice_${due.id}")) {
                        recommendation()
                    }
                }
                OutlinedButton(
                    onClick = {
                        entry = PracticeEntry.REMINDER
                        selectedCourse = due.id
                    },
                    modifier = Modifier.fillMaxWidth().testTag("learn_due_${due.id}")
                ) {
                    Text(due.reminderLabel)
                }
                if (due == PracticeCourse.WATER) {
                    OutlinedButton(
                        onClick = {
                            entry = PracticeEntry.WATER_CYCLE_REMINDER
                            selectedCourse = due.id
                        },
                        modifier = Modifier.fillMaxWidth().testTag("learn_due_water_cycle")
                    ) { Text(WATER_CYCLE_REMINDER_LABEL) }
                }
            }
        }

        if (upcoming != null) {
            item(key = "upcoming_review") {
                Column(Modifier.testTag("learn_upcoming_review")) {
                    if (reviewGroups.isEmpty()) {
                        Text("Estás al día con tus repasos", style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.testTag("learn_reviews_current"))
                    }
                    PracticeSchedule.notice(upcoming.date, today)?.let {
                        Text(it, style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.semantics { heading() }.testTag("learn_review_date"))
                    }
                    Text(upcoming.courses.joinToString(" · ") { it.title },
                        modifier = Modifier.testTag("learn_review_courses"),
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Práctica con Mochi", style = MaterialTheme.typography.titleMedium)
                if (review != null && !reviewDue) {
                    recommendation()
                    OutlinedButton(
                        onClick = { selectedCourse = review.course.id },
                        modifier = Modifier.fillMaxWidth().testTag("learn_review_verified")
                    ) { Text("Repasar ${review.course.title}") }
                }
                PracticeCourse.entries.forEach { course ->
                    OutlinedButton(
                        onClick = { selectedCourse = course.id },
                        modifier = Modifier.fillMaxWidth().testTag(
                            if (course == PracticeCourse.PERCENTAGE) "learn_open_verified_math" else "learn_open_${course.id}"
                        )
                    ) { Text(course.title) }
                    PracticeSchedule.laterNotice(reviewOwner, course, stored, today, upcoming?.date)?.let { date ->
                        Text(date, style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("learn_later_${course.id}"))
                    }
                }
            }
        }

        // Weekly / Cumulative Evaluation quick card when user has topics
        if (data.topics.isNotEmpty()) {
            item {
                val targetTopic = data.topics.first()
                MentiCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Quiz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Evaluación semanal acumulativa",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Escala colombiana 0.0 – 5.0 · Verifica tu comprensión real",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onStartLesson(targetTopic, 0, EvaluationType.SEMANAL) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("start_weekly_eval_button")
                        ) {
                            Text("Iniciar")
                        }
                    }
                }
            }
        }

        if (data.topics.isEmpty()) {
            item {
                MentiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Tu ruta está esperando tus primeros temas",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (privateProfile) "Agrega un tema desde Inicio. Si lo habías ocultado, recuperarás tus avances."
                            else "Escribe en Inicio temas como Acción de tutela, Palabras esdrújulas o Ecuaciones cuadráticas y la IA creará tus clases interactivas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onGoHomeToAddTopics,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("learn_empty_go_home_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Agregar temas ahora")
                        }
                    }
                }
            }
        } else {
            items(data.topics, key = { it.id }) { topic ->
                val verifiedCourse = KaleVerifiedPractice.courseForTopic(topic.title, topic.subject)
                TopicPathCard(
                    topic = topic,
                    openMock = verifiedCourse?.let { matched -> { mockCourse = matched } },
                    passingGrade = profile.passingGrade,
                    onStartLesson = onStartLesson,
                    onStartMinigame = onStartMinigame,
                    privateProfile = privateProfile,
                    onDelete = { onDeleteTopic(topic.id) },
                    onOpenVerifiedPractice = verifiedCourse?.let { matched ->
                        { mode ->
                            entry = mode
                            selectedCourse = matched.id
                        }
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicPathCard(
    openMock: (() -> Unit)?,
    topic: LearningTopic,
    passingGrade: Double,
    onStartLesson: (LearningTopic, Int, EvaluationType) -> Unit,
    onStartMinigame: (LearningTopic) -> Unit,
    privateProfile: Boolean,
    onDelete: () -> Unit,
    onOpenVerifiedPractice: ((PracticeEntry) -> Unit)? = null
) {
    MentiCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MasteryBadge(status = topic.statusEnum)
                        if (topic.attemptsCount > 0L) {
                            ColombianGradeBadge(grade = topic.bestGrade, passingGrade = passingGrade)
                        }
                    }
                    Text(
                        text = topic.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${topic.subject} · Nivel de dificultad ${topic.difficultyLevel}/5 · Próximo repaso: cada ${topic.reviewIntervalDays}d",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (privateProfile) {
                    var confirming by remember(topic.id) { mutableStateOf(false) }
                    TextButton(onClick = { confirming = true },
                        modifier = Modifier.testTag("hide_topic_${topic.id}")) { Text("Ocultar") }
                    if (confirming) AlertDialog(
                        onDismissRequest = { confirming = false },
                        title = { Text("¿Ocultar ${topic.title}?") },
                        text = { Text("Se conservarán tus avances y retos pendientes. Para recuperarlo, busca Temas ocultos en Inicio.") },
                        confirmButton = {
                            TextButton(onClick = {
                                confirming = false
                                onDelete()
                            }) { Text("Ocultar tema") }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirming = false }) { Text("Cancelar") }
                        }
                    )
                } else IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar tema",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (privateProfile) {
                val pending = remember(topic.id, topic.localReviewIndices) { topic.pendingReviewCount() }
                if (pending > 0) {
                    Text(if (pending == 1) "Empezarás por el reto pendiente."
                        else "Empezarás por los $pending retos pendientes.",
                        style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = { onStartLesson(topic, 0, EvaluationType.MINITEST_ADAPTATIVO) },
                        modifier = Modifier.fillMaxWidth().testTag("topic_guided_review_${topic.id}")
                    ) { Text("Repasar errores con guía") }
                }
            }

            if (topic.summary.isNotBlank()) {
                Text(
                    text = topic.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (onOpenVerifiedPractice != null) {
                OutlinedButton(
                    onClick = { onOpenVerifiedPractice(PracticeEntry.PRACTICE) },
                    modifier = Modifier.fillMaxWidth().testTag("topic_verified_practice_${topic.id}")
                ) { Text("Practicar con Mochi · contenido verificado") }
                Text(
                    "Práctica sin generación IA ni calificación oficial.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { topic.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            // Stepped Duolingo-inspired Micro-lesson Nodes
            val lessons = topic.lessonTitles.ifEmpty {
                List(topic.totalLessons.toInt()) { "Lección ${it + 1}" }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lessons.forEachIndexed { idx, lessonTitle ->
                    val completed = idx < topic.completedLessons
                    val isNext = idx == topic.completedLessons.toInt()
                    Surface(
                        onClick = { onStartLesson(topic, idx, EvaluationType.QUIZ_LECCION) },
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            completed -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            isNext -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = if (isNext) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lesson_node_${topic.id}_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    completed -> MaterialTheme.colorScheme.secondary
                                    isNext -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (completed) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Completada",
                                            tint = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isNext) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lessonTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = if (completed) "Completada · Toca para practicar" else "Micro-lección 3–7 min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Iniciar lección",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Action chips: Examen de tema, Repaso espaciado, Minijuego IA
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (openMock != null) {
                    OutlinedButton(onClick = openMock,
                        modifier = Modifier.testTag("topic_mock_${topic.id}")) {
                        Text("Simulacro sin nota")
                    }
                }
                OutlinedButton(
                    onClick = { onStartLesson(topic, 0, EvaluationType.EXAMEN_TEMA) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("topic_exam_button_${topic.id}")
                ) {
                    Icon(imageVector = Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Examen")
                }
                OutlinedButton(
                    onClick = {
                        if (onOpenVerifiedPractice != null) onOpenVerifiedPractice(PracticeEntry.TOPIC_REVIEW)
                        else onStartLesson(topic, 0, EvaluationType.REPASO_ESPACIADO)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("topic_review_button_${topic.id}")
                ) {
                    Icon(imageVector = Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(when {
                        privateProfile -> "Práctica espaciada"
                        onOpenVerifiedPractice != null -> "Repaso con Mochi"
                        else -> "Repaso IA"
                    })
                }
                Button(
                    onClick = { onStartMinigame(topic) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("topic_minigame_button_${topic.id}")
                ) {
                    Icon(imageVector = Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Minijuego")
                }
            }
        }
    }
}

@Composable
internal fun rememberRestoredTopic(owner: String, grade: String): MutableState<String?> =
    rememberSaveable(owner, grade, saver = Saver<MutableState<String?>, Any>(
        save = { state ->
            state.value?.takeIf { owner.isNotBlank() && grade.isNotBlank() }
                ?.let { listOf(owner, grade, it) }
        },
        restore = { saved ->
            val id = restoredLearnValue(saved, owner, grade) as? String
            com.example.ui.components.OfflineLearningLibrary.cards
                .find { it.id == id && owner.isNotBlank() && grade.isNotBlank() }
                ?.let { mutableStateOf<String?>(it.id) }
        }
    )) { mutableStateOf<String?>(null) }

internal fun practiceCourseIdSaver(owner: String, grade: String) = Saver<MutableState<String?>, Any>(
    save = { state -> state.value?.let { listOf(owner, grade, it) } },
    restore = { saved ->
        val id = restoredLearnValue(saved, owner, grade)
        PracticeCourse.entries.find { it.id == id }?.let { mutableStateOf<String?>(it.id) }
    }
)

@Composable
internal fun rememberStudySpeed(owner: String, grade: String): MutableState<Float> =
    rememberSaveable(owner, grade,
        stateSaver = Saver<Float, Any>(
            save = { listOf(owner, grade, it) },
            restore = { restoredNarrationSpeed(it, owner, grade) ?: .95f }
        )
    ) { mutableStateOf(.95f) }

internal fun LearningTopic.pendingReviewCount(): Int {
    if (localReviewIndices.isEmpty()) return 0
    return com.example.ui.components.OfflineLearningLibrary.open(id)
        ?.retryOrder(localReviewIndices.toIntArray())?.size ?: 0
}
