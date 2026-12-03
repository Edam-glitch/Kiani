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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Local practice catalogue. No write to Firebase, academic profile, diagnostic
 * evidence, coins or rewards. Deferred retrieval stays locked in this route.
 */
@Composable
fun DiagnosticBankLab(onClose: () -> Unit, profileId: String, openWaterComic: Boolean = false) {
    val context = LocalContext.current
    val reading = remember(context) { context.getSharedPreferences("kiani_manga_reading", Context.MODE_PRIVATE) }
    val comic = WaterJourneyComic.content
    val bookmark = "$profileId:${comic.activityId}:${comic.activityVersion}"
    val scope = rememberCoroutineScope()
    var activities by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedFormat by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedActivityId by rememberSaveable { mutableStateOf<String?>(null) }
    var answer by rememberSaveable { mutableStateOf<String?>(null) }
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    var offlineLessonId by rememberSaveable { mutableStateOf<String?>(null) }
    var comicOpen by rememberSaveable { mutableStateOf(openWaterComic) }
    var comicAnswer by rememberSaveable { mutableStateOf<String?>(null) }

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
            offlineLessonId != null -> offlineLessonId = null
            comicOpen && openWaterComic -> onClose()
            comicOpen -> { comicOpen = false; comicAnswer = null }
            selectedActivityId != null -> { selectedActivityId = null; answer = null }
            selectedFormat != null -> selectedFormat = null
            else -> onClose()
        }
    }
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = back) { Text("Volver") }
            Text("Laboratorio Kiani", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        val localId = offlineLessonId
        if (localId != null) {
            OfflineLessonReader(id = localId, onExit = { offlineLessonId = null }, modifier = Modifier.weight(1f))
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
        } else if (loading) {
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
                item {
                    Text(if (selectedFormat == null) "Banco pedagógico" else bankFormatLabels.getValue(selectedFormat!!), style = MaterialTheme.typography.headlineSmall)
                    Text("Práctica local · sin nota ni recompensas", style = MaterialTheme.typography.bodyMedium)
                    if (activities.isNotEmpty()) Text("${activities.size} actividades · versión ${DiagnosticBankArchive.RELEASE}")
                }
                if (selectedFormat == null) {
                    item {
                        Text("Biblioteca sin conexión", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Clases incluidas en Kiani · sin solicitudes de IA", style = MaterialTheme.typography.bodyMedium)
                    }
                    items(OfflineLearningLibrary.cards, key = { "offline-${it.id}" }) { card ->
                        Surface(onClick = { offlineLessonId = card.id },
                            shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().testTag("offline_lesson_${card.id}")) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(card.area, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(card.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(card.summary, style = MaterialTheme.typography.bodyMedium)
                                Text("3 retos · Escuchar o leer", style = MaterialTheme.typography.labelMedium)
                            }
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
                if (activities.isEmpty()) item {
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
