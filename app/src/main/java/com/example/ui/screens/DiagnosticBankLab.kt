package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.example.ui.components.MangaDiagnosticReader
import com.example.ui.components.WaterJourneyComic
import com.example.ui.components.WaterJourneyArt
import com.example.ui.components.DiagnosticBankArchive
import com.example.ui.components.bankFormatLabels
import com.example.ui.components.recommendedLocalStrategy
import com.example.ui.components.VerifiedMathPractice
import com.example.data.model.EducationLevels
import com.example.data.preferences.LocalEducationStore
import com.example.domain.pedagogy.LocalStudentProfile
import com.example.domain.pedagogy.PracticeCourse
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Local catalogue. Only the protected learning entry enables device-local
 * educational progress. Official assessments and Koins remain server-managed.
 */
@Composable
fun DiagnosticBankLab(
    onClose: () -> Unit,
    profileId: String,
    openWaterComic: Boolean = false,
    personalize: Boolean = false,
    onSyncProfile: (() -> Unit)? = null,
    onChangeAccount: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val educationStore = remember(context, profileId, personalize) {
        if (personalize) LocalEducationStore(context.applicationContext, profileId) else null
    }
    var localProfile by remember(educationStore) { mutableStateOf(educationStore?.load()) }
    var levelMenu by remember { mutableStateOf(false) }
    var localSaveError by remember { mutableStateOf(false) }
    val reading = remember(context) { context.getSharedPreferences("kiani_manga_reading", Context.MODE_PRIVATE) }
    val comic = WaterJourneyComic.content
    val bookmark = "$profileId:${comic.activityId}:${comic.activityVersion}"
    val scope = rememberCoroutineScope()
    suspend fun updateLocalProfile(change: (LocalStudentProfile) -> LocalStudentProfile): Boolean {
        val saved = withContext(Dispatchers.IO) { educationStore?.update(change) }
        if (saved != null) localProfile = saved
        return saved != null
    }
    var activities by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedFormat by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedActivityId by rememberSaveable { mutableStateOf<String?>(null) }
    var answer by rememberSaveable { mutableStateOf<String?>(null) }
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    var offlineLessonId by rememberSaveable { mutableStateOf<String?>(null) }
    var practiceId by rememberSaveable { mutableStateOf<String?>(null) }
    var comicOpen by rememberSaveable { mutableStateOf(openWaterComic) }
    var comicAnswer by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(educationStore) {
        if (educationStore != null) {
            val initialized = withContext(Dispatchers.IO) { educationStore.initialize() }
            if (initialized != null) localProfile = initialized else localSaveError = true
        }
    }

    LaunchedEffect(openWaterComic) {
        if (openWaterComic) return@LaunchedEffect
        try {
            activities = withContext(Dispatchers.IO) { DiagnosticBankArchive.load(context) }.orEmpty()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            error = "No se pudo abrir el banco revisado. Puedes volver a importarlo."
        } finally { loading = false }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                loading = true
                error = null
                try {
                    activities = withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openInputStream(uri) ?: throw IllegalArgumentException("Archivo no disponible")
                        stream.use { DiagnosticBankArchive.import(context, it) }
                    }
                    selectedFormat = null
                    selectedActivityId = null
                    answer = null
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    error = "Importación rechazada. Selecciona el ZIP original revisado 1.0.0."
                } finally { loading = false }
            }
        }
    }

    val activity = activities.firstOrNull { it.optString("id") == selectedActivityId }
    val back: () -> Unit = {
        when {
            practiceId != null -> practiceId = null
            offlineLessonId != null -> offlineLessonId = null
            comicOpen && openWaterComic -> onClose()
            comicOpen -> { comicOpen = false; comicAnswer = null }
            selectedActivityId != null -> { selectedActivityId = null; answer = null }
            selectedFormat != null -> selectedFormat = null
            else -> onClose()
        }
    }
    BackHandler(onBack = back)
    val course = PracticeCourse.entries.firstOrNull { it.id == practiceId }
    if (course != null && localProfile != null) {
        val suggested = remember(course) {
            recommendedLocalStrategy(requireNotNull(localProfile), course.id, System.currentTimeMillis())
        }
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            if (localSaveError) Text("No se pudo actualizar el resumen local. El resultado está disponible dentro del curso.",
                color = MaterialTheme.colorScheme.error)
            VerifiedMathPractice(profileId = profileId, recommendedStrategy = suggested, pet = null,
                onExit = { practiceId = null }, course = course,
                onPracticeCompleted = { correct, strategy ->
                    val session = UUID.randomUUID().toString()
                    scope.launch {
                        localSaveError = !updateLocalProfile { it.finish(course.id, session, correct, 2, System.currentTimeMillis(), strategy) }
                    }
                })
        }
        return
    }
    val content = if (personalize) Modifier.safeDrawingPadding() else Modifier
    Column(content.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = back) { Text("Volver") }
            Text(if (personalize) "Mi aprendizaje" else "Laboratorio Kiani",
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        val localId = offlineLessonId
        if (localId != null) {
            val initialStrategy = remember(localId, educationStore) {
                localProfile?.let { recommendedLocalStrategy(it, localId, System.currentTimeMillis()) }
            }
            OfflineLessonReader(id = localId, onExit = { offlineLessonId = null }, modifier = Modifier.weight(1f),
                initialStrategy = initialStrategy,
                educationLevel = localProfile?.level,
                onCompleted = if (educationStore == null) null else { session, correct, total, strategy ->
                    updateLocalProfile { it.finish(localId, session, correct, total, System.currentTimeMillis(), strategy) }
                }
            )
        } else if (comicOpen && comicAnswer == null) {
            MangaDiagnosticReader(
                content = comic,
                sessionId = "$bookmark:$attempt",
                onSubmit = { id ->
                    if (comicAnswer != null) false else {
                        comicAnswer = id
                        reading.edit().remove(bookmark).putBoolean("$bookmark:read", true).apply()
                        true
                    }
                },
                modifier = Modifier.weight(1f),
                customArt = { WaterJourneyArt(it) },
                initialPanel = reading.getInt(bookmark, 0),
                onPanelChange = { reading.edit().putInt(bookmark, it).apply() }
            )
        } else if (comicOpen) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                val correct = comicAnswer == WaterJourneyComic.correctId
                Text(if (correct) "¡Descubriste el ciclo!" else "Repasemos la aventura",
                    style = MaterialTheme.typography.headlineSmall)
                Text("La condensación ocurre cuando el vapor de agua se enfría y se transforma en gotas líquidas.")
                Text("Práctica local: no modifica notas, perfil ni Koins.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = { attempt++; comicAnswer = null }, modifier = Modifier.fillMaxWidth()) { Text("Leer de nuevo") }
                OutlinedButton(onClick = back, modifier = Modifier.fillMaxWidth()) {
                    Text(if (openWaterComic) "Volver a Ciencias" else "Volver al catálogo")
                }
            }
        } else if (loading && !personalize) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (activity != null && answer == null) {
            AdaptiveBankReader(
                activity = activity,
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
                Text(if (preferred) "Preferencia registrada en esta práctica" else if (correct) "¡Bien hecho!" else "Una oportunidad para aprender", style = MaterialTheme.typography.headlineSmall)
                Text(activity.getString("explicacion"))
                Text("Esta práctica no cambia tu diagnóstico, tus notas ni tus Koins.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = { selectedActivityId = null; answer = null }, modifier = Modifier.fillMaxWidth()) { Text("Elegir otra actividad") }
            }
        } else {
            LazyColumn(Modifier.weight(1f).testTag("practice_library_scroll"), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val learner = localProfile
                val now = System.currentTimeMillis()
                if (learner != null && selectedFormat == null) item {
                    Text("Perfil educativo en este dispositivo", style = MaterialTheme.typography.headlineSmall)
                    Box {
                        TextButton(onClick = { levelMenu = true }) { Text(EducationLevels.label(learner.level) + " · Cambiar nivel") }
                        DropdownMenu(expanded = levelMenu, onDismissRequest = { levelMenu = false }) {
                            EducationLevels.labels.forEach { (id, label) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = {
                                    levelMenu = false
                                    scope.launch { localSaveError = !updateLocalProfile { it.withLevel(id) } }
                                })
                            }
                        }
                    }
                    if (localSaveError) Text("No se pudo guardar el cambio de nivel.", color = MaterialTheme.colorScheme.error)
                    Text("${learner.progress.size} clases practicadas · ${learner.progress.values.count { it.nextReviewAt <= now }} repasos pendientes")
                    if (learner.achievements.isNotEmpty()) Text("Logros locales: ${learner.achievements.joinToString(" · ")}")
                    onSyncProfile?.let { action -> TextButton(onClick = action) { Text("Configurar perfil sincronizado") } }
                    onChangeAccount?.let { action -> TextButton(onClick = action) { Text("Cambiar cuenta") } }
                }
                item {
                    Text(if (selectedFormat == null) "Banco pedagógico" else bankFormatLabels.getValue(selectedFormat!!), style = MaterialTheme.typography.headlineSmall)
                    Text(if (personalize) "Actividades del banco · sin nota oficial" else "Práctica local · sin nota ni recompensas",
                        style = MaterialTheme.typography.bodyMedium)
                    if (activities.isNotEmpty()) Text("${activities.size} actividades · versión ${DiagnosticBankArchive.RELEASE}")
                }
                if (selectedFormat == null) {
                    item {
                        Text("Biblioteca sin conexión", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Clases incluidas en Kiani · sin solicitudes de IA", style = MaterialTheme.typography.bodyMedium)
                    }
                    val cards = OfflineLearningLibrary.cards
                    val ordered = learner?.recommendations(cards.map { it.id }, now)?.map { id -> cards.first { it.id == id } } ?: cards
                    items(ordered, key = { "offline-${it.id}" }) { card ->
                        Surface(onClick = { offlineLessonId = card.id },
                            shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().testTag("offline_lesson_${card.id}")) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(card.area, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(card.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(card.summary, style = MaterialTheme.typography.bodyMedium)
                                val practice = learner?.progress?.get(card.id)
                                Text(when {
                                    practice == null -> "3 retos · Escuchar o leer"
                                    practice.nextReviewAt <= now -> "Repasar ahora · Mejor resultado ${practice.best}/${practice.total}"
                                    else -> "Mejor resultado ${practice.best}/${practice.total}"
                                }, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    val courses = PracticeCourse.entries
                    val suggestedCourses = learner?.recommendations(courses.map { it.id }, now)
                        ?.map { id -> courses.first { it.id == id } } ?: courses
                    if (learner != null) items(suggestedCourses, key = { "verified-${it.id}" }) { item ->
                        OutlinedButton(onClick = {
                            practiceId = item.id
                        }, modifier = Modifier.fillMaxWidth()) {
                            val progress = learner.progress[item.id]
                            Text(if (progress?.let { it.nextReviewAt <= now } == true) "Repasar · ${item.title}" else item.title)
                        }
                    }
                }
                if (selectedFormat == null) item {
                    Surface(onClick = { attempt++; comicAnswer = null; comicOpen = true },
                        shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth().testTag("local_comic_water_cycle")) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            WaterJourneyArt(WaterJourneyComic.content.panels.first())
                            Text("El viaje de una gota", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Cómic ilustrado · 3 viñetas · un reto", style = MaterialTheme.typography.bodyMedium)
                            val action = when {
                                reading.getInt(bookmark, 0) > 0 -> "Continuar lectura"
                                reading.getBoolean("$bookmark:read", false) -> "Volver a leer"
                                else -> "Leer aventura"
                            }
                            Text(action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (error != null) item { Text(error!!, color = MaterialTheme.colorScheme.error) }
                if (loading) item { Text("Cargando banco pedagógico…") }
                else if (activities.isEmpty()) item {
                    Text("Importa el ZIP oficial revisado para activar las actividades.")
                    Button(onClick = { picker.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed")) }, modifier = Modifier.fillMaxWidth().testTag("bank_import")) { Text("Importar banco 1.0.0") }
                } else if (selectedFormat == null) {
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
                } else {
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
