package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.AdaptiveBankReader
import com.example.ui.components.OfflineLearningLibrary
import com.example.ui.components.OfflineLessonReader
import com.example.ui.components.practiceForLesson
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.KaleProfileAdvice
import com.example.ui.components.rememberLessonMedia
import com.example.ui.components.MangaDiagnosticReader
import com.example.ui.components.WaterJourneyComic
import com.example.ui.components.WaterJourneyArt
import com.example.ui.components.DiagnosticBankArchive
import com.example.ui.components.bankFormatLabels
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Local practice catalogue. No write to Firebase, academic profile, diagnostic
 * evidence, coins or rewards. Deferred retrieval stays locked in this route.
 */
@Composable
internal fun DiagnosticBankLab(onClose: () -> Unit, profileId: String, openWaterComic: Boolean = false, persistReading: Boolean = true, educationGrade: String? = null,
    lessonAdvice: (suspend (String) -> KaleProfileAdvice?)? = null,
    recommendedLessonId: String? = null,
    narrationSpeed: MutableState<Float>? = null,
    pendingLessons: MutableState<Map<String, String>>? = null,
    resumeRequest: MutableState<String?>? = null,
    dueCourses: Set<PracticeCourse> = emptySet(),
    onMockExam: ((PracticeCourse) -> Unit)? = null,
    onPractice: ((String) -> Unit)? = null
) {
    key(profileId, openWaterComic, persistReading, educationGrade) {
        PracticeLibrary(onClose, profileId, openWaterComic, persistReading && profileId.isNotBlank(), educationGrade, lessonAdvice, recommendedLessonId, narrationSpeed,
            pendingLessons ?: rememberSaveable { mutableStateOf(mapOf<String, String>()) }, resumeRequest, dueCourses, onMockExam, onPractice)
    }
}

@Composable
private fun PracticeLibrary(
    onClose: () -> Unit,
    profileId: String,
    openWaterComic: Boolean,
    persistReading: Boolean,
    educationGrade: String?,
    lessonAdvice: (suspend (String) -> KaleProfileAdvice?)?,
    recommendedLessonId: String?,
    narrationSpeed: MutableState<Float>?,
    pendingLessons: MutableState<Map<String, String>>,
    resumeRequest: MutableState<String?>?,
    dueCourses: Set<PracticeCourse>,
    onMockExam: ((PracticeCourse) -> Unit)?,
    onPractice: ((String) -> Unit)?
) {
    val context = LocalContext.current
    val reading = remember(context) { context.getSharedPreferences("kiani_manga_reading", Context.MODE_PRIVATE) }
    val cards = remember(recommendedLessonId) {
        OfflineLearningLibrary.orderedCards(recommendedLessonId)
    }
    val comic = WaterJourneyComic.content
    val bookmark = "$profileId:${comic.activityId}:${comic.activityVersion}"
    fun savedReading() = if (persistReading) reading.all else emptyMap<String, Any>()
    var activities by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedFormat by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedActivityId by rememberSaveable { mutableStateOf<String?>(null) }
    var answer by rememberSaveable { mutableStateOf<String?>(null) }
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    var offlineLessonId by rememberSaveable { mutableStateOf<String?>(null) }
    var resumeLabels by pendingLessons
    LaunchedEffect(resumeRequest?.value) {
        val requested = resumeRequest?.value ?: return@LaunchedEffect
        if (requested in resumeLabels && cards.any { it.id == requested }) {
            offlineLessonId = requested
        }
        resumeRequest.value = null
    }
    var pendingOnly by rememberSaveable { mutableStateOf(false) }
    val pendingCards = cards.filter { it.id in resumeLabels }
    val filtering = pendingOnly && pendingCards.isNotEmpty()
    val lessonStates = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    val librarySpeed = narrationSpeed ?: rememberSaveable { mutableStateOf(.95f) }
    var comicOpen by rememberSaveable { mutableStateOf(openWaterComic) }
    var comicAnswer by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(openWaterComic) {
        if (openWaterComic) return@LaunchedEffect
        try {
            val bank = withContext(Dispatchers.IO) { DiagnosticBankArchive.load(context) }
            activities = bank.orEmpty()
            if (bank == null) error = "La edición revisada de 96 actividades no está disponible en esta versión."
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            error = "No pudimos verificar la edición revisada del banco. Puedes usar las clases incluidas."
        } finally { loading = false }
    }
    val activity = activities.firstOrNull { it.optString("id") == selectedActivityId }
    val back: () -> Unit = {
        when {
            offlineLessonId != null -> offlineLessonId = null
            comicOpen && openWaterComic -> onClose()
            comicOpen -> { comicOpen = false; comicAnswer = null }
            selectedActivityId != null -> { selectedActivityId = null; answer = null }
            selectedFormat != null -> selectedFormat = null
            filtering -> pendingOnly = false
            else -> onClose()
        }
    }
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        if (offlineLessonId == null) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = back) { Text("Volver") }
            if (filtering && !comicOpen) {
                TextButton(onClick = onClose, modifier = Modifier.testTag("library_close_filtered")) {
                    Text("Cerrar biblioteca")
                }
            } else {
                Text("Laboratorio Kiani", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        val localId = offlineLessonId
        if (localId != null) {
            val course = remember(localId) { practiceForLesson(localId) }
            lessonStates.SaveableStateProvider(localId) {
                OfflineLessonReader(
                    preferredMedia = rememberLessonMedia(course?.id, lessonAdvice),
                    id = localId,
                    pendingReviewTitle = course?.takeIf { it in dueCourses }?.title,
                    narrationSpeed = librarySpeed,
                    returnLabel = "Volver",
                    onExit = { offlineLessonId = null },
                    onPausePractice = { label -> resumeLabels = resumeLabels + (localId to label) },
                    onCompletedExit = {
                        resumeLabels = resumeLabels - localId
                        if (resumeLabels.isEmpty()) pendingOnly = false
                        lessonStates.removeState(localId)
                        offlineLessonId = null
                    },
                    modifier = Modifier.weight(1f),
                    onMockExam = if (course != null && onMockExam != null) {
                        {
                            if (localId in resumeLabels) pendingOnly = true
                            onMockExam(course)
                        }
                    } else null,
                    onPracticeWithMochi = if (course != null && onPractice != null) {
                        {
                            if (localId in resumeLabels) pendingOnly = true
                            onPractice(course.id)
                        }
                    } else null
                )
            }
        } else if (comicOpen && comicAnswer == null) {
            val position = remember(bookmark, attempt) {
                ComicBookmark.restore(savedReading()[bookmark], comic.panels.size)
            }
            MangaDiagnosticReader(
                content = comic,
                narrationSpeed = librarySpeed,
                sessionId = "$bookmark:$attempt",
                onSubmit = { id ->
                    if (comicAnswer != null) false else {
                        comicAnswer = id
                        if (persistReading) reading.edit().remove(bookmark).putBoolean("$bookmark:read", true).apply()
                        true
                    }
                },
                modifier = Modifier.weight(1f),
                customArt = { WaterJourneyArt(it) },
                initialPanel = position.panel,
                resumeQuestion = position.question,
                onQuestionChange = { visible ->
                    val index = if (visible) ComicBookmark.CHALLENGE else comic.panels.lastIndex
                    if (persistReading) reading.edit().putInt(bookmark, index).apply()
                },
                onPanelChange = { if (persistReading) reading.edit().putInt(bookmark, it).apply() }
            )
        } else if (comicOpen) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                val correct = comicAnswer == WaterJourneyComic.correctId
                val result = if (correct) "¡Descubriste el ciclo!" else "Repasemos la aventura"
                val explanation = "La condensación ocurre cuando el vapor de agua se enfría y se transforma en gotas líquidas."
                Text(result, style = MaterialTheme.typography.headlineSmall)
                Text(explanation)
                com.example.ui.components.NarrationControl(
                    text = "$result. $explanation", label = "Escuchar explicación", speedState = librarySpeed
                )
                Text("Práctica local: no modifica notas, perfil ni Koins.", style = MaterialTheme.typography.bodySmall)
                if (!openWaterComic && onPractice != null) {
                    Button(
                        onClick = { onPractice(PracticeCourse.WATER.id) },
                        modifier = Modifier.fillMaxWidth().testTag("manga_practice_mochi")
                    ) { Text("Practicar el ciclo del agua con Mochi") }
                }
                Button(onClick = { attempt++; comicAnswer = null }, modifier = Modifier.fillMaxWidth()) { Text("Leer de nuevo") }
                OutlinedButton(onClick = back, modifier = Modifier.fillMaxWidth()) {
                    Text(if (openWaterComic) "Volver a Ciencias" else "Volver al catálogo")
                }
            }
        } else if (loading && (selectedActivityId != null || selectedFormat != null)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (activity != null && answer == null) {
            AdaptiveBankReader(
                activity = activity,
                narrationSpeed = librarySpeed,
                sessionId = "local-practice-$attempt",
                onSubmit = { id, version, option ->
                    if (answer != null || activity.getString("id") != id || activity.getString("version") != version) false
                    else { answer = option; true }
                },
                modifier = Modifier.weight(1f)
            )
        } else if (activity != null) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                val preferred = activity.getString("dimension_evaluada") == "preferencias_personales"
                val correct = !preferred && activity.optString("respuesta_correcta") == answer
                val result = if (preferred) "Preferencia registrada en esta práctica" else if (correct) "¡Bien hecho!" else "Una oportunidad para aprender"
                val explanation = activity.getString("explicacion")
                Text(result, style = MaterialTheme.typography.headlineSmall)
                Text(explanation)
                com.example.ui.components.NarrationControl(
                    text = "$result. $explanation", label = "Escuchar explicación", speedState = librarySpeed
                )
                Text("Esta práctica no cambia tu diagnóstico, tus notas ni tus Koins.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = { selectedActivityId = null; answer = null }, modifier = Modifier.fillMaxWidth()) { Text("Elegir otra actividad") }
            }
        } else {
            if (filtering && selectedFormat == null) {
                pendingCards.singleOrNull()?.let { remaining ->
                    Button(
                        onClick = { offlineLessonId = remaining.id },
                        modifier = Modifier.fillMaxWidth().testTag("library_resume_last")
                    ) { Text("Retomar ${remaining.title}") }
                }
            }
            LazyColumn(Modifier.weight(1f).testTag("practice_library_scroll"), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text(if (selectedFormat == null) "Banco pedagógico" else bankFormatLabels.getValue(selectedFormat!!), style = MaterialTheme.typography.headlineSmall)
                    Text("Práctica local · sin nota ni recompensas", style = MaterialTheme.typography.bodyMedium)
                    if (!filtering && loading) Text("Cargando actividades del banco…", modifier = Modifier.testTag("library_loading"))
                    else if (!filtering && activities.isNotEmpty()) Text("${activities.size} actividades · versión ${DiagnosticBankArchive.RELEASE}")
                }
                if (selectedFormat == null) {
                    item {
                        Text("Biblioteca de repaso", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Clases incluidas en Kiani · sin solicitudes de IA", style = MaterialTheme.typography.bodyMedium)
                        educationGrade?.let { Text("Nivel educativo de tu matrícula: $it", style = MaterialTheme.typography.labelLarge) }
                    }
                    if (pendingCards.isNotEmpty()) item(key = "pending_filter") {
                        FilterChip(
                            selected = filtering,
                            onClick = { pendingOnly = !filtering },
                            label = { Text("Solo pendientes (${pendingCards.size})") },
                            modifier = Modifier.testTag("library_pending_filter")
                        )
                    }
                    items(if (filtering) pendingCards else cards, key = { "offline-${it.id}" }) { card ->
                        Surface(onClick = { offlineLessonId = card.id },
                            shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().testTag("offline_lesson_${card.id}")) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (card.id == recommendedLessonId) {
                                    Text("Mochi recomienda este repaso", style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.testTag("library_recommended_${card.id}"))
                                }
                                Text(card.area, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(card.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(card.summary, style = MaterialTheme.typography.bodyMedium)
                                val resume = resumeLabels[card.id]
                                if (resume == null) {
                                    Text("3 retos · Escuchar o leer", style = MaterialTheme.typography.labelMedium)
                                } else {
                                    Text(resume, style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                if (filtering) return@LazyColumn
                if (selectedFormat == null) item {
                    Surface(onClick = { attempt++; comicAnswer = null; comicOpen = true },
                        shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth().testTag("local_comic_water_cycle")) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            WaterJourneyArt(WaterJourneyComic.content.panels.first())
                            Text("El viaje de una gota", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Cómic ilustrado · 3 viñetas · un reto", style = MaterialTheme.typography.bodyMedium)
                            val saved = savedReading()
                            val action = ComicBookmark.restore(saved[bookmark], comic.panels.size)
                                .action(saved["$bookmark:read"])
                            Text(action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (error != null) item { Text(error!!, color = MaterialTheme.colorScheme.error) }
                if (activities.isNotEmpty() && selectedFormat == null) {
                    items(bankFormatLabels.entries.toList(), key = { it.key }) { format ->
                        Surface(
                            onClick = { selectedFormat = format.key },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp)) {
                                Text(format.value, style = MaterialTheme.typography.titleMedium)
                                val count = activities.count { it.getString("formato") == format.key }
                                Text("$count actividades", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                } else if (selectedFormat != null) {
                    items(activities.filter { it.getString("formato") == selectedFormat }, key = { it.getString("id") }) { item ->
                        val deferred = item.getString("tipo_evaluacion") == "diferida"
                        Surface(
                            onClick = {
                                if (!deferred) { attempt++; selectedActivityId = item.getString("id"); answer = null }
                            },
                            enabled = !deferred,
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(item.getJSONObject("contenido_educativo").getString("titulo"), style = MaterialTheme.typography.titleMedium)
                                Text(if (deferred) "Repaso diferido · requiere sesión oficial y exposición previa" else item.getString("area_academica").replace('_', ' '), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
