package com.example.ui.screens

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
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DailyMissionsCatalog
import com.example.data.model.EvaluationType
import com.example.data.model.LearningApproach
import com.example.data.model.LearningTopic
import com.example.domain.pedagogy.SubjectCurriculumCatalog
import java.text.Normalizer
import com.example.ui.components.KnowledgeLibraryPanel
import com.example.ui.components.MentiCard
import com.example.ui.components.TopicDiscoveryCard
import com.example.ui.components.PetAvatarView
import com.example.ui.components.TopGamificationStrip
import com.example.ui.viewmodel.DashboardData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    data: DashboardData,
    generatingTopics: Boolean,
    petDialogueLoading: Boolean,
    surpriseDismissed: Boolean,
    onGenerateTopics: (String) -> Unit,
    onOpenPetWorld: () -> Unit,
    onRefreshPetDialogue: () -> Unit,
    onOpenProgress: () -> Unit,
    onStartLesson: (LearningTopic, Int, EvaluationType) -> Unit,
    onStartMinigame: (LearningTopic) -> Unit,
    onDismissEvolution: () -> Unit,
    onPostponeSurprise: () -> Unit,
    onRetrySync: () -> Unit = {}
) {
    val profile = data.profile ?: return
    val pet = data.pet
    var topicsInput by rememberSaveable { mutableStateOf("") }
    var queuedTopics by rememberSaveable { mutableStateOf(arrayListOf<String>()) }

    var showKnowledge by rememberSaveable(profile.userId) { mutableStateOf(false) }
    var showAllSubjects by rememberSaveable { mutableStateOf(false) }
    val quickSuggestions = listOf(
        "Derecho constitucional", "Literatura", "Lengua castellana",
        "Matemáticas", "Álgebra", "Español", "Inglés", "Japonés",
        "Ciencias naturales", "Ciencias sociales", "Filosofía", "Saber 11"
    )

    // Local suggestions update immediately, without network calls or a generation request.
    fun searchKey(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT).trim()
    val typedKey = searchKey(topicsInput)
    val liveSuggestions = remember(typedKey, queuedTopics) {
        if (typedKey.isBlank()) emptyList() else {
            val candidates = quickSuggestions + SubjectCurriculumCatalog.supportedSubjects.flatMap {
                listOf(it.canonicalName) + it.aliases
            }
            val queued = queuedTopics.map(::searchKey).toSet()
            candidates.distinctBy(::searchKey)
                .filter { searchKey(it).contains(typedKey) && searchKey(it) !in queued }
                .sortedWith(compareBy<String> { !searchKey(it).startsWith(typedKey) }.thenBy { it.length })
                .take(6)
        }
    }

    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val completedMissionsToday = if (profile.completedMissionsDate == today) {
        profile.completedMissionIds
    } else emptyList()
    val dailyDone = if (profile.lastActiveDate == today) profile.dailyLessonsCompleted else 0L
    val dailyProgress = (dailyDone.toFloat() / profile.dailyGoalLessons.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val dueReviewTopics = remember(data.topics, today) {
        data.topics.filter { it.dueForReview() }
    }
    val surpriseCandidate = remember(data.topics, surpriseDismissed) {
        if (surpriseDismissed) null else data.topics.firstOrNull { it.completedLessons > 0L }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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

        val supportTopic = data.topics.firstOrNull { it.id == data.stagnationTopicId }
        if (supportTopic != null) {
            item {
                MentiCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Probemos otra forma de aprender", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Refuerza ${supportTopic.title} con una actividad adaptada.", style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = { onStartLesson(supportTopic, 0, EvaluationType.MINITEST_ADAPTATIVO) }, modifier = Modifier.testTag("home_adaptive_support")) {
                            Text("Reforzar este tema")
                        }
                    }
                }
            }
        }

        item {
            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Biblioteca y prácticas adaptativas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showKnowledge = !showKnowledge },
                        modifier = Modifier.testTag("home_knowledge")) { Text(if (showKnowledge) "Cerrar biblioteca" else "Abrir biblioteca") }
                    if (showKnowledge) KnowledgeLibraryPanel(ownerId = profile.userId, preferredApproach = profile.primaryApproach,
                        subjectApproaches = profile.subjectStrategyMap.mapValues { (_, strategy) ->
                            com.example.domain.pedagogy.PedagogicalStrategy.fromKey(strategy).mappedApproach.key
                        })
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

                    if (liveSuggestions.isNotEmpty()) {
                        Text("Sugerencias", style = MaterialTheme.typography.labelMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            liveSuggestions.forEach { suggestion ->
                                AssistChip(
                                    onClick = {
                                        queuedTopics = ArrayList(queuedTopics + suggestion)
                                        topicsInput = ""
                                    },
                                    enabled = !generatingTopics,
                                    label = { Text(suggestion) }
                                )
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
                                        text = if (petDialogueLoading) "Pensando algo lindo..." else "“${pet.lastDialogue}”",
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
                            OutlinedButton(
                                onClick = onRefreshPetDialogue,
                                enabled = !petDialogueLoading,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("refresh_pet_dialogue_button")
                            ) {
                                Text("Hablar")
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
